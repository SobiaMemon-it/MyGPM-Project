package com.example.studentappgpm.data.repository

import com.example.studentapp2.data.remote.SupabaseProvider
import com.example.studentappgpm.data.model.NoticeCategory
import com.example.studentappgpm.data.model.NoticeItem
import com.example.studentappgpm.data.model.ResourceResult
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Every column of `public.notices`, so a strict JSON configuration cannot reject a row.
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
private data class NoticeStatusRow(
    @SerialName("notice_id") val noticeId: String,
    @SerialName("read_at") val readAt: String? = null
)

/**
 * Reads notices for the signed-in student.
 *
 * Row level security scopes the result to the student's own year and shift, so no class
 * or shift filter is sent: `can_read_notice_v2` compares the notice target against the
 * caller's `students` row. A single query covers the list, and read state is fetched
 * alongside it so the unread badge is real rather than a hardcoded 1.
 */
class SupabaseNoticesRepository(
    private val clientProvider: () -> SupabaseClient? = { SupabaseProvider.createClientOrNull() }
) : NoticesRepository {

    override suspend fun getNotices(): ResourceResult<List<NoticeItem>> = load()

    override suspend fun getImportantNotice(): ResourceResult<NoticeItem?> =
        when (val all = load()) {
            is ResourceResult.Success -> ResourceResult.Success(
                all.data.filter { it.isImportant }.maxByOrNull { it.uploadedAt }
            )
            is ResourceResult.Error -> all
            ResourceResult.Loading -> ResourceResult.Error("Notices are still loading.")
        }

    /** Filters the already-fetched list, so a keystroke never triggers a query. */
    override suspend fun searchNotices(
        query: String,
        category: NoticeCategory?
    ): ResourceResult<List<NoticeItem>> = when (val all = load()) {
        is ResourceResult.Success -> ResourceResult.Success(
            all.data.filter { notice ->
                val matchesCategory = category == null ||
                    category == NoticeCategory.ALL ||
                    notice.category == category
                val matchesQuery = query.isBlank() ||
                    notice.title.contains(query, ignoreCase = true) ||
                    notice.description.contains(query, ignoreCase = true) ||
                    notice.category.label.contains(query, ignoreCase = true)
                matchesCategory && matchesQuery
            }
        )
        is ResourceResult.Error -> all
        ResourceResult.Loading -> ResourceResult.Error("Notices are still loading.")
    }

    override suspend fun getNoticeById(id: String): ResourceResult<NoticeItem?> =
        when (val all = load()) {
            is ResourceResult.Success -> ResourceResult.Success(all.data.firstOrNull { it.id == id })
            is ResourceResult.Error -> all
            ResourceResult.Loading -> ResourceResult.Error("Notices are still loading.")
        }

    /** Number of notices the student has not opened yet. */
    suspend fun unreadCount(): ResourceResult<Int> = when (val all = load()) {
        is ResourceResult.Success -> ResourceResult.Success(all.data.count { !it.isRead })
        is ResourceResult.Error -> all
        ResourceResult.Loading -> ResourceResult.Error("Notices are still loading.")
    }

    /** Records that the student opened a notice. Best effort; failure is not surfaced. */
    suspend fun markRead(noticeId: String) {
        runCatching {
            val client = clientProvider() ?: return
            client.auth.sessionStatus.first { it !is SessionStatus.Initializing }
            val userId = client.auth.currentSessionOrNull()?.user?.id ?: return
            val studentId = client.from("students").select {
                filter { eq("profile_id", userId) }
            }.decodeSingleOrNull<StudentIdRow>()?.id ?: return

            client.from("student_notice_status").upsert(
                NoticeStatusWrite(noticeId = noticeId, studentId = studentId, readAt = nowIso())
            )
        }
    }

    // -----------------------------------------------------------------------

    private suspend fun load(): ResourceResult<List<NoticeItem>> {
        val client = clientProvider()
            ?: return ResourceResult.Error("Notices are unavailable right now.")

        // Row level security is evaluated against the signed-in student, so the session
        // must exist before the read. This ViewModel is constructed eagerly while the
        // nav graph composes, which can be before sign-in, so wait for a real session
        // rather than merely for the SDK to stop initialising: the intermediate
        // NotAuthenticated state would otherwise be read as a signed-out user.
        val authenticated = withTimeoutOrNull(SESSION_WAIT_MS) {
            client.auth.sessionStatus.first { it is SessionStatus.Authenticated }
        }
        if (authenticated !is SessionStatus.Authenticated) {
            return ResourceResult.Error("Please sign in to view notices.")
        }

        val rows = runCatching {
            client.from("notices")
                .select {
                    order(column = "published_at", order = Order.DESCENDING)
                    limit(MAX_NOTICES)
                }
                .decodeList<NoticeRow>()
        }.getOrElse { return ResourceResult.Error(it.toUserMessage()) }

        val readIds = runCatching {
            client.from("student_notice_status").select().decodeList<NoticeStatusRow>()
                .mapNotNull { it.noticeId.takeIf { _ -> it.readAt != null } }
                .toSet()
        }.getOrDefault(emptySet())

        return ResourceResult.Success(
            rows.map { it.toItem(readIds.contains(it.id)) }
        )
    }

    private fun NoticeRow.toItem(isRead: Boolean): NoticeItem {
        val category = NoticeCategory.fromDatabaseValue(category)
        val important = NoticeItem.isImportantPriority(priority)
        val published = publishedAt ?: createdAt
        return NoticeItem(
            id = id,
            title = title,
            category = category,
            date = formatDate(published),
            time = formatTime(published),
            uploadedAt = parseIsoMillis(published) ?: 0L,
            iconType = NoticeItem.iconFor(category, important),
            isImportant = important,
            isRead = isRead,
            description = content,
            // Notices are addressed by year and shift, not department, so nothing is
            // invented here; the screen omits the line when this is blank.
            department = "",
            attachmentName = null,
            attachmentSize = null,
            driveUrl = driveUrl
        )
    }

    private fun formatDate(iso: String?): String =
        if (iso.isNullOrBlank()) "" else iso.substringBefore('T').ifBlank { "" }

    private fun formatTime(iso: String?): String = iso?.substringAfter('T', "")
        ?.take(5)
        ?.takeIf { it.isNotBlank() }
        ?: ""

    private fun nowIso(): String = java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC)
        .format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    private fun parseIsoMillis(iso: String?): Long? {
        val raw = iso?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val withoutZone = raw.substringBefore('+').trim()
        val match = Regex("""^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}:\d{2})(?:\.(\d+))?$""")
            .matchEntire(withoutZone) ?: return null
        val (date, time, fraction) = match.destructured
        val normalised = if (fraction.isEmpty()) "$date $time" else "$date $time.${fraction.take(3).padEnd(3, '0')}"
        for (pattern in listOf("yyyy-MM-dd HH:mm:ss.SSS", "yyyy-MM-dd HH:mm:ss")) {
            runCatching {
                SimpleDateFormat(pattern, Locale.US)
                    .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                    .parse(normalised)
            }.getOrNull()?.let { return it.time }
        }
        return null
    }

    private fun Throwable.toUserMessage(): String {
        val detail = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }
        return when {
            detail.contains("42501", ignoreCase = true) ||
                detail.contains("permission denied for table", ignoreCase = true) ->
                "Please sign in again to view notices."
            detail.contains("Unable to resolve host", ignoreCase = true) ||
                detail.contains("Failed to connect", ignoreCase = true) ->
                "Cannot reach the server. Please try again."
            else -> "Something went wrong. Please try again."
        }
    }

    @Serializable
    private data class StudentIdRow(val id: String)

    @Serializable
    private data class NoticeStatusWrite(
        @SerialName("notice_id") val noticeId: String,
        @SerialName("student_id") val studentId: String,
        @SerialName("read_at") val readAt: String
    )

    private companion object {
        const val MAX_NOTICES = 100L
        const val SESSION_WAIT_MS = 10_000L
    }
}
