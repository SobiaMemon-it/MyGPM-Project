package com.example.studentappgpm.ui.screens.assignments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentappgpm.data.model.AssignmentItem
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.AssignmentsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI State for the Assignments screen.
 *
 * NOTE: There is intentionally NO status filtering (completed/pending/overdue).
 * The real TR/assignment system does not provide such categorization.
 */
data class AssignmentsUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val allAssignments: List<AssignmentItem> = emptyList(),
    val displayedAssignments: List<AssignmentItem> = emptyList(),
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val selectedAssignment: AssignmentItem? = null
)

/**
 * ViewModel for the Assignments screen following Unidirectional Data Flow (UDF).
 * Consistent with the established NotesViewModel / NoticesViewModel pattern.
 */
class AssignmentsViewModel(
    private val assignmentsRepository: AssignmentsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssignmentsUiState(isLoading = true))
    val uiState: StateFlow<AssignmentsUiState> = _uiState.asStateFlow()

    init {
        loadAssignments()
    }

    /**
     * Load assignments from the repository.
     */
    fun loadAssignments() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = assignmentsRepository.getAssignments()) {
                is ResourceResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            allAssignments = result.data,
                            displayedAssignments = result.data,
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

    /**
     * Toggle search bar visibility.
     */
    fun toggleSearch() {
        _uiState.update {
            val newActive = !it.isSearchActive
            it.copy(
                isSearchActive = newActive,
                searchQuery = if (!newActive) "" else it.searchQuery,
                displayedAssignments = if (!newActive) it.allAssignments else it.displayedAssignments
            )
        }
    }

    /**
     * Update search query and dynamically filter assignments.
     */
    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applySearch()
    }

    /**
     * Clear search and restore full list.
     */
    fun clearSearch() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                isSearchActive = false,
                displayedAssignments = it.allAssignments
            )
        }
    }

    /**
     * Select an assignment to view its details.
     */
    fun selectAssignment(assignment: AssignmentItem?) {
        _uiState.update { it.copy(selectedAssignment = assignment) }
    }

    /**
     * Dismiss the assignment detail view.
     */
    fun dismissAssignmentDetail() {
        _uiState.update { it.copy(selectedAssignment = null) }
    }

    /**
     * Apply search filtering across subject name, assignment name, and description.
     */
    private fun applySearch() {
        val state = _uiState.value
        val query = state.searchQuery.trim().lowercase()

        val filtered = if (query.isEmpty()) {
            state.allAssignments
        } else {
            state.allAssignments.filter { item ->
                item.subjectName.lowercase().contains(query) ||
                    item.assignmentName.lowercase().contains(query) ||
                    item.description.lowercase().contains(query)
            }
        }

        _uiState.update { it.copy(displayedAssignments = filtered) }
    }
}
