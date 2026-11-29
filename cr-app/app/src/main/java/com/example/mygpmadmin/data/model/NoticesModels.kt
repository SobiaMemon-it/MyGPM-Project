package com.example.mygpmadmin.data.model

/**
 * A notice is addressed to a year and a shift, never to a subject. `public.notices`
 * stores the target as `target_class_id` + `target_shift_id`, and the write policy
 * requires both, so the pickers cascade year -> shift and stop there.
 */
data class NoticeShiftTarget(
    val classId: String,
    val classLabel: String,
    val shiftId: String,
    val shiftLabel: String
)

data class NoticeYearGroup(
    val classId: String,
    val label: String,
    val shifts: List<NoticeShiftTarget>
)

/** Mirrors the `notices_priority_check` constraint. */
enum class NoticePriority(val databaseValue: String, val label: String) {
    NORMAL("normal", "Normal"),
    IMPORTANT("important", "Important"),
    URGENT("urgent", "Urgent")
}

/**
 * `public.notices.category` is free text with a not-blank check, so these are a
 * convenience set offered in the form rather than a database enum.
 */
enum class NoticeCategoryOption(val databaseValue: String, val label: String) {
    GENERAL("general", "General"),
    ACADEMIC("academic", "Academic"),
    EXAM("exam", "Exam"),
    EVENT("event", "Event"),
    PLACEMENT("placement", "Placement")
}

data class PostedNotice(
    /**
     * Null only for the optimistic card shown straight after posting, when the row has
     * been written but its id has not been read back. Never a placeholder value.
     */
    val id: String?,
    val title: String,
    val content: String,
    val category: String,
    val priority: NoticePriority,
    val driveUrl: String?,
    val yearLabel: String,
    val shiftLabel: String,
    val publishedAt: String
)

data class NoticeDraft(
    val title: String,
    val content: String,
    val category: NoticeCategoryOption,
    val priority: NoticePriority,
    val driveUrl: String?,
    val target: NoticeShiftTarget
)