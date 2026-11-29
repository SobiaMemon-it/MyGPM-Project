package com.example.studentappgpm.data.model

import kotlinx.serialization.Serializable

/**
 * Domain & UI models for the MyGPM Notes / Resources screen.
 *
 * Notes are Google Drive links. The database stores a heading, a target scope and a
 * URL; it never holds the document, so file size and file type are genuinely unknown
 * and are modelled as optional rather than filled with a plausible placeholder.
 */

@Serializable
enum class NoteFileType(val label: String) {
    PDF("PDF"),
    PPT("PPT"),
    IMAGE("Image"),
    DOC("DOC"),

    /** Shown when the document lives on Google Drive and its type is unknown. */
    DRIVE("Drive")
}

/**
 * An individual note item, backed by a row in `public.resources`.
 */
@Serializable
data class NoteResource(
    val id: String,
    val title: String,
    val subjectId: String,
    val subjectName: String,
    val fileType: NoteFileType = NoteFileType.DRIVE,
    /** Null when unknown. A Drive link carries no size, and inventing one would lie. */
    val fileSize: String? = null,
    val timeAgo: String,
    val isPinned: Boolean = false,
    val driveUrl: String,
    val description: String? = null
)

/**
 * A subject category containing note resources.
 */
@Serializable
data class NoteSubject(
    val id: String,
    val name: String,
    val resourceCount: Int,
    /** Icon identifier for subject-specific icon tinting in UI */
    val iconType: String = "default"
)

/**
 * Summary statistics for the Notes dashboard.
 */
@Serializable
data class NotesSummary(
    val totalResources: Int,
    val recentlyAdded: Int
)

/**
 * Aggregated notes data container supplied by NotesRepository.
 */
@Serializable
data class NotesData(
    val summary: NotesSummary,
    val recentResources: List<NoteResource>,
    val allResources: List<NoteResource>,
    val subjects: List<NoteSubject>
)