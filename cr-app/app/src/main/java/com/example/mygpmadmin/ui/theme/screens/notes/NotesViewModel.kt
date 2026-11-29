package com.example.mygpmadmin.ui.theme.screens.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygpmadmin.data.model.Note
import com.example.mygpmadmin.data.model.NoteDraft
import com.example.mygpmadmin.data.model.NoteShiftOption
import com.example.mygpmadmin.data.model.NoteTarget
import com.example.mygpmadmin.data.model.NoteYearOption
import com.example.mygpmadmin.data.repository.DriveLinks
import com.example.mygpmadmin.data.repository.NotesRepository
import com.example.mygpmadmin.data.repository.NotesResult
import com.example.mygpmadmin.data.repository.OfferingLabels
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotesUiState(
    val isLoading: Boolean = false,
    val isPosting: Boolean = false,
    val years: List<NoteYearOption> = emptyList(),
    val notes: List<Note> = emptyList(),
    val isFormOpen: Boolean = false,
    val title: String = "",
    val description: String = "",
    val driveUrl: String = "",
    val selectedYearId: String? = null,
    val selectedShiftId: String? = null,
    val selectedOfferingId: String? = null,
    val titleError: String? = null,
    val linkError: String? = null,
    val scopeError: String? = null,
    val error: String? = null,
    val notice: String? = null
) {
    val shifts: List<NoteShiftOption>
        get() = years.firstOrNull { it.classId == selectedYearId }?.shifts.orEmpty()

    val subjects: List<NoteTarget>
        get() = shifts.firstOrNull { it.shiftId == selectedShiftId }?.targets.orEmpty()

    val canPost: Boolean
        get() = !isPosting && selectedOfferingId != null

    val hasNoSubjects: Boolean get() = !isLoading && years.isEmpty()
}

class NotesViewModel(
    private val repository: NotesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotesUiState())
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    /**
     * Two requests only: the staff assignment RPC doubles as the picker source and as the
     * offering label map, so the notes read never needs a join.
     */
    fun refresh() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val targets = when (val result = repository.loadPublishTargets()) {
                is NotesResult.Success -> result.value
                is NotesResult.Failure -> {
                    _uiState.update {
                        it.copy(isLoading = false, error = result.message)
                    }
                    return@launch
                }
            }

            val labels: OfferingLabels = targets
                .flatMap { year -> year.shifts.flatMap { it.targets } }
                .associateBy { it.offeringId }

            when (val result = repository.loadNotes(labels)) {
                is NotesResult.Success -> _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        years = targets,
                        notes = result.value,
                        error = null
                    )
                }
                is NotesResult.Failure -> _uiState.update {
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

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onDriveUrlChange(value: String) {
        _uiState.update { it.copy(driveUrl = value, linkError = null) }
    }

    /** Changing a parent clears the stale child selections so the submit cannot drift. */
    fun onYearSelected(classId: String) {
        _uiState.update {
            it.copy(
                selectedYearId = classId,
                selectedShiftId = null,
                selectedOfferingId = null,
                scopeError = null
            )
        }
    }

    fun onShiftSelected(shiftId: String) {
        _uiState.update {
            it.copy(selectedShiftId = shiftId, selectedOfferingId = null, scopeError = null)
        }
    }

    fun onSubjectSelected(offeringId: String) {
        _uiState.update { it.copy(selectedOfferingId = offeringId, scopeError = null) }
    }

    fun consumeNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun postNote() {
        val state = _uiState.value
        if (state.isPosting) return

        val titleError = when {
            state.title.isBlank() -> "Add a heading for this note."
            state.title.trim().length > MAX_TITLE_LENGTH -> "Keep the heading under $MAX_TITLE_LENGTH characters."
            else -> null
        }
        val linkError = when {
            state.driveUrl.isBlank() -> "Paste the Google Drive link for the document."
            !DriveLinks.isValid(state.driveUrl) ->
                "That does not look like a Google Drive link. Share the file as a Drive link."
            else -> null
        }
        val target = state.subjects.firstOrNull { it.offeringId == state.selectedOfferingId }
        val scopeError = when {
            state.selectedYearId == null -> "Choose the year this note is for."
            state.selectedShiftId == null -> "Choose the shift this note is for."
            target == null -> "Choose the subject this note belongs to."
            else -> null
        }

        if (titleError != null || linkError != null || scopeError != null || target == null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    linkError = linkError,
                    scopeError = scopeError
                )
            }
            return
        }

        _uiState.update { it.copy(isPosting = true, error = null) }
        viewModelScope.launch {
            val draft = NoteDraft(
                title = state.title.trim(),
                description = state.description.trim().takeIf { it.isNotEmpty() },
                driveUrl = DriveLinks.normalize(state.driveUrl),
                target = target
            )
            when (val result = repository.publishNote(draft)) {
                is NotesResult.Success -> _uiState.update {
                    it.copy(
                        isPosting = false,
                        isFormOpen = false,
                        notes = listOf(result.value) + it.notes,
                        title = "",
                        description = "",
                        driveUrl = "",
                        selectedYearId = null,
                        selectedShiftId = null,
                        selectedOfferingId = null,
                        notice = "Note posted.",
                        error = null
                    )
                }
                is NotesResult.Failure -> _uiState.update {
                    it.copy(isPosting = false, error = result.message)
                }
            }
        }
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 120
    }
}

class NotesViewModelFactory(
    private val repository: NotesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(NotesViewModel::class.java)) {
            "Unknown ViewModel ${modelClass.name}"
        }
        return NotesViewModel(repository) as T
    }
}