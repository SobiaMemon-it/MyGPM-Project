package com.example.studentappgpm.data.mock

import com.example.studentappgpm.data.model.AttendanceSummary
import com.example.studentappgpm.data.model.DashboardData
import com.example.studentappgpm.data.model.NoticeSummary
import com.example.studentappgpm.data.model.QuickAccessBadge
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.ScheduleItem
import com.example.studentappgpm.data.model.StudentHeaderInfo
import com.example.studentappgpm.data.model.SubjectAttendanceItem
import com.example.studentappgpm.data.repository.DashboardRepository
import kotlinx.coroutines.delay

/**
 * Mock implementation of DashboardRepository for the frontend-only development stage.
 *
 * Provides the exact mock data required by the UI reference and specifications:
 * - Hey, Student! greeting & motivational subtitle
 * - 4 schedule entries (Computer Networks, Operating System, Python Programming, Web Technology)
 * - 82% Overall Attendance
 * - Notice badge count 1
 * - Newly Uploaded Notice: "Exam Timetable Updated" (25 May 2025)
 * - 3 Subject Attendance items (88%, 75%, 90%)
 *
 * When real backend integration is implemented later, this class will be
 * substituted with an API-backed repository using Contract v3.0 endpoints.
 */
class MockDashboardRepository : DashboardRepository {

    override suspend fun getDashboardData(): ResourceResult<DashboardData> {
        // Simulate local fast fetch
        delay(150)

        val mockData = DashboardData(
            headerInfo = StudentHeaderInfo(
                greeting = "Hey, Student! 👋",
                subtitle = "Good morning! Keep going, you got this!",
                studentName = "Student",
                isOnline = true
            ),
            todaySchedule = listOf(
                ScheduleItem(
                    id = "sched_1",
                    time = "10:00 AM",
                    subjectName = "Computer\nNetworks",
                    location = "Lab A",
                    dotColorHex = 0xFF9333EA // Purple
                ),
                ScheduleItem(
                    id = "sched_2",
                    time = "12:00 PM",
                    subjectName = "Operating\nSystem",
                    location = "Room 201",
                    dotColorHex = 0xFF22C55E // Green
                ),
                ScheduleItem(
                    id = "sched_3",
                    time = "02:00 PM",
                    subjectName = "Python\nProgramming",
                    location = "Lab B",
                    dotColorHex = 0xFF3B82F6 // Blue
                ),
                ScheduleItem(
                    id = "sched_4",
                    time = "04:00 PM",
                    subjectName = "Web\nTechnology",
                    location = "Room 305",
                    dotColorHex = 0xFFF59E0B // Amber
                )
            ),
            overallAttendance = AttendanceSummary(
                percentage = 82,
                statusMessage = "You're doing great! 🎉"
            ),
            quickAccessBadge = QuickAccessBadge(
                noticesUnreadCount = 1
            ),
            latestNotice = NoticeSummary(
                id = "notice_latest_01",
                title = "Exam Timetable Updated",
                updatedDate = "Updated: 25 May 2025",
                isNew = true
            ),
            subjectAttendanceList = listOf(
                SubjectAttendanceItem(
                    subjectName = "Computer Networks",
                    percentage = 88,
                    progressColorHex = 0xFF10B981 // Emerald green
                ),
                SubjectAttendanceItem(
                    subjectName = "Operating System",
                    percentage = 75,
                    progressColorHex = 0xFF3B82F6 // Vibrant blue
                ),
                SubjectAttendanceItem(
                    subjectName = "Python Programming",
                    percentage = 90,
                    progressColorHex = 0xFF8B5CF6 // Royal purple
                )
            )
        )

        return ResourceResult.Success(mockData)
    }
}
