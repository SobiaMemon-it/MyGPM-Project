package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.NoticeDraft
import com.example.mygpmadmin.data.model.NoticePriority
import com.example.mygpmadmin.data.model.NoticeShiftTarget
import com.example.mygpmadmin.data.model.NoticeYearGroup
import com.example.mygpmadmin.data.model.PostedNotice
import com.example.mygpmadmin.data.model.yearLabelFor
import com.example.mygpmadmin.data.remote.SupabaseProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Every column of `public.notices` is declared, including ones this feature does not
 * read, so a strict JSON configuration cannot reject the row.
 */
@Serializable
internal data class NoticeRow(
    val id: String,
    @SerialName("created_by") val createdBy: String,
    val title: String,
    val content: String,
    val category: String,
    val priority: String,
    @SerialName("target_class_id") val targetClassId: String? = null,
    @SerialName("target_shift_id") val targetShiftId: String? = null,
    @SerialName("target_department_id") val targetDepartmentId: String? = null,
    @SerialName("target_group_id") val targetGroupId: String? = null,
    @SerialName("target_semester") val targetSemester: Int? = null,
    @SerialName("drive_url") val driveUrl: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("archived_at") val archivedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
private data class NewNotice(
    val title: String,
    val content: String,
    val category: String,
    val priority: String,
    @SerialName("created_by") val createdBy: String,
    @SerialName("target_class_id") val targetClassId: String,
    @SerialName("target_shift_id") val targetShiftId: String,
    @SerialName("drive_url") val driveUrl: String? = null,
    @SerialName("published_at") val publishedAt: String
)

class SupabaseNoticesRepository(
    private val clientProvider: () -> SupabaseClient? = { SupabaseProvider.createClientOrNull() }
) : NoticesRepository {

    override suspend fun loadPublishTargets(): NoticesResult<List<NoticeYearGroup>> = guard {
        val response = client().postgrest.rpc(function = "get_my_staff_assignments")
            .decodeAs<ScopesResponse>()
        if (!response.success) {
            NoticesResult.Failure(response.message ?: "Could not load your classes.")
        } else {
            NoticesResult.Success(buildYearGroups(response.scopes))
        }
    }

    override suspend fun loadNotices(
        labels: NoticeScopeLabels
    ): NoticesResult<List<PostedNotice>> = guard {
        // Resolved up front: the filter needs a non-null value, and a signed-out staff
        // member should see an explanation rather than a type error.
        val authorId = currentUserId()
            ?: return@guard NoticesResult.Failure("Your session has expired. Please sign in again.")

        val rows = client().from("notices")
            .select {
                filter { eq("created_by", authorId) }
                order(column = "published_at", order = Order.DESCENDING)
                limit(MAX_NOTICES)
            }
            .decodeList<NoticeRow>()

        NoticesResult.Success(rows.map { it.toDomain(labels) })
    }

    override suspend fun publishNotice(draft: NoticeDraft): NoticesResult<PostedNotice> = guard {
        val authorId = currentUserId()
            ?: return@guard NoticesResult.Failure("Your session has expired. Please sign in again.")

        if (draft.driveUrl != null && !DriveLinks.isValid(draft.driveUrl)) {
            return@guard NoticesResult.Failure(
                "That does not look like a Google Drive link. Share the file as a Drive link."
            )
        }

        val writtenAt = publishedAt()
        val payload = NewNotice(
            title = draft.title.trim(),
            content = draft.content.trim(),
            category = draft.category.databaseValue,
            priority = draft.priority.databaseValue,
            createdBy = authorId,
            targetClassId = draft.target.classId,
            targetShiftId = draft.target.shiftId,
            driveUrl = draft.driveUrl?.let(DriveLinks::normalize),
            publishedAt = writtenAt
        )

        // Deliberately not `insert { select() }`. Asking PostgREST to return the inserted
        // row sends `Prefer: return=representation`, and on this table that is rejected
        // with 403 42501 "new row violates row-level security policy". The same insert
        // succeeds with no Prefer header or with return=minimal, so the write is
        // permitted and only the representation path is not. Reading the row back with a
        // narrow, indexed filter is one cheap request and yields the real id.
        client().from("notices").insert(payload)

        val labels = mapOf(
            (draft.target.classId to draft.target.shiftId) to
                (draft.target.classLabel to draft.target.shiftLabel)
        )

        val inserted = runCatching {
            client().from("notices").select {
                // published_at is written by this call to a full-precision timestamp, so
                // together with the author it identifies exactly the row just created.
                filter {
                    eq("created_by", authorId)
                    eq("published_at", writtenAt)
                }
                limit(1)
            }.decodeSingle<NoticeRow>()
        }.getOrNull()

        if (inserted != null) {
            NoticesResult.Success(inserted.toDomain(labels))
        } else {
            // The notice is written, so this must not be reported as a failure or the
            // staff member would post it again. It is shown without an id rather than
            // with an invented one, and the next list refresh replaces it.
            NoticesResult.Success(
                PostedNotice(
                    id = null,
                    title = draft.title.trim(),
                    content = draft.content.trim(),
                    category = draft.category.databaseValue,
                    priority = draft.priority,
                    driveUrl = payload.driveUrl,
                    yearLabel = draft.target.classLabel,
                    shiftLabel = draft.target.shiftLabel,
                    publishedAt = writtenAt
                )
            )
        }
    }

    // -----------------------------------------------------------------------

    /**
     * Notices are addressed to a year and shift only, so the flat scope list collapses
     * one level less than it does for notes. Duplicate (class, shift) pairs, which occur
     * when a staff member holds several subject assignments in the same shift, collapse
     * to a single picker entry.
     */
    private fun buildYearGroups(scopes: List<ScopeEntity>): List<NoticeYearGroup> =
        scopes.map { scope ->
            NoticeShiftTarget(
                classId = scope.classId,
                classLabel = yearLabelFor(scope.semester, scope.className),
                shiftId = scope.shiftId,
                shiftLabel = scope.shiftName
            )
        }
            .distinctBy { it.classId to it.shiftId }
            .groupBy { it.classId }
            .map { (classId, targets) ->
                NoticeYearGroup(
                    classId = classId,
                    label = targets.first().classLabel,
                    shifts = targets.map { it.copy(classLabel = targets.first().classLabel) }
                        .sortedBy { it.shiftLabel }
                )
            }
            .sortedBy { it.label }

    private fun NoticeRow.toDomain(labels: NoticeScopeLabels): PostedNotice {
        val scopeLabels = labels[targetClassId to targetShiftId]
        return PostedNotice(
            id = id,
            title = title,
            content = content,
            category = category,
            priority = NoticePriority.entries.firstOrNull { it.databaseValue == priority }
                ?: NoticePriority.NORMAL,
            driveUrl = driveUrl,
            yearLabel = scopeLabels?.first.orEmpty(),
            shiftLabel = scopeLabels?.second.orEmpty(),
            publishedAt = publishedAt.orEmpty()
        )
    }

    private suspend fun currentUserId(): String? =
        client().auth.currentSessionOrNull()?.user?.id

    /**
     * Row level security is evaluated against the signed-in staff member, so a real
     * session must exist before any query. This screen is reachable while the nav graph
     * composes, which can be before sign-in, so wait for the session to become
     * authenticated rather than merely for the SDK to stop initialising: the
     * intermediate NotAuthenticated state would otherwise be reported as a failure.
     */
    private suspend fun awaitSession() {
        withTimeoutOrNull(SESSION_WAIT_MS) {
            client().auth.sessionStatus.first { it is SessionStatus.Authenticated }
        }
    }

    private fun publishedAt(): String = java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC)
        .format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    private fun client(): SupabaseClient =
        clientProvider() ?: error("Supabase client is not configured.")

    private suspend fun <T> guard(block: suspend () -> NoticesResult<T>): NoticesResult<T> =
        try {
            awaitSession()
            block()
        } catch (throwable: Throwable) {
            NoticesResult.Failure(throwable.toUserMessage())
        }

    private fun Throwable.toUserMessage(): String {
        val detail = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }
        return when {
            detail.contains("42501", ignoreCase = true) ||
                detail.contains("violates row-level security", ignoreCase = true) ||
                detail.contains("permission denied", ignoreCase = true) ->
                "Sign in again to load your notices."
            detail.contains("Unable to resolve host", ignoreCase = true) ||
                detail.contains("Failed to connect", ignoreCase = true) ||
                detail.contains("Connection refused", ignoreCase = true) ||
                detail.contains("timeout", ignoreCase = true) ->
                "Cannot reach the server. Check your connection and try again."
            else -> "Something went wrong. Please try again."
        }
    }

    private companion object {
        const val MAX_NOTICES = 100L
        const val SESSION_WAIT_MS = 10_000L
    }
}