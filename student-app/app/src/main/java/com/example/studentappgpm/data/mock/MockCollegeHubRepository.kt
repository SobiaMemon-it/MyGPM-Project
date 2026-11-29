package com.example.studentappgpm.data.mock

import com.example.studentappgpm.data.model.CollegeHubData
import com.example.studentappgpm.data.model.CollegeHubLinkType
import com.example.studentappgpm.data.model.QuickLinkItem
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.CollegeHubRepository
import kotlinx.coroutines.delay

/**
 * Mock implementation of CollegeHubRepository for the frontend-only development stage.
 *
 * All portal URLs are centralized here for easy replacement when backend is connected:
 * - MIS/GPM link will come from GET /mis-link
 * - Timetable data will come from GET /timetable (shared with Dashboard)
 * - Other URLs will use configured/admin-provided values
 *
 * IMPORTANT: These are temporary mock URLs. Do NOT hard-code them in UI or other screens.
 */
class MockCollegeHubRepository : CollegeHubRepository {

    // ─────────────────────────────────────────────────────────────────────────
    //  CENTRALIZED MOCK URLS
    //  Replace these with real URLs or API responses when backend is connected.
    // ─────────────────────────────────────────────────────────────────────────

    companion object {
        /** Official college website URL */
        private const val COLLEGE_WEBSITE_URL = "https://www.gpmumbai.ac.in"

        /**
         * Student Portal (MIS/GPM) URL.
         * Future: Replace with response from GET /mis-link endpoint.
         */
        private const val STUDENT_PORTAL_URL = "https://gpmmis.usm.net.in"

        /** Examination portal URL */
        private const val EXAMINATION_PORTAL_URL = "https://msbte.org.in"

        /** Academic calendar URL */
        private const val ACADEMIC_CALENDAR_URL = "https://www.gpmumbai.ac.in/gpmweb/academic_calender.php"

        /** Internships and placements URL */
        private const val INTERNSHIPS_PLACEMENTS_URL = "https://www.gpmumbai.ac.in/gpmweb/tpo.php"
    }

    private val mockQuickLinks = listOf(
        QuickLinkItem(
            id = "link_college_website",
            title = "College Website",
            subtitle = "Go to official website",
            url = COLLEGE_WEBSITE_URL,
            linkType = CollegeHubLinkType.COLLEGE_WEBSITE
        ),
        QuickLinkItem(
            id = "link_student_portal",
            title = "Student Portal",
            subtitle = "Login to student portal (MIS/GPM)",
            url = STUDENT_PORTAL_URL,
            linkType = CollegeHubLinkType.STUDENT_PORTAL
        ),
        QuickLinkItem(
            id = "link_examination_portal",
            title = "Examination Portal",
            subtitle = "Check exam related information",
            url = EXAMINATION_PORTAL_URL,
            linkType = CollegeHubLinkType.EXAMINATION_PORTAL
        ),
        QuickLinkItem(
            id = "link_academic_calendar",
            title = "Academic Calendar",
            subtitle = "View academic schedule & holidays",
            url = ACADEMIC_CALENDAR_URL,
            linkType = CollegeHubLinkType.ACADEMIC_CALENDAR
        ),
        QuickLinkItem(
            id = "link_timetable",
            title = "Timetable",
            subtitle = "View your class timetable",
            url = null, // Internal navigation — no external URL
            linkType = CollegeHubLinkType.TIMETABLE
        ),
        QuickLinkItem(
            id = "link_internships_placements",
            title = "Internships and Placements",
            subtitle = "Explore opportunities & career updates",
            url = INTERNSHIPS_PLACEMENTS_URL,
            linkType = CollegeHubLinkType.INTERNSHIPS_PLACEMENTS
        )
    )

    override suspend fun getCollegeHubData(): ResourceResult<CollegeHubData> {
        // Simulate local fast fetch
        delay(120)

        return ResourceResult.Success(
            CollegeHubData(
                quickLinks = mockQuickLinks,
                bannerText = "Everything you need,\nright here!",
                infoCardTitle = "Stay connected with your college.",
                infoCardSubtitle = "All the important portals and resources,\njust a tap away!"
            )
        )
    }

    override suspend fun getMisPortalLink(): ResourceResult<String> {
        // Future: Replace with actual GET /mis-link API call
        delay(50)
        return ResourceResult.Success(STUDENT_PORTAL_URL)
    }

    override suspend fun searchQuickLinks(query: String): ResourceResult<List<QuickLinkItem>> {
        delay(50)
        if (query.isBlank()) {
            return ResourceResult.Success(mockQuickLinks)
        }
        val lowerQuery = query.lowercase()
        val filtered = mockQuickLinks.filter { link ->
            link.title.lowercase().contains(lowerQuery) ||
                link.subtitle.lowercase().contains(lowerQuery)
        }
        return ResourceResult.Success(filtered)
    }
}
