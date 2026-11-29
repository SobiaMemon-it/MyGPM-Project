package com.example.studentappgpm.ui.screens.collegehub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentappgpm.data.model.CollegeHubData
import com.example.studentappgpm.data.model.QuickLinkItem
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.ScheduleItem
import com.example.studentappgpm.data.repository.CollegeHubRepository
import com.example.studentappgpm.data.repository.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI State for the College Hub screen.
 */
data class CollegeHubUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val collegeHubData: CollegeHubData? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val filteredQuickLinks: List<QuickLinkItem> = emptyList(),
    val showTimetable: Boolean = false,
    val timetableItems: List<ScheduleItem> = emptyList(),
    val isTimetableLoading: Boolean = false
)

/**
 * ViewModel for College Hub screen.
 * Follows unidirectional data flow (UDF) pattern consistent with other ViewModels.
 *
 * @param collegeHubRepository Repository for College Hub quick links and data.
 * @param dashboardRepository Shared repository for timetable data — ensures
 *   Home "Today's Schedule" and College Hub Timetable use the SAME data source.
 */
class CollegeHubViewModel(
    private val collegeHubRepository: CollegeHubRepository,
    private val dashboardRepository: DashboardRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CollegeHubUiState(isLoading = true))
    val uiState: StateFlow<CollegeHubUiState> = _uiState.asStateFlow()

    init {
        loadCollegeHubData()
    }

    fun loadCollegeHubData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = collegeHubRepository.getCollegeHubData()) {
                is ResourceResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            collegeHubData = result.data,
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

    /** Toggle search mode on/off. */
    fun toggleSearch() {
        _uiState.update {
            val newSearchActive = !it.isSearchActive
            it.copy(
                isSearchActive = newSearchActive,
                searchQuery = if (!newSearchActive) "" else it.searchQuery,
                filteredQuickLinks = emptyList()
            )
        }
    }

    /** Update search query and filter quick links. */
    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (query.isBlank()) {
            _uiState.update { it.copy(filteredQuickLinks = emptyList()) }
            return
        }
        viewModelScope.launch {
            when (val result = collegeHubRepository.searchQuickLinks(query)) {
                is ResourceResult.Success -> {
                    _uiState.update { it.copy(filteredQuickLinks = result.data) }
                }
                else -> { /* Keep existing state on error */ }
            }
        }
    }

    /**
     * Show the timetable view.
     * Loads timetable data from the shared DashboardRepository.
     */
    fun showTimetable() {
        _uiState.update { it.copy(showTimetable = true, isTimetableLoading = true) }
        viewModelScope.launch {
            when (val result = dashboardRepository.getDashboardData()) {
                is ResourceResult.Success -> {
                    _uiState.update {
                        it.copy(
                            timetableItems = result.data.todaySchedule,
                            isTimetableLoading = false
                        )
                    }
                }
                is ResourceResult.Error -> {
                    _uiState.update {
                        it.copy(isTimetableLoading = false, timetableItems = emptyList())
                    }
                }
                is ResourceResult.Loading -> {
                    _uiState.update { it.copy(isTimetableLoading = true) }
                }
            }
        }
    }

    /** Hide the timetable view and return to College Hub quick links. */
    fun hideTimetable() {
        _uiState.update { it.copy(showTimetable = false) }
    }
}
