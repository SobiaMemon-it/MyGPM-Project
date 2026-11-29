package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.Note
import com.example.mygpmadmin.data.model.NoteDraft
import com.example.mygpmadmin.data.model.NoteShiftOption
import com.example.mygpmadmin.data.model.NoteTarget
import com.example.mygpmadmin.data.model.NoteYearOption
import com.example.mygpmadmin.data.model.yearLabelFor
import com.example.mygpmadmin.data.remote.SupabaseProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// `ScopeEntity` / `ScopesResponse` are reused from the attendance repository: both
// features read the same `get_my_staff_assignments` payload and must stay in sync with it.

/**
 * Every column of `public.resources` is declared, including the ones this feature does
 * not read. `insert { select() }` returns the whole row, and a DTO that omits any of
 * these fails to decode if the client is configured with strict JSON.
 */
@Serializable
internal data class ResourceRow(
    val id: String,
    @SerialName("subject_id") val subjectId: String,
    @SerialName("uploaded_by") val uploadedBy: String? = null,
    @SerialName("subject_offering_id") val subjectOfferingId: String? = null,
    val title: String,
    @SerialName("storage_path") val storagePath: String? = null,
    @SerialName("resource_type") val resourceType: String? = null,
    val description: String? = null,
    @SerialName("drive_url") val driveUrl: String? = null,
    @SerialName("is_pinned") val isPinned: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("archived_at") val archivedAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
private data class NewResource(
    @SerialName("subject_id") val subjectId: String,
    @SerialName("uploaded_by") val uploadedBy: String,
    val title: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("resource_type") val resourceType: String,
    @SerialName("subject_offering_id") val subjectOfferingId: String,
    @SerialName("drive_url") val driveUrl: String,
    val description: String? = null
)

class SupabaseNotesRepository(
    private val clientProvider: () -> SupabaseClient? = { SupabaseProvider.createClientOrNull() }
) : NotesRepository {

    override suspend fun loadPublishTargets(): NotesResult<List<NoteYearOption>> = guard {
        val response = client().postgrest.rpc(function = "get_my_staff_assignments")
            .decodeAs<ScopesResponse>()
        if (!response.success) {
            NotesResult.Failure(response.message ?: "Could not load your subjects.")
        } else {
            NotesResult.Success(buildYearOptions(response.scopes))
        }
    }

    override suspend fun loadNotes(labels: OfferingLabels): NotesResult<List<Note>> = guard {
        val rows = client().from("resources")
            .select {
                filter { eq("resource_type", RESOURCE_TYPE_NOTE) }
                order(column = "created_at", order = Order.DESCENDING)
                limit(MAX_NOTES)
            }
            .decodeList<ResourceRow>()

        NotesResult.Success(
            rows.mapNotNull { row ->
                val driveUrl = row.driveUrl ?: return@mapNotNull null
                val target = row.subjectOfferingId?.let { labels[it] }
                Note(
                    id = row.id,
                    title = row.title,
                    description = row.description,
                    driveUrl = driveUrl,
                    yearLabel = target?.classLabel.orEmpty(),
                    shiftLabel = target?.shiftLabel.orEmpty(),
                    subjectLabel = target?.subjectLabel ?: row.subjectId,
                    isPinned = row.isPinned,
                    createdAt = row.createdAt.orEmpty()
                )
            }
        )
    }

    override suspend fun publishNote(draft: NoteDraft): NotesResult<Note> = guard {
        val uploaderId = client().auth.currentSessionOrNull()?.user?.id
            ?: return@guard NotesResult.Failure("Your session has expired. Please sign in again.")

        if (!DriveLinks.isValid(draft.driveUrl)) {
            return@guard NotesResult.Failure(
                "That does not look like a Google Drive link. Share the file as a Drive link."
            )
        }

        val payload = NewResource(
            subjectId = draft.target.subjectId,
            uploadedBy = uploaderId,
            title = draft.title.trim(),
            // Required by the schema even though no blob is stored; keeps the row honest
            // that the document lives outside the database.
            storagePath = EXTERNAL_STORAGE_PATH,
            resourceType = RESOURCE_TYPE_NOTE,
            subjectOfferingId = draft.target.offeringId,
            driveUrl = DriveLinks.normalize(draft.driveUrl),
            description = draft.description?.trim()?.takeIf { it.isNotEmpty() }
        )

        val inserted = client().from("resources").insert(payload) { select() }
            .decodeSingle<ResourceRow>()

        NotesResult.Success(
            Note(
                id = inserted.id,
                title = inserted.title,
                description = inserted.description,
                driveUrl = inserted.driveUrl ?: DriveLinks.normalize(draft.driveUrl),
                yearLabel = draft.target.classLabel,
                shiftLabel = draft.target.shiftLabel,
                subjectLabel = draft.target.subjectLabel,
                isPinned = inserted.isPinned,
                createdAt = inserted.createdAt.orEmpty()
            )
        )
    }

    // -----------------------------------------------------------------------

    /**
     * Collapses the flat scope list into the cascading pickers the UI renders.
     * A subject offered under several practical groups yields one entry, preferring
     * the whole-class offering.
     */
    private fun buildYearOptions(scopes: List<ScopeEntity>): List<NoteYearOption> =
        scopes.mapNotNull { scope ->
            val offeringId = scope.offeringId ?: return@mapNotNull null
            NoteTarget(
                offeringId = offeringId,
                classId = scope.classId,
                classLabel = yearLabelFor(scope.semester, scope.className),
                shiftId = scope.shiftId,
                shiftLabel = scope.shiftName,
                subjectId = scope.subjectId,
                subjectCode = scope.subjectCode,
                subjectLabel = "${scope.subjectCode} · ${scope.subjectName}"
            )
        }
            .distinctBy { it.offeringId }
            .groupBy { it.classId }
            .map { (classId, targets) ->
                NoteYearOption(
                    classId = classId,
                    label = targets.first().classLabel,
                    shifts = targets
                        .groupBy { it.shiftId }
                        .map { (shiftId, shiftTargets) ->
                            NoteShiftOption(
                                shiftId = shiftId,
                                label = shiftTargets.first().shiftLabel,
                                targets = dedupeSubjects(shiftTargets)
                            )
                        }
                        .sortedBy { it.label }
                )
            }
            .sortedBy { it.label }

    private fun dedupeSubjects(targets: List<NoteTarget>): List<NoteTarget> =
        targets.groupBy { it.subjectId }
            .map { (_, sameSubject) ->
                sameSubject.firstOrNull { target -> target.offeringId.isNotBlank() }
                    ?: sameSubject.first()
            }
            .sortedBy { it.subjectCode }

    private fun client(): SupabaseClient =
        clientProvider() ?: error("Supabase client is not configured.")

    private suspend fun <T> guard(block: suspend () -> NotesResult<T>): NotesResult<T> =
        try {
            block()
        } catch (throwable: Throwable) {
            NotesResult.Failure(throwable.toUserMessage())
        }

    private fun Throwable.toUserMessage(): String {
        val detail = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }
        return when {
            detail.contains("violates row-level security", ignoreCase = true) ->
                "You are not assigned to that class and shift."
            detail.contains("Unable to resolve host", ignoreCase = true) ||
                detail.contains("Failed to connect", ignoreCase = true) ||
                detail.contains("Connection refused", ignoreCase = true) ||
                detail.contains("timeout", ignoreCase = true) ->
                "Cannot reach the server. Check your connection and try again."
            else -> "Something went wrong. Please try again."
        }
    }

    private companion object {
        const val RESOURCE_TYPE_NOTE = "note"
        const val EXTERNAL_STORAGE_PATH = "external_drive"
        const val MAX_NOTES = 100L
    }
}