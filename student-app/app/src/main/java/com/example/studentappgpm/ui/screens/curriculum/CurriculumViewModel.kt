package com.example.studentappgpm.ui.screens.curriculum

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentappgpm.data.model.CurriculumData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.SemesterInfo
import com.example.studentappgpm.data.repository.CurriculumRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI State for the Curriculum screen.
 *
 * NOTE: No progress fields are included because the approved
 * PUT /curriculum/progress endpoint is not yet implemented.
 * Do NOT invent progress calculations or fields.
 */
data class CurriculumUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val curriculum: CurriculumData? = null,
    val displayedSemesters: List<SemesterInfo> = emptyList(),
    val selectedSemesterIndex: Int = 0,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val selectedSemesterForDetail: SemesterInfo? = null
)

/**
 * ViewModel for the Curriculum screen following Unidirectional Data Flow (UDF).
 * Consistent with the established NotesViewModel / NoticesViewModel / AssignmentsViewModel pattern.
 */
class CurriculumViewModel(
    private val curriculumRepository: CurriculumRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CurriculumUiState(isLoading = true))
    val uiState: StateFlow<CurriculumUiState> = _uiState.asStateFlow()

    init {
        loadCurriculum()
    }

    /**
     * Load full curriculum from the repository.
     */
    fun loadCurriculum() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = curriculumRepository.getCurriculum()) {
                is ResourceResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            curriculum = result.data,
                            errorMessage = null
                        )
                    }
                    applyFilterAndSearch()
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
     * Select a semester filter:
     * - 0: All semesters
     * - 1..totalSemesters: Specific semester (e.g. 1 = Sem 1, 2 = Sem 2, etc.)
     */
    fun selectSemester(index: Int) {
        _uiState.update { it.copy(selectedSemesterIndex = index) }
        applyFilterAndSearch()
    }

    /**
     * Toggle search bar visibility.
     */
    fun toggleSearch() {
        _uiState.update {
            val newActive = !it.isSearchActive
            it.copy(
                isSearchActive = newActive,
                searchQuery = if (!newActive) "" else it.searchQuery
            )
        }
        applyFilterAndSearch()
    }

    /**
     * Update search query and dynamically filter curriculum subjects.
     */
    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilterAndSearch()
    }

    /**
     * Clear search and restore filtered curriculum.
     */
    fun clearSearch() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                isSearchActive = false
            )
        }
        applyFilterAndSearch()
    }

    /**
     * Select a semester to navigate to its details.
     */
    fun selectSemesterForDetail(semester: SemesterInfo?) {
        _uiState.update { it.copy(selectedSemesterForDetail = semester) }
    }

    /**
     * Dismiss the semester detail view.
     */
    fun dismissSemesterDetail() {
        _uiState.update { it.copy(selectedSemesterForDetail = null) }
    }

    /**
     * Apply both semester tab filter and search filtering across semester subjects.
     * - selectedSemesterIndex == 0: Show all semesters
     * - selectedSemesterIndex > 0: Show only the matching semester (e.g. 1 = Sem 1)
     */
    private fun applyFilterAndSearch() {
        val state = _uiState.value
        val allSemesters = state.curriculum?.semesters ?: emptyList()
        val semIndex = state.selectedSemesterIndex

        // 1. Filter by selected tab (0 = All, 1..6 = Sem 1..6)
        val semesterFiltered = if (semIndex == 0) {
            allSemesters
        } else {
            allSemesters.filter { it.semesterNumber == semIndex }
        }

        // 2. Filter by search query if any
        val query = state.searchQuery.trim().lowercase()
        val finalFiltered = if (query.isEmpty()) {
            semesterFiltered
        } else {
            semesterFiltered.map { semester ->
                val matchingSubjects = semester.subjects.filter { subject ->
                    subject.name.lowercase().contains(query) ||
                    subject.code.lowercase().contains(query)
                }
                semester.copy(subjects = matchingSubjects, totalSubjects = matchingSubjects.size)
            }.filter { it.subjects.isNotEmpty() }
        }

        _uiState.update { it.copy(displayedSemesters = finalFiltered) }
    }
}
