package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.CollegeHubData
import com.example.studentappgpm.data.model.QuickLinkItem
import com.example.studentappgpm.data.model.ResourceResult

/**
 * Repository interface for College Hub screen data.
 *
 * Current implementation uses MockCollegeHubRepository.
 * In future milestones, this interface will be implemented by a real
 * repository calling MyGPM API Contract v3.0 endpoints:
 * - GET /mis-link (for Student Portal / MIS-GPM link)
 * - GET /timetable (shared timetable data, via DashboardRepository)
 *
 * Other portal URLs (College Website, Examination Portal, Academic Calendar,
 * Internships and Placements) will use configured/admin-provided URLs.
 */
interface CollegeHubRepository {
    /** Fetch all College Hub data including quick links and UI text. */
    suspend fun getCollegeHubData(): ResourceResult<CollegeHubData>

    /**
     * Get the MIS/GPM portal link.
     * Prepared for future integration with GET /mis-link endpoint.
     * Currently returns a mock URL.
     */
    suspend fun getMisPortalLink(): ResourceResult<String>

    /** Search/filter quick links by query string (title or subtitle). */
    suspend fun searchQuickLinks(query: String): ResourceResult<List<QuickLinkItem>>
}
