package com.example.studentappgpm.data.model

/**
 * Domain & UI models for the College Hub screen.
 *
 * Structured for easy future mapping to MyGPM API Contract v3.0:
 * - GET /mis-link → Student Portal (MIS/GPM) URL
 * - GET /timetable → Timetable data (shared with Dashboard)
 *
 * Other portal URLs (College Website, Examination Portal, Academic Calendar,
 * Internships and Placements) currently use mock/local URLs because the
 * approved API contract does not define dedicated endpoints for them.
 *
 * Current implementation uses mock data only.
 */

/**
 * Type of quick-link item in College Hub.
 * Used for icon/color mapping and action routing.
 */
enum class CollegeHubLinkType {
    COLLEGE_WEBSITE,
    STUDENT_PORTAL,
    EXAMINATION_PORTAL,
    ACADEMIC_CALENDAR,
    TIMETABLE,
    INTERNSHIPS_PLACEMENTS
}

/**
 * An individual quick-link card in the College Hub.
 *
 * @param id Unique identifier for the link item.
 * @param title Display title (e.g. "College Website").
 * @param subtitle Description text below the title.
 * @param url External URL to open. Null for internal navigation (e.g. Timetable).
 * @param linkType Type enum for icon/color/action mapping.
 */
data class QuickLinkItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String? = null,
    val linkType: CollegeHubLinkType
)

/**
 * Aggregated College Hub data container supplied by CollegeHubRepository.
 */
data class CollegeHubData(
    val quickLinks: List<QuickLinkItem>,
    val bannerText: String,
    val infoCardTitle: String,
    val infoCardSubtitle: String
)
