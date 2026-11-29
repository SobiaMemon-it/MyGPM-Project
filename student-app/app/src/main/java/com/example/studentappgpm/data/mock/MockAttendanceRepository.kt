package com.example.studentappgpm.data.mock

import com.example.studentappgpm.data.model.AttendanceData
import com.example.studentappgpm.data.model.AttendanceDateRecord
import com.example.studentappgpm.data.model.AttendanceHistoryItem
import com.example.studentappgpm.data.model.AttendanceStatus
import com.example.studentappgpm.data.model.AttendanceSummaryData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.SubjectAttendance
import com.example.studentappgpm.data.repository.AttendanceRepository
import kotlinx.coroutines.delay

/**
 * Mock implementation of AttendanceRepository for the frontend-only development stage.
 *
 * All mock data is centralized here for easy replacement when backend is connected.
 * When real API integration is done:
 * - Subject attendance comes from GET /attendance/analytics
 * - Date records come from GET /attendance/analytics (per subject)
 * - History comes from GET /attendance/history
 * - Marking attendance uses POST /attendance/mark
 *
 * IMPORTANT: This is TEMPORARY mock data. Do NOT scatter these values in the UI.
 */
class MockAttendanceRepository : AttendanceRepository {

    private val mockSubjects = listOf(
        SubjectAttendance(
            id = "subj_cn",
            subjectName = "Computer Networks",
            attended = 22,
            totalClasses = 25,
            percentage = 88,
            progressColorHex = 0xFF10B981, // Emerald green
            iconType = "network"
        ),
        SubjectAttendance(
            id = "subj_os",
            subjectName = "Operating System",
            attended = 18,
            totalClasses = 24,
            percentage = 75,
            progressColorHex = 0xFF3B82F6, // Blue
            iconType = "computer"
        ),
        SubjectAttendance(
            id = "subj_py",
            subjectName = "Python Programming",
            attended = 27,
            totalClasses = 30,
            percentage = 90,
            progressColorHex = 0xFF8B5CF6, // Purple
            iconType = "code"
        ),
        SubjectAttendance(
            id = "subj_wt",
            subjectName = "Web Technology",
            attended = 14,
            totalClasses = 20,
            percentage = 70,
            progressColorHex = 0xFFF59E0B, // Amber
            iconType = "web"
        )
    )

    // Date records keyed by subject ID
    // Only Present and Absent dates are stored. No "No Class" status.
    private val mockDateRecords: Map<String, List<AttendanceDateRecord>> = mapOf(
        "subj_cn" to listOf(
            AttendanceDateRecord(5, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(6, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(7, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(8, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(9, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(10, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(11, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(12, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(13, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(14, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(15, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(19, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(20, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(21, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(22, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(26, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(27, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(28, 5, 2025, AttendanceStatus.PRESENT)
        ),
        "subj_os" to listOf(
            AttendanceDateRecord(5, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(6, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(7, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(8, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(9, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(12, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(13, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(14, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(15, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(19, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(20, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(21, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(22, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(26, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(27, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(28, 5, 2025, AttendanceStatus.PRESENT)
        ),
        "subj_py" to listOf(
            AttendanceDateRecord(5, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(6, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(7, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(8, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(9, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(12, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(13, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(14, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(15, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(19, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(20, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(21, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(22, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(26, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(27, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(28, 5, 2025, AttendanceStatus.ABSENT)
        ),
        "subj_wt" to listOf(
            AttendanceDateRecord(5, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(6, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(7, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(8, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(9, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(12, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(13, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(14, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(15, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(19, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(20, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(21, 5, 2025, AttendanceStatus.ABSENT),
            AttendanceDateRecord(22, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(26, 5, 2025, AttendanceStatus.PRESENT),
            AttendanceDateRecord(27, 5, 2025, AttendanceStatus.PRESENT)
        )
    )

    private val mockHistory = listOf(
        AttendanceHistoryItem(
            id = "hist_1",
            date = "18 Sep 2026",
            subjectName = "Computer Networks",
            status = AttendanceStatus.PRESENT,
            time = "10:30 AM",
            iconType = "network"
        ),
        AttendanceHistoryItem(
            id = "hist_2",
            date = "17 Sep 2026",
            subjectName = "Operating System",
            status = AttendanceStatus.ABSENT,
            time = "9:30 AM",
            iconType = "computer"
        ),
        AttendanceHistoryItem(
            id = "hist_3",
            date = "16 Sep 2026",
            subjectName = "Python Programming",
            status = AttendanceStatus.PRESENT,
            time = "11:30 AM",
            iconType = "code"
        ),
        AttendanceHistoryItem(
            id = "hist_4",
            date = "15 Sep 2026",
            subjectName = "Web Technology",
            status = AttendanceStatus.PRESENT,
            time = "10:00 AM",
            iconType = "web"
        )
    )

    private val mockSummary = AttendanceSummaryData(
        totalClasses = 100,
        presentCount = 82,
        absentCount = 18,
        overallPercentage = 82
    )

    override suspend fun getAttendanceData(forceRefresh: Boolean): ResourceResult<AttendanceData> {
        delay(150)
        return ResourceResult.Success(
            AttendanceData(
                subjectAttendanceList = mockSubjects,
                dateRecords = mockDateRecords,
                historyItems = mockHistory,
                summary = mockSummary
            )
        )
    }

    override suspend fun getDateRecordsForSubject(
        subjectId: String
    ): ResourceResult<List<AttendanceDateRecord>> {
        delay(50)
        val records = mockDateRecords[subjectId] ?: emptyList()
        return ResourceResult.Success(records)
    }

    override suspend fun markAttendance(
        sessionCode: String,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Double?
    ): ResourceResult<com.example.studentappgpm.data.model.AttendanceMarkResult> {
        // Simulate network delay and location verification
        delay(800)
        return if (sessionCode.isNotBlank()) {
            com.example.studentappgpm.data.model.ResourceResult.Success(
                com.example.studentappgpm.data.model.AttendanceMarkResult(
                    isSuccess = true,
                    code = "MARKED_PRESENT",
                    message = "Attendance marked successfully!",
                    subjectName = "Cloud Computing",
                    distanceMeters = 18.5
                )
            )
        } else {
            com.example.studentappgpm.data.model.ResourceResult.Error(
                "Invalid session code"
            )
        }
    }
}
