package com.example.studentappgpm.data.repository

import android.util.Log
import com.example.studentapp2.data.cache.NotesCache
import com.example.studentapp2.data.remote.SupabaseProvider
import com.example.studentappgpm.data.model.NoteFileType
import com.example.studentappgpm.data.model.NoteResource
import com.example.studentappgpm.data.model.NoteSubject
import com.example.studentappgpm.data.model.NotesData
import com.example.studentappgpm.data.model.NotesSummary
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
import java.util.TimeZone
import kotlin.math.abs

/**
 * Every column of `public.resources` is declared, including ones this feature does not
 * read. A DTO that omits any of these fails to decode when the client is configured with
 * strict JSON, so the full shape is pinned here deliberately.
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
internal data class SubjectRow(val id: String, val name: String)

/**
 * Reads notes from `public.resources`.
 *
 * Deliberately cheap on a free-tier project:
 *  * row level security already scopes rows to the student's own subjects, so no
 *    ownership or class filter is sent;
 *  * two small queries in total (notes, then the six-row `subjects` lookup), no joins;
 *  * a local mirror is served first, so reopening the screen normally costs zero queries.
 */
class SupabaseNotesRepository(
    private val clientProvider: () -> SupabaseClient? = { SupabaseProvider.createClientOrNull() },
    private val notesCache: NotesCache? = null,
    private val studentIdProvider: () -> String? = { null },
    private val now: () -> Long = { System.currentTimeMillis() }
) : NotesRepository {

    override suspend fun getNotesData(): ResourceResult<NotesData> = load(forceRefresh = false)

    /** Bypasses the mirror and re-reads from the database. */
    suspend fun refresh(): ResourceResult<NotesData> = load(forceRefresh = true)

    private suspend fun load(forceRefresh: Boolean): ResourceResult<NotesData> {
        val studentId = studentIdProvider()
        val cached = studentId?.let { notesCache?.load(it) }

        if (cached != null && !forceRefresh) {
            val stale = studentId == null || notesCache?.isStale(studentId, MAX_AGE_MILLIS, now()) != false
            if (!stale) return ResourceResult.Success(cached)
        }

        return when (val remote = fetchRemote()) {
            is ResourceResult.Success -> {
                studentId?.let { notesCache?.save(it, remote.data) }
                remote
            }
            // Offline with something to show beats an error screen.
            is ResourceResult.Error -> cached?.let { ResourceResult.Success(it) } ?: remote
            ResourceResult.Loading -> ResourceResult.Error("Notes are still loading.")
        }
    }

    private suspend fun fetchRemote(): ResourceResult<NotesData> {
        val client = clientProvider()
            ?: return ResourceResult.Error("Notes are unavailable right now.")

        // Row level security is evaluated against the signed-in student, so the session
        // must exist before the first read. This ViewModel is constructed while the nav
        // graph composes, which can be before sign-in, so wait for a real session rather
        // than merely for the SDK to stop initialising: the intermediate
        // NotAuthenticated state would otherwise be reported to the student as being
        // signed out, and with no retry that error then stuck for the whole session.
        val authenticated = withTimeoutOrNull(SESSION_WAIT_MS) {
            client.auth.sessionStatus.first { it is SessionStatus.Authenticated }
        }
        if (authenticated !is SessionStatus.Authenticated) {
            return ResourceResult.Error("Please sign in to view notes.")
        }

        val rows = runCatching {
            client.from("resources")
                .select {
                    filter { eq("resource_type", RESOURCE_TYPE_NOTE) }
                    order(column = "created_at", order = Order.DESCENDING)
                    limit(MAX_NOTES.toLong())
                }
                .decodeList<ResourceRow>()
        }.getOrElse {
            Log.e(TAG, "notes read failed", it)
            return ResourceResult.Error(it.toUserMessage())
        }

        // Only six subjects exist, so one unfiltered read replaces a second round trip.
        val subjectsById = runCatching {
            client.from("subjects").select().decodeList<SubjectRow>().associateBy { it.id }
        }.getOrDefault(emptyMap())

        val nowMillis = now()
        val cutoff = nowMillis - RECENT_WINDOW_MILLIS

        val notes = rows.mapNotNull { row ->
            val driveUrl = row.driveUrl?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            NoteResource(
                id = row.id,
                title = row.title,
                subjectId = row.subjectId,
                subjectName = subjectsById[row.subjectId]?.name ?: "General",
                // A Drive link carries no file type or size. Neither is invented here.
                fileType = NoteFileType.DRIVE,
                fileSize = null,
                timeAgo = relativeTime(parseIsoMillis(row.createdAt), nowMillis),
                isPinned = row.isPinned,
                driveUrl = driveUrl,
                description = row.description?.takeIf { it.isNotBlank() }
            )
        }

        val recentCount = rows.count { row ->
            val created = parseIsoMillis(row.createdAt)
            created != null && nowMillis - created < RECENT_WINDOW_MILLIS
        }

        return ResourceResult.Success(
            NotesData(
                summary = NotesSummary(
                    totalResources = notes.size,
                    recentlyAdded = recentCount
                ),
                recentResources = notes.sortedByDescending { it.isPinned }.take(RECENT_LIMIT),
                allResources = notes,
                subjects = notes.groupBy { it.subjectId }
                    .map { (id, group) ->
                        NoteSubject(id = id, name = group.first().subjectName, resourceCount = group.size)
                    }
                    .sortedBy { it.name }
            )
        )
    }

    override suspend fun getResourcesBySubject(subjectId: String): ResourceResult<List<NoteResource>> =
        getNotesData().mapData { data ->
            data.allResources.filter { it.subjectId == subjectId }
        }

    /** Filters the already-fetched list, so a keystroke never triggers a query. */
    override suspend fun searchResources(query: String): ResourceResult<List<NoteResource>> =
        getNotesData().mapData { data ->
            val all = data.allResources
            if (query.isBlank()) {
                all
            } else {
                all.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.subjectName.contains(query, ignoreCase = true)
                }
            }
        }

    private companion object {
        const val TAG = "NotesRepository"
        const val RESOURCE_TYPE_NOTE = "note"
        const val MAX_NOTES = 100
        const val SESSION_WAIT_MS = 10_000L
        const val RECENT_LIMIT = 6
        const val RECENT_WINDOW_MILLIS = 7L * 24L * 60L * 60L * 1000L
        val MAX_AGE_MILLIS = NotesCache.DEFAULT_MAX_AGE_MILLIS
    }
}

private inline fun <T, R> ResourceResult<T>.mapData(
    transform: (T) -> R
): ResourceResult<R> = when (this) {
    is ResourceResult.Success -> ResourceResult.Success(transform(data))
    is ResourceResult.Error -> this
    ResourceResult.Loading -> ResourceResult.Error("Notes are still loading.")
}

/**
 * Parses the ISO-8601 timestamps PostgREST returns, which carry microsecond precision
 * (e.g. `2026-10-01T16:12:30.724407+00:00`).
 *
 * The fraction is truncated to milliseconds before parsing because `SimpleDateFormat`
 * treats `S` as a millisecond field: handing it six digits reads `724407` as 724407
 * *milliseconds*, which is about twelve minutes, and silently corrupts every relative
 * label derived from it.
 */
internal fun parseIsoMillis(isoTimestamp: String?): Long? {
    val raw = isoTimestamp?.trim()?.takeIf { it.isNotEmpty() } ?: return null

    // Drop the zone designator; the server always reports UTC.
    val withoutZone = raw.substringBefore('+').substringBefore('Z').trim()
    val match = ISO_SHAPE.matchEntire(withoutZone) ?: return null
    val (base, fraction) = match.destructured

    val normalised = if (fraction.isEmpty()) {
        base
    } else {
        "$base.${fraction.take(3).padEnd(3, '0')}"
    }

    for (pattern in PARSE_PATTERNS) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                .parse(normalised)
        }.getOrNull()
        if (parsed != null) return parsed.time
    }
    return null
}

private val ISO_SHAPE = Regex("""^(\d{4}-\d{2}-\d{2}[T ]\d{2}:\d{2}:\d{2})(?:\.(\d+))?$""")

private val PARSE_PATTERNS = listOf(
    "yyyy-MM-dd'T'HH:mm:ss.SSS",
    "yyyy-MM-dd HH:mm:ss.SSS",
    "yyyy-MM-dd'T'HH:mm:ss",
    "yyyy-MM-dd HH:mm:ss"
)

/**
 * Formats a timestamp as a short relative label. Returns an empty string when the
 * timestamp cannot be parsed, so the UI can omit it rather than show a wrong one.
 */
internal fun relativeTime(createdAtMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
    if (createdAtMillis == null) return ""
    val diff = nowMillis - createdAtMillis
    if (abs(diff) < 60_000) return "Just now"

    val minutes = diff / 60_000
    val hours = minutes / 60
    val days = hours / 24

    return when {
        minutes < 60 -> "$minutes min ago"
        hours < 24 -> if (hours == 1L) "1 hour ago" else "$hours hours ago"
        days < 7 -> if (days == 1L) "1 day ago" else "$days days ago"
        days < 14 -> "1 week ago"
        days < 30 -> "${days / 7} weeks ago"
        else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(createdAtMillis))
    }
}

private fun Throwable.toUserMessage(): String {
    val detail = generateSequence(this) { it.cause }.joinToString(" ") { it.message.orEmpty() }
    return when {
        detail.contains("Unable to resolve host", ignoreCase = true) ||
            detail.contains("Failed to connect", ignoreCase = true) ||
            detail.contains("Connection refused", ignoreCase = true) ||
            detail.contains("timeout", ignoreCase = true) ->
            "Cannot reach the server. Showing saved notes."
        // 42501 here means the request went out without a usable session, which is a
        // sign-in problem rather than a generic failure worth hiding behind "try again".
        detail.contains("42501", ignoreCase = true) ||
            detail.contains("permission denied for table", ignoreCase = true) ->
            "Please sign in again to view notes."
        else -> "Something went wrong. Please try again."
    }
}
