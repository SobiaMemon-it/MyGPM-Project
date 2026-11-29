package com.example.studentappgpm.ui.screens.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentappgpm.data.model.NoteResource
import com.example.studentappgpm.data.model.NoteSubject
import com.example.studentappgpm.data.model.NotesData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.NotesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Tab identifiers for Notes screen.
 */
enum class NotesTab { MY_NOTES, SUBJECTS, PINNED }

/**
 * UI State for the Notes screen.
 */
data class NotesUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val notesData: NotesData? = null,
    val selectedTab: NotesTab = NotesTab.MY_NOTES,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val pinnedResourceIds: Set<String> = emptySet(),
    val selectedSubjectId: String? = null,
    val filteredResources: List<NoteResource> = emptyList(),
    val showAllRecent: Boolean = false
)

/**
 * ViewModel for Notes screen.
 * Follows unidirectional data flow (UDF) pattern consistent with DashboardViewModel.
 */
class NotesViewModel(
    private val notesRepository: NotesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotesUiState(isLoading = true))
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    init {
        loadNotesData()
    }

    /**
     * Reload only when the previous attempt failed.
     *
     * This ViewModel is created with the nav graph, so its first load can run before the
     * student has signed in and fail for want of a session. Without this the screen kept
     * reporting "Please sign in to view notes." for the rest of the session even though
     * the student was signed in.
     */
    fun retryIfFailed() {
        if (_uiState.value.errorMessage != null) loadNotesData()
    }

    fun loadNotesData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = notesRepository.getNotesData()) {
                is ResourceResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            notesData = result.data,
                            errorMessage = null
                        )
                    }
                }
                is ResourceResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
                is ResourceResult.Loading -> {
                    _uiState.update { it.copy(isLoading = true) }
                }
            }
        }
    }

    /** Switch between My Notes / Subjects / Pinned tabs. */
    fun selectTab(tab: NotesTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                selectedSubjectId = null,
                showAllRecent = false,
                searchQuery = "",
                isSearchActive = false
            )
        }
    }

    /** Toggle search mode on/off. */
    fun toggleSearch() {
        _uiState.update {
            val newSearchActive = !it.isSearchActive
            it.copy(
                isSearchActive = newSearchActive,
                searchQuery = if (!newSearchActive) "" else it.searchQuery,
                filteredResources = emptyList()
            )
        }
    }

    /** Update search query and filter resources. */
    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (query.isBlank()) {
            _uiState.update { it.copy(filteredResources = emptyList()) }
            return
        }
        viewModelScope.launch {
            when (val result = notesRepository.searchResources(query)) {
                is ResourceResult.Success -> {
                    _uiState.update { it.copy(filteredResources = result.data) }
                }
                else -> { /* Keep existing state on error */ }
            }
        }
    }

    /** Toggle pin state for a resource. */
    fun togglePin(resourceId: String) {
        _uiState.update {
            val newPinned = it.pinnedResourceIds.toMutableSet()
            if (newPinned.contains(resourceId)) {
                newPinned.remove(resourceId)
            } else {
                newPinned.add(resourceId)
            }
            it.copy(pinnedResourceIds = newPinned)
        }
    }

    /** Select a subject to filter resources. */
    fun selectSubject(subjectId: String) {
        _uiState.update { it.copy(selectedSubjectId = subjectId) }
        viewModelScope.launch {
            when (val result = notesRepository.getResourcesBySubject(subjectId)) {
                is ResourceResult.Success -> {
                    _uiState.update { it.copy(filteredResources = result.data) }
                }
                else -> { /* Keep existing state on error */ }
            }
        }
    }

    /** Clear subject filter and show all resources. */
    fun clearSubjectFilter() {
        _uiState.update {
            it.copy(selectedSubjectId = null, filteredResources = emptyList())
        }
    }

    /** Toggle showing all recently added resources vs. top 3. */
    fun toggleShowAllRecent() {
        _uiState.update { it.copy(showAllRecent = !it.showAllRecent) }
    }

    /** Get pinned resources from current data. */
    fun getPinnedResources(): List<NoteResource> {
        val state = _uiState.value
        val allResources = state.notesData?.allResources ?: return emptyList()
        return allResources.filter { state.pinnedResourceIds.contains(it.id) }
    }
}
