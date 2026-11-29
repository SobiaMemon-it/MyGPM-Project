package com.example.studentappgpm.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentappgpm.data.model.DashboardData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.AssignmentsRepository
import com.example.studentappgpm.data.repository.CollegeHubRepository
import com.example.studentappgpm.data.repository.CurriculumRepository
import com.example.studentappgpm.data.repository.DashboardRepository
import com.example.studentappgpm.data.repository.NotesRepository
import com.example.studentappgpm.data.repository.NoticesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Content type tag for global search results displayed on the Home screen.
 */
enum class GlobalSearchContentType(val label: String) {
    NOTES("Notes"),
    NOTICE("Notice"),
    ASSIGNMENT("Assignment"),
    CURRICULUM("Curriculum"),
    COLLEGE_HUB("College Hub")
}

/**
 * A single global search result combining content from multiple data sources.
 */
data class GlobalSearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val contentType: GlobalSearchContentType
)

/**
 * UI State for the Home / Dashboard screen.
 */
data class DashboardUiState(
    val isLoading: Boolean = false,
    val dashboardData: DashboardData? = null,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val globalSearchResults: List<GlobalSearchResult> = emptyList()
)

/**
 * ViewModel for Home / Dashboard screen.
 * Follows unidirectional data flow (UDF) pattern.
 *
 * Supports GLOBAL APP SEARCH from the Home screen by querying
 * all content repositories (Notes, Notices, Assignments, Curriculum, College Hub)
 * and merging results tagged by content type.
 */
class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val notesRepository: NotesRepository? = null,
    private val noticesRepository: NoticesRepository? = null,
    private val assignmentsRepository: AssignmentsRepository? = null,
    private val curriculumRepository: CurriculumRepository? = null,
    private val collegeHubRepository: CollegeHubRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(isLoading = true))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        paintCachedSnapshot()
        loadDashboardData()
    }

    /**
     * Emits the cached timetable immediately so the first frame is not a spinner.
     *
     * No network is involved: the repository reads the on-device timetable cache, and
     * the in-flight revalidation then replaces this state with fresh data. When nothing
     * is cached the loading state stays, which is the correct first-run experience.
     */
    private fun paintCachedSnapshot() {
        val cached = dashboardRepository.getCachedSnapshot() ?: return
        _uiState.update {
            it.copy(
                isLoading = it.dashboardData == null,
                dashboardData = it.dashboardData ?: cached
            )
        }
    }

    fun loadDashboardData() {
        viewModelScope.launch {
            // Only show the blocking spinner when there is nothing on screen yet;
            // a pull-to-refresh or tab revisit should not blank out cached content.
            _uiState.update { it.copy(isLoading = it.dashboardData == null, errorMessage = null) }
            when (val result = dashboardRepository.getDashboardData()) {
                is ResourceResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            dashboardData = result.data,
                            errorMessage = null
                        )
                    }
                }
                is ResourceResult.Error -> {
                    // Keep any cached timetable on screen: losing the schedule to an
                    // error banner is worse than showing slightly stale classes.
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
                is ResourceResult.Loading -> {
                    _uiState.update { it.copy(isLoading = true) }
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    //  GLOBAL SEARCH
    // ─────────────────────────────────────────────────────────────────────

    /** Toggle search bar visibility on/off. */
    fun toggleSearch() {
        _uiState.update {
            val newActive = !it.isSearchActive
            it.copy(
                isSearchActive = newActive,
                searchQuery = if (!newActive) "" else it.searchQuery,
                globalSearchResults = if (!newActive) emptyList() else it.globalSearchResults
            )
        }
    }

    /** Update search query and run global search across all repositories. */
    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (query.isBlank()) {
            _uiState.update { it.copy(globalSearchResults = emptyList()) }
            return
        }
        performGlobalSearch(query)
    }

    /** Clear search query and restore normal dashboard content. */
    fun clearSearch() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                isSearchActive = false,
                globalSearchResults = emptyList()
            )
        }
    }

    /**
     * Perform global search across all content repositories.
     * Each repository is queried independently and results are merged
     * with content-type tags.
     */
    private fun performGlobalSearch(query: String) {
        viewModelScope.launch {
            val lowerQuery = query.lowercase().trim()
            val results = mutableListOf<GlobalSearchResult>()

            // 1. Search Notes
            notesRepository?.let { repo ->
                when (val result = repo.searchResources(lowerQuery)) {
                    is ResourceResult.Success -> {
                        result.data.forEach { resource ->
                            results.add(
                                GlobalSearchResult(
                                    id = "notes_${resource.id}",
                                    title = resource.title,
                                    subtitle = resource.subjectName,
                                    contentType = GlobalSearchContentType.NOTES
                                )
                            )
                        }
                    }
                    else -> { /* Skip on error */ }
                }
            }

            // 2. Search Notices
            noticesRepository?.let { repo ->
                when (val result = repo.searchNotices(lowerQuery)) {
                    is ResourceResult.Success -> {
                        result.data.forEach { notice ->
                            results.add(
                                GlobalSearchResult(
                                    id = "notice_${notice.id}",
                                    title = notice.title,
                                    subtitle = "${notice.category.label} • ${notice.date}",
                                    contentType = GlobalSearchContentType.NOTICE
                                )
                            )
                        }
                    }
                    else -> { /* Skip on error */ }
                }
            }

            // 3. Search Assignments
            assignmentsRepository?.let { repo ->
                when (val result = repo.searchAssignments(lowerQuery)) {
                    is ResourceResult.Success -> {
                        result.data.forEach { assignment ->
                            results.add(
                                GlobalSearchResult(
                                    id = "assign_${assignment.id}",
                                    title = "${assignment.assignmentName} — ${assignment.subjectName}",
                                    subtitle = assignment.description,
                                    contentType = GlobalSearchContentType.ASSIGNMENT
                                )
                            )
                        }
                    }
                    else -> { /* Skip on error */ }
                }
            }

            // 4. Search Curriculum
            curriculumRepository?.let { repo ->
                when (val result = repo.searchSubjects(lowerQuery)) {
                    is ResourceResult.Success -> {
                        result.data.semesters.forEach { semester ->
                            semester.subjects.forEach { subject ->
                                results.add(
                                    GlobalSearchResult(
                                        id = "curriculum_${subject.id}",
                                        title = subject.name,
                                        subtitle = "Semester ${semester.semesterNumber}",
                                        contentType = GlobalSearchContentType.CURRICULUM
                                    )
                                )
                            }
                        }
                    }
                    else -> { /* Skip on error */ }
                }
            }

            // 5. Search College Hub
            collegeHubRepository?.let { repo ->
                when (val result = repo.searchQuickLinks(lowerQuery)) {
                    is ResourceResult.Success -> {
                        result.data.forEach { link ->
                            results.add(
                                GlobalSearchResult(
                                    id = "hub_${link.id}",
                                    title = link.title,
                                    subtitle = link.subtitle,
                                    contentType = GlobalSearchContentType.COLLEGE_HUB
                                )
                            )
                        }
                    }
                    else -> { /* Skip on error */ }
                }
            }

            _uiState.update { it.copy(globalSearchResults = results) }
        }
    }
}
