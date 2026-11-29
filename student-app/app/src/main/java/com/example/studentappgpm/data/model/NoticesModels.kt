package com.example.studentappgpm.data.model

/**
 * Domain & UI models for the MyGPM Notices screen.
 *
 * Structured for easy future mapping to MyGPM API Contract v3.0:
 * - GET /notices → NoticeItem
 *
 * Current implementation uses mock data only.
 */

/**
 * Category types for notices.
 *
 * The values mirror the category strings the staff app offers. [ALL] is a filter
 * sentinel rather than a stored value, and [IMPORTANT] is retained because importance is
 * carried by `priority` in the database, not by `category`.
 */
enum class NoticeCategory(val label: String) {
    ALL("All"),
    IMPORTANT("IMPORTANT"),
    GENERAL("General"),
    ACADEMIC("Academic"),
    EXAM("EXAM"),
    EVENT("Event"),
    PLACEMENT("Placement");

    companion object {
        fun fromDatabaseValue(value: String?): NoticeCategory = when (value?.lowercase()) {
            "exam" -> EXAM
            "academic" -> ACADEMIC
            "event" -> EVENT
            "placement" -> PLACEMENT
            else -> GENERAL
        }
    }
}

/**
 * Icon visual types representing different notice subjects / categories.
 */
enum class NoticeIconType {
    DOCUMENT_PENCIL,      // Document with pencil (DBMS Practical Exam)
    DOCUMENT_EXCLAMATION, // Document with alert/exclamation (Grading Policy)
    DOCUMENT_LINES,       // Document with text lines (Exam Guidelines / Syllabus)
    MEGAPHONE,            // Loudspeaker / Announcement (Library Timings)
    CALENDAR              // Calendar notice
}

/**
 * Filter tab options shown at the top of the Notices screen.
 */
enum class NoticeFilterTab(val label: String) {
    ALL("All"),
    IMPORTANT("Important"),
    EXAMS("Exams")
}

/**
 * Model representing an individual notice item.
 * Maps conceptually to future GET /notices contract fields.
 */
data class NoticeItem(
    val id: String,
    val title: String,
    val category: NoticeCategory,
    val date: String,
    val time: String,
    val uploadedAt: Long,
    val iconType: NoticeIconType = NoticeIconType.DOCUMENT_LINES,
    val isImportant: Boolean = false,
    val isFeatured: Boolean = false,
    /** True once the student has opened it, tracked in `student_notice_status`. */
    val isRead: Boolean = false,
    val description: String = "",
    /** Empty when the notice is not attributed to a department. */
    val department: String = "",
    /** No filename is stored; the Drive link carries the document. */
    val attachmentName: String? = null,
    /** No size is stored, and none is invented. */
    val attachmentSize: String? = null,
    val driveUrl: String? = null
) {
    companion object {
        /**
         * Derives the icon from what the row actually says, rather than from mock data.
         */
        fun iconFor(category: NoticeCategory, isImportant: Boolean): NoticeIconType = when {
            isImportant -> NoticeIconType.DOCUMENT_EXCLAMATION
            category == NoticeCategory.EVENT -> NoticeIconType.MEGAPHONE
            category == NoticeCategory.EXAM -> NoticeIconType.DOCUMENT_PENCIL
            else -> NoticeIconType.DOCUMENT_LINES
        }

        /**
         * Importance is carried by `priority`, not by `category`. The constraint
         * `notices_priority_check` allows exactly normal, important and urgent.
         */
        fun isImportantPriority(priority: String?): Boolean =
            priority != null && (priority.equals("important", ignoreCase = true) ||
                priority.equals("urgent", ignoreCase = true))
    }
}
