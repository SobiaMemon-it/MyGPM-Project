package com.example.studentappgpm.data.model

import kotlinx.serialization.Serializable

/**
 * Domain & UI models for the MyGPM Attendance screen.
 */

/**
 * Attendance status for a specific date.
 * Only two statuses exist: Present and Absent.
 * Dates with no attendance marking are simply not included.
 */
@Serializable
enum class AttendanceStatus {
    PRESENT,
    ABSENT
}

/**
 * Subject-level attendance summary for the Subject Wise tab.
 * Aligned with future GET /attendance/analytics response.
 */
@Serializable
data class SubjectAttendance(
    val id: String,
    val subjectName: String,
    val attended: Int,
    val totalClasses: Int,
    val percentage: Int,
    /** ARGB color value for the progress bar */
    val progressColorHex: Long,
    /** Icon type for subject-specific icon tinting */
    val iconType: String = "default"
)

/**
 * A single date's attendance record for the calendar view.
 */
@Serializable
data class AttendanceDateRecord(
    val day: Int,
    val month: Int,
    val year: Int,
    val status: AttendanceStatus
)

/**
 * A single attendance history entry.
 * Aligned with future GET /attendance/history response.
 */
@Serializable
data class AttendanceHistoryItem(
    val id: String,
    val date: String,
    val subjectName: String,
    val status: AttendanceStatus,
    val time: String,
    val iconType: String = "default"
)

/**
 * Overall attendance summary statistics.
 * Aligned with future GET /attendance/analytics response.
 */
@Serializable
data class AttendanceSummaryData(
    val totalClasses: Int,
    val presentCount: Int,
    val absentCount: Int,
    val overallPercentage: Int
)

/**
 * Session state for the "Mark Today's Attendance" flow.
 */
enum class SessionState {
    IDLE,
    VERIFYING_LOCATION,
    LOCATION_VERIFIED,
    ATTENDANCE_MARKED,
    LOCATION_FAILED,
    SESSION_INVALID
}

/**
 * Aggregated attendance data container supplied by AttendanceRepository.
 */
@Serializable
data class AttendanceData(
    val subjectAttendanceList: List<SubjectAttendance>,
    val dateRecords: Map<String, List<AttendanceDateRecord>>,
    val historyItems: List<AttendanceHistoryItem>,
    val summary: AttendanceSummaryData
)

/**
 * Result returned from joining / marking an attendance session.
 */
data class AttendanceMarkResult(
    val isSuccess: Boolean,
    val code: String? = null,
    val message: String,
    val subjectName: String? = null,
    val distanceMeters: Double? = null
)
