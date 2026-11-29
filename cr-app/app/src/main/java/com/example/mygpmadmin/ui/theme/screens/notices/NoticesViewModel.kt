package com.example.mygpmadmin.ui.theme.screens.notices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygpmadmin.data.model.NoticeCategoryOption
import com.example.mygpmadmin.data.model.NoticeDraft
import com.example.mygpmadmin.data.model.NoticePriority
import com.example.mygpmadmin.data.model.NoticeShiftTarget
import com.example.mygpmadmin.data.model.NoticeYearGroup
import com.example.mygpmadmin.data.model.PostedNotice
import com.example.mygpmadmin.data.repository.DriveLinks
import com.example.mygpmadmin.data.repository.NoticeScopeLabels
import com.example.mygpmadmin.data.repository.NoticesRepository
import com.example.mygpmadmin.data.repository.NoticesResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NoticesUiState(
    val isLoading: Boolean = false,
    val isPosting: Boolean = false,
    val years: List<NoticeYearGroup> = emptyList(),
    val notices: List<PostedNotice> = emptyList(),
    val isFormOpen: Boolean = false,
    val title: String = "",
    val content: String = "",
    val driveUrl: String = "",
    val category: NoticeCategoryOption = NoticeCategoryOption.GENERAL,
    val priority: NoticePriority = NoticePriority.NORMAL,
    val selectedYearId: String? = null,
    val selectedShiftId: String? = null,
    val titleError: String? = null,
    val contentError: String? = null,
    val linkError: String? = null,
    val scopeError: String? = null,
    val error: String? = null,
    val notice: String? = null
) {
    val shifts: List<NoticeShiftTarget>
        get() = years.firstOrNull { it.classId == selectedYearId }?.shifts.orEmpty()

    val canPost: Boolean get() = !isPosting && selectedShiftId != null

    val hasNoScopes: Boolean get() = !isLoading && years.isEmpty()
}

class NoticesViewModel(
    private val repository: NoticesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoticesUiState())
    val uiState: StateFlow<NoticesUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    /**
     * Reload only when the previous attempt failed.
     *
     * This ViewModel is created with the nav graph, so its first load can run before the
     * staff member has signed in and fail for want of a session. Without this the screen
     * would keep reporting that failure, and an empty class picker, until the user
     * noticed and tapped Try again.
     */
    fun retryIfFailed() {
        if (_uiState.value.error != null) refresh()
    }

    /**
     * Two requests only: the staff assignment RPC doubles as the picker source and as
     * the scope label map, so listing needs no join.
     */
    fun refresh() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val targets = when (val result = repository.loadPublishTargets()) {
                is NoticesResult.Success -> result.value
                is NoticesResult.Failure -> {
                    _uiState.update { it.copy(isLoading = false, error = result.message) }
                    return@launch
                }
            }

            val labels: NoticeScopeLabels = targets
                .flatMap { year -> year.shifts.map { it.classId to it.shiftId to (it.classLabel to it.shiftLabel) } }
                .toMap()

            when (val result = repository.loadNotices(labels)) {
                is NoticesResult.Success -> _uiState.update {
                    it.copy(isLoading = false, years = targets, notices = result.value, error = null)
                }
                is NoticesResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, years = targets, error = result.message)
                }
            }
        }
    }

    fun openForm() {
        _uiState.update {
            it.copy(
                isFormOpen = true,
                titleError = null,
                contentError = null,
                linkError = null,
                scopeError = null,
                error = null,
                notice = null
            )
        }
    }

    fun dismissForm() {
        _uiState.update { it.copy(isFormOpen = false) }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = null) }
    }

    fun onContentChange(value: String) {
        _uiState.update { it.copy(content = value, contentError = null) }
    }

    fun onDriveUrlChange(value: String) {
        _uiState.update { it.copy(driveUrl = value, linkError = null) }
    }

    fun onCategoryChange(value: NoticeCategoryOption) {
        _uiState.update { it.copy(category = value) }
    }

    fun onPriorityChange(value: NoticePriority) {
        _uiState.update { it.copy(priority = value) }
    }

    fun onYearSelected(classId: String) {
        _uiState.update {
            it.copy(selectedYearId = classId, selectedShiftId = null, scopeError = null)
        }
    }

    fun onShiftSelected(shiftId: String) {
        _uiState.update { it.copy(selectedShiftId = shiftId, scopeError = null) }
    }

    fun consumeNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun postNotice() {
        val state = _uiState.value
        if (state.isPosting) return

        val titleError = when {
            state.title.isBlank() -> "Add a heading for this notice."
            state.title.trim().length > MAX_TITLE_LENGTH -> "Keep the heading under $MAX_TITLE_LENGTH characters."
            else -> null
        }
        val contentError = if (state.content.isBlank()) "Write the notice text." else null
        val linkError = when {
            state.driveUrl.isBlank() -> null // the attachment is optional
            !DriveLinks.isValid(state.driveUrl) ->
                "That does not look like a Google Drive link. Share the file as a Drive link."
            else -> null
        }
        val target = state.shifts.firstOrNull { it.shiftId == state.selectedShiftId }
        val scopeError = when {
            state.selectedYearId == null -> "Choose the year this notice is for."
            target == null -> "Choose the shift this notice is for."
            else -> null
        }

        if (titleError != null || contentError != null || linkError != null || target == null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    contentError = contentError,
                    linkError = linkError,
                    scopeError = scopeError
                )
            }
            return
        }

        _uiState.update { it.copy(isPosting = true, error = null) }
        viewModelScope.launch {
            val draft = NoticeDraft(
                title = state.title.trim(),
                content = state.content.trim(),
                category = state.category,
                priority = state.priority,
                driveUrl = state.driveUrl.trim().takeIf { it.isNotEmpty() },
                target = target
            )
            when (val result = repository.publishNotice(draft)) {
                is NoticesResult.Success -> _uiState.update {
                    it.copy(
                        isPosting = false,
                        isFormOpen = false,
                        notices = listOf(result.value) + it.notices,
                        title = "",
                        content = "",
                        driveUrl = "",
                        selectedYearId = null,
                        selectedShiftId = null,
                        notice = "Notice posted.",
                        error = null
                    )
                }
                is NoticesResult.Failure -> _uiState.update {
                    it.copy(isPosting = false, error = result.message)
                }
            }
        }
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 120
    }
}

class NoticesViewModelFactory(
    private val repository: NoticesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(NoticesViewModel::class.java)) {
            "Unknown ViewModel ${modelClass.name}"
        }
        return NoticesViewModel(repository) as T
    }
}