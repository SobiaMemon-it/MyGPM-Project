package com.example.studentappgpm.data.mock

import com.example.studentappgpm.data.model.NoticeCategory
import com.example.studentappgpm.data.model.NoticeIconType
import com.example.studentappgpm.data.model.NoticeItem
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.NoticesRepository
import kotlinx.coroutines.delay

/**
 * Mock implementation of NoticesRepository for frontend development.
 * Aligned with Government Polytechnic Mumbai and IT Department announcements.
 */
class MockNoticesRepository : NoticesRepository {

    // ── Temporary Mock Notices Data ──────────────────────────────────────

    private val mockFeaturedNotice = NoticeItem(
        id = "notice_feat_001",
        title = "MSBTE Winter Examination Form Submission & Hall Ticket Notice",
        category = NoticeCategory.IMPORTANT,
        date = "24 Sep 2026",
        time = "11:30 AM",
        uploadedAt = 1790200000000L,
        iconType = NoticeIconType.CALENDAR,
        isImportant = true,
        isFeatured = true,
        description = "All students of Semester 5 (Information Technology) are hereby informed that the examination enrollment portal for MSBTE Winter Examinations is open. Please verify course registration codes and confirm submission at the department office before the deadline.",
        department = "Examination Section • GPM",
        attachmentName = "MSBTE_Winter_Exam_Enrollment_Guidelines.pdf",
        attachmentSize = "1.8 MB"
    )

    private val mockListNotices = listOf(
        NoticeItem(
            id = "notice_001",
            title = "STQA & MAD Microproject Synopsis Submission Deadline",
            category = NoticeCategory.IMPORTANT,
            date = "23 Sep 2026",
            time = "02:15 PM",
            uploadedAt = 1790100000000L,
            iconType = NoticeIconType.DOCUMENT_PENCIL,
            isImportant = true,
            isFeatured = false,
            description = "Third Year (Semester 5) students must submit their Microproject synopsis and group allocation details for Software Testing & QA (STQA) and Mobile Application Development (MAD) to the respective subject teachers by 30th September 2026.",
            department = "Department of Information Technology",
            attachmentName = "Microproject_Guidelines_Semester5.pdf",
            attachmentSize = "890 KB"
        ),
        NoticeItem(
            id = "notice_002",
            title = "Annual Technical Symposium 'TECH-SPARK 2026' Registrations Open",
            category = NoticeCategory.ALL,
            date = "22 Sep 2026",
            time = "11:00 AM",
            uploadedAt = 1790000000000L,
            iconType = NoticeIconType.MEGAPHONE,
            isImportant = false,
            isFeatured = false,
            description = "Registrations are now live for the Institute-level Technical Symposium TECH-SPARK 2026. Events include Code Relay, Web Hackathon, IoT Showcase, and Tech Paper Presentation with cash prizes up to ₹50,000.",
            department = "ISTE Students Chapter & Student Council",
            attachmentName = "TechSpark2026_Brochure_Rules.pdf",
            attachmentSize = "3.2 MB"
        ),
        NoticeItem(
            id = "notice_003",
            title = "Second Shift Practical Schedule for CET Lab & Room 210",
            category = NoticeCategory.EXAM,
            date = "21 Sep 2026",
            time = "04:30 PM",
            uploadedAt = 1789900000000L,
            iconType = NoticeIconType.DOCUMENT_LINES,
            isImportant = false,
            isFeatured = false,
            description = "Students of Second Shift TY-IF are notified that MAD and STQA lab sessions will strictly commence at the allotted schedule in CET Lab and Room 210. 100% lab attendance is mandatory for internal assessment.",
            department = "Department of Information Technology",
            attachmentName = null,
            attachmentSize = null
        ),
        NoticeItem(
            id = "notice_004",
            title = "MahaDBT Post-Matric Scholarship Renewal Application Alert",
            category = NoticeCategory.IMPORTANT,
            date = "19 Sep 2026",
            time = "01:00 PM",
            uploadedAt = 1789800000000L,
            iconType = NoticeIconType.DOCUMENT_EXCLAMATION,
            isImportant = true,
            isFeatured = false,
            description = "Eligible students applying for MahaDBT Government of Maharashtra Post-Matric Scholarships must upload their updated caste validity, income certificate, and previous marksheets for verification at the Student Section counter.",
            department = "Scholarship & Student Section",
            attachmentName = "MahaDBT_Document_Checklist.pdf",
            attachmentSize = "650 KB"
        ),
        NoticeItem(
            id = "notice_005",
            title = "Industry Expert Guest Lecture on Cloud Infrastructure & DevOps",
            category = NoticeCategory.ALL,
            date = "16 Sep 2026",
            time = "10:30 AM",
            uploadedAt = 1789700000000L,
            iconType = NoticeIconType.MEGAPHONE,
            isImportant = false,
            isFeatured = false,
            description = "An interactive session on 'Enterprise Cloud Architecture & DevOps CI/CD' by AWS Solutions Architect is scheduled on Saturday, 27th September in Main Auditorium.",
            department = "Training & Placement Cell",
            attachmentName = "Guest_Lecture_Schedule.pdf",
            attachmentSize = "1.1 MB"
        )
    )

    private val allNotices = listOf(mockFeaturedNotice) + mockListNotices

    override suspend fun getNotices(): ResourceResult<List<NoticeItem>> {
        delay(250)
        return ResourceResult.Success(allNotices)
    }

    override suspend fun getImportantNotice(): ResourceResult<NoticeItem?> {
        delay(100)
        return ResourceResult.Success(mockFeaturedNotice)
    }

    override suspend fun searchNotices(query: String, category: NoticeCategory?): ResourceResult<List<NoticeItem>> {
        delay(150)
        var filtered = allNotices
        if (category != null && category != NoticeCategory.ALL) {
            filtered = filtered.filter { it.category == category }
        }
        if (query.isNotBlank()) {
            filtered = filtered.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true) ||
                it.department.contains(query, ignoreCase = true)
            }
        }
        return ResourceResult.Success(filtered)
    }

    override suspend fun getNoticeById(id: String): ResourceResult<NoticeItem?> {
        delay(100)
        return ResourceResult.Success(allNotices.find { it.id == id })
    }
}
