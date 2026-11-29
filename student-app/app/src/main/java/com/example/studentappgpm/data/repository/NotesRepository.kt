package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.NotesData
import com.example.studentappgpm.data.model.NoteResource
import com.example.studentappgpm.data.model.ResourceResult

/**
 * Repository interface for Notes / Resources screen data.
 *
 * Implemented by [SupabaseNotesRepository], which reads `public.resources`. Row level
 * security scopes rows to the student's own subjects, and a local mirror is served
 * first so repeat visits cost no queries.
 */
interface NotesRepository {
    /** Fetch aggregated notes data (summary, resources, subjects). */
    suspend fun getNotesData(): ResourceResult<NotesData>

    /** Fetch resources filtered by a specific subject ID. */
    suspend fun getResourcesBySubject(subjectId: String): ResourceResult<List<NoteResource>>

    /** Search/filter resources by query string (title, subject, file type). */
    suspend fun searchResources(query: String): ResourceResult<List<NoteResource>>
}
