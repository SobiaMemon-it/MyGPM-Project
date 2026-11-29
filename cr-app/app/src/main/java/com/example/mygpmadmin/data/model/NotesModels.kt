package com.example.mygpmadmin.data.model

/**
 * One publishable (year, shift, subject) combination, derived from the signed-in
 * staff member's own `staff_assignments` rows.
 *
 * Targets are never fetched from a global catalogue: the backend only accepts a
 * `subject_offering_id` the publisher is assigned to, so building the pickers from
 * the same source means the UI cannot offer a choice the write would be rejected for.
 */
data class NoteTarget(
    val offeringId: String,
    val classId: String,
    val classLabel: String,
    val shiftId: String,
    val shiftLabel: String,
    val subjectId: String,
    val subjectCode: String,
    val subjectLabel: String
)

data class NoteShiftOption(
    val shiftId: String,
    val label: String,
    val targets: List<NoteTarget>
)

data class NoteYearOption(
    val classId: String,
    val label: String,
    val shifts: List<NoteShiftOption>
)

/** A posted note. The document itself lives on Google Drive, never in the database. */
data class Note(
    val id: String,
    val title: String,
    val description: String?,
    val driveUrl: String,
    val yearLabel: String,
    val shiftLabel: String,
    val subjectLabel: String,
    val isPinned: Boolean,
    val createdAt: String
)

data class NoteDraft(
    val title: String,
    val description: String?,
    val driveUrl: String,
    val target: NoteTarget
)

/**
 * Academic years are stored as semester numbers, so odd semesters are used:
 * 1 -> first year, 3 -> second year, 5 -> third year.
 */
fun yearLabelFor(semester: Int?, className: String?): String {
    if (semester == null || semester <= 0) {
        return className?.takeIf { it.isNotBlank() } ?: "Unassigned year"
    }
    val year = (semester + 1) / 2
    val suffix = when (year) {
        1 -> "First Year"
        2 -> "Second Year"
        3 -> "Third Year"
        else -> "Year $year"
    }
    return className?.takeIf { it.isNotBlank() }?.let { "$suffix · $it" } ?: suffix
}