package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.Note
import com.example.mygpmadmin.data.model.NoteDraft
import com.example.mygpmadmin.data.model.NoteTarget
import com.example.mygpmadmin.data.model.NoteYearOption

/** Outcome of a notes call. Unlike attendance there are no server error codes to branch on. */
sealed interface NotesResult<out T> {
    data class Success<T>(val value: T) : NotesResult<T>
    data class Failure(val message: String) : NotesResult<Nothing>
}

/** Maps a `subject_offerings.id` to the labels shown on a note card. */
typealias OfferingLabels = Map<String, NoteTarget>

interface NotesRepository {
    /**
     * Year/shift/subject pickers, restricted to what this staff member may publish to.
     */
    suspend fun loadPublishTargets(): NotesResult<List<NoteYearOption>>

    /**
     * Notes visible to this staff member. Row level security already restricts the
     * result to their academic scopes, so no ownership filter is sent.
     *
     * [labels] resolves offering ids to readable year/shift/subject text. Rows whose
     * offering is missing from the map still render, with a degraded subtitle.
     */
    suspend fun loadNotes(labels: OfferingLabels = emptyMap()): NotesResult<List<Note>>

    /** Publishes a Drive-linked note. The document bytes are never uploaded. */
    suspend fun publishNote(draft: NoteDraft): NotesResult<Note>
}

object NotesRepositoryFactory {
    fun create(): NotesRepository = SupabaseNotesRepository()
}

/**
 * Mirrors the `is_valid_google_drive_viewer_url` SQL function so an unusable link is
 * rejected before a round trip. The database check constraint remains authoritative.
 */
object DriveLinks {
    private val pattern = Regex("^https://(drive\\.google\\.com|docs\\.google\\.com)/")

    fun isValid(url: String): Boolean = pattern.containsMatchIn(url.trim())

    fun normalize(url: String): String = url.trim()
}