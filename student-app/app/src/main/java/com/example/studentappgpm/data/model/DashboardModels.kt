package com.example.studentappgpm.data.model

import androidx.compose.ui.graphics.Color

/**
 * Domain & UI models for the MyGPM Home / Dashboard screen.
 * Aligned with MyGPM API Contract v3.0 capabilities and product UI requirements.
 */

/**
 * An individual lecture / lab session in Today's Schedule.
 * Aligned with future Contract v3.0 GET /timetable domain fields:
 * subject, time, room/lab, optional practical group.
 */
data class ScheduleItem(
    val id: String,
    val time: String,
    val subjectName: String,
    val location: String,
    val dotColorHex: Long // ARGB color value for the status dot
)

/**
 * Overall attendance percentage and status summary.
 * Aligned with future Contract v3.0 GET /attendance/analytics.
 */
data class AttendanceSummary(
    val percentage: Int,
    val statusMessage: String
)

/**
 * Subject-level attendance item for the Subject Attendance card.
 * Aligned with future Contract v3.0 GET /attendance/analytics.
 */
data class SubjectAttendanceItem(
    val subjectName: String,
    val percentage: Int,
    val progressColorHex: Long
)

/**
 * Newly uploaded notice item.
 * Aligned with future Contract v3.0 GET /notices.
 */
data class NoticeSummary(
    val id: String,
    val title: String,
    val updatedDate: String,
    val isNew: Boolean = true
)

/**
 * Quick access item notification badge status.
 * Aligned with future Contract v3.0 GET /notifications.
 */
data class QuickAccessBadge(
    val noticesUnreadCount: Int = 1
)

/**
 * Current authenticated student header details.
 * Aligned with future Contract v3.0 GET /students/me & /profiles.
 */
data class StudentHeaderInfo(
    val greeting: String,
    val subtitle: String,
    val studentName: String,
    val isOnline: Boolean = true,
    /**
     * Identifies the student so a device-local display name can be scoped to them.
     * Null when unknown, in which case no local name is applied.
     */
    val studentProfileId: String? = null
)

/**
 * Aggregated dashboard data container supplied by DashboardRepository.
 *
 * [overallAttendance] and [latestNotice] are null when the dashboard could not reach
 * the server, or when nothing has been published. They are never substituted with a
 * placeholder figure: a fabricated 100% or an invented notice is worse than an
 * explicit "unable to refresh" state.
 */
data class DashboardData(
    val headerInfo: StudentHeaderInfo,
    val todaySchedule: List<ScheduleItem>,
    val overallAttendance: AttendanceSummary?,
    val quickAccessBadge: QuickAccessBadge,
    val latestNotice: NoticeSummary?,
    val subjectAttendanceList: List<SubjectAttendanceItem>
)
