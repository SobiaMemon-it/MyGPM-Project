package com.example.studentappgpm.ui.screens.notices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentappgpm.data.model.NoticeCategory
import com.example.studentappgpm.data.model.NoticeFilterTab
import com.example.studentappgpm.data.model.NoticeItem
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.NoticesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI State for the Notices screen.
 */
data class NoticesUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val allNotices: List<NoticeItem> = emptyList(),
    val displayedNotices: List<NoticeItem> = emptyList(),
    val featuredImportantNotice: NoticeItem? = null,
    val selectedTab: NoticeFilterTab = NoticeFilterTab.ALL,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val showAllNotices: Boolean = false,
    val selectedNoticeForDetail: NoticeItem? = null
)

/**
 * ViewModel for the Notices screen following Unidirectional Data Flow (UDF).
 */
class NoticesViewModel(
    private val noticesRepository: NoticesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoticesUiState(isLoading = true))
    val uiState: StateFlow<NoticesUiState> = _uiState.asStateFlow()

    /**
     * Load notices from the repository and compute initial state.
     */
    fun loadNotices() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = noticesRepository.getNotices()) {
                is ResourceResult.Success -> {
                    val notices = result.data
                    // Determine the most recently uploaded Important notice dynamically
                    val latestImportant = notices
                        .filter { it.isImportant || it.category == NoticeCategory.IMPORTANT }
                        .maxByOrNull { it.uploadedAt }

                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            allNotices = notices,
                            featuredImportantNotice = latestImportant,
                            errorMessage = null
                        )
                    }
                    applyFilters()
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
     * Reload whenever the screen is opened.
     *
     * This ViewModel outlives a single visit to the screen, so a list loaded when the nav
     * graph was built went stale: a notice posted afterwards showed on the dashboard,
     * which refetches on every visit, but not in the notices list. Notices change often
     * enough that showing a known-outdated list is worse than one cheap RLS-scoped query.
     *
     * The eager `init` load is gone so the first open costs one request rather than two.
     */
    fun onScreenEntered() {
        loadNotices()
    }

    /**
     * Select a filter tab (All, Important, Exams).
     */
    fun selectTab(tab: NoticeFilterTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                searchQuery = "",
                isSearchActive = false
            )
        }
        applyFilters()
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
        applyFilters()
    }

    /**
     * Update search query and dynamically filter notices.
     */
    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilters()
    }

    /**
     * Clear search query.
     */
    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", isSearchActive = false) }
        applyFilters()
    }

    /**
     * Toggle "View all" to expand or collapse the full notice list.
     */
    fun toggleShowAll() {
        _uiState.update { it.copy(showAllNotices = !it.showAllNotices) }
        applyFilters()
    }

    /**
     * Select a notice to view its details.
     */
    fun selectNoticeForDetail(notice: NoticeItem?) {
        _uiState.update { it.copy(selectedNoticeForDetail = notice) }
    }

    /**
     * Dismiss the notice detail view.
     */
    fun dismissNoticeDetail() {
        _uiState.update { it.copy(selectedNoticeForDetail = null) }
    }

    /**
     * Core filtering logic combining active tab, search query, and showAll toggle.
     */
    private fun applyFilters() {
        val state = _uiState.value
        val all = state.allNotices
        val query = state.searchQuery.trim().lowercase()

        // Filter by tab
        val tabFiltered = when (state.selectedTab) {
            NoticeFilterTab.ALL -> {
                // The banner notice is dropped from the collapsed list so it is not shown
                // twice. When the banner is the only notice that would leave the list
                // empty directly beneath the banner, reading as a contradiction, so the
                // banner is kept in that case rather than reporting no notices at all.
                val nonFeatured = all.filter { it.id != state.featuredImportantNotice?.id }
                val collapsed = if (nonFeatured.isEmpty() && all.isNotEmpty()) all else nonFeatured
                if (state.showAllNotices) {
                    all
                } else {
                    collapsed.take(5)
                }
            }
            NoticeFilterTab.IMPORTANT -> {
                val importantOnly = all.filter { it.isImportant || it.category == NoticeCategory.IMPORTANT }
                if (state.showAllNotices) importantOnly else importantOnly.take(5)
            }
            NoticeFilterTab.EXAMS -> {
                val examsOnly = all.filter { it.category == NoticeCategory.EXAM }
                if (state.showAllNotices) examsOnly else examsOnly.take(5)
            }
        }

        // Apply search query if present
        val searchFiltered = if (query.isEmpty()) {
            tabFiltered
        } else {
            // When searching, search across all notices
            all.filter { item ->
                item.title.lowercase().contains(query) ||
                    item.category.label.lowercase().contains(query) ||
                    item.description.lowercase().contains(query) ||
                    item.department.lowercase().contains(query)
            }
        }

        _uiState.update { it.copy(displayedNotices = searchFiltered) }
    }
}
