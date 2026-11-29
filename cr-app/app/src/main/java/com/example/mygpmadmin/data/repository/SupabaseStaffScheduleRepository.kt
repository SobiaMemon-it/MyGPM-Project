package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.cache.StaffScheduleCache
import com.example.mygpmadmin.data.model.ScheduleDayFilter
import com.example.mygpmadmin.data.model.StaffScheduleEntry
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

sealed interface ScheduleResult<out T> {
    data class Success<T>(val value: T) : ScheduleResult<T>
    data class Failure(val message: String) : ScheduleResult<Nothing>
}

/**
 * One (class, shift) the staff member is assigned to, plus the subjects they cover there.
 *
 * `subjectIds` is empty for a shift-wide assignment, which means the staff member covers
 * every subject offered in that class and shift rather than a named few.
 */
private data class StaffScope(
    val classId: String,
    val shiftId: String,
    val className: String,
    val shiftName: String,
    val subjectIds: Set<String>
)

/**
 * A timetable row. The subject name is resolved separately, matching how the student app
 * reads the same table, so both apps decode it the same way.
 */
@Serializable
private data class TimetableRow(
    val id: String,
    @SerialName("class_id") val classId: String,
    @SerialName("shift_id") val shiftId: String,
    @SerialName("subject_id") val subjectId: String,
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val room: String? = null,
    @SerialName("entry_type") val entryType: String? = null
)

@Serializable
private data class SubjectEntity(
    val id: String,
    val name: String? = null,
    @SerialName("is_practical") val isPractical: Boolean = false
)

interface StaffScheduleRepository {
    /**
     * Lectures for the requested day, already filtered to this staff member's scope.
     *
     * An empty list is a normal result, not a failure: a staff member with no assignment,
     * or nothing booked on the chosen day, has no lectures to show.
     */
    suspend fun loadSchedule(filter: ScheduleDayFilter): ScheduleResult<List<StaffScheduleEntry>>

    /**
     * Cached lectures for [filter] with no network access, for the first frame.
     *
     * Null means nothing is cached yet, which is distinct from an empty list meaning
     * "nothing booked". Repositories without a cache return null.
     */
    fun loadCachedSchedule(filter: ScheduleDayFilter): List<StaffScheduleEntry>? = null
}

/**
 * Postgres returns "09:30:00"; the schedule card shows a 12-hour time like "9:30 AM".
 *
 * The middle-of-the-day hours are the awkward part: 00:xx is 12 AM, not 0 AM, and 12:xx
 * stays 12 PM rather than becoming 0 PM. Anything unparseable is passed through trimmed
 * rather than replaced with a guess, so a malformed time stays visible instead of
 * turning into a plausible-looking wrong lecture slot.
 */
internal fun formatScheduleTime(value: String): String {
    val trimmed = value.trim()
    val parts = trimmed.split(":")
    if (parts.size < 2) return trimmed.ifEmpty { "--:--" }

    val hour = parts[0].toIntOrNull() ?: return trimmed
    val minute = parts[1].take(2)
    if (hour !in 0..23) return trimmed

    val suffix = if (hour < 12) "AM" else "PM"
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return "$displayHour:$minute $suffix"
}

object StaffScheduleRepositoryFactory {
    fun create(cache: StaffScheduleCache? = null): StaffScheduleRepository =
        SupabaseStaffScheduleRepository(cache = cache)
}

class SupabaseStaffScheduleRepository(
    private val clientProvider: () -> SupabaseClient? = { SupabaseProvider.createClientOrNull() },
    private val cache: StaffScheduleCache? = null
) : StaffScheduleRepository {

    /**
     * One guard per day of the week, not one per session.
     *
     * The cache is keyed per day, so a single session-wide guard was inconsistent with it:
     * once "Today" had loaded, tapping "Mon" found nothing cached for Monday and was then
     * refused by the already-retired guard, so the day could never load at all. Each day
     * earns its own single successful fetch, which still keeps repeat visits on that day
     * local reads.
     */
    private val revalidations = mutableMapOf<Int, OncePerSession>()

    internal fun guardFor(day: Int): OncePerSession = synchronized(revalidations) {
        revalidations.getOrPut(day) { OncePerSession() }
    }

    override fun loadCachedSchedule(filter: ScheduleDayFilter): List<StaffScheduleEntry>? =
        cache?.load(ScheduleDayFilter.resolve(filter))

    override suspend fun loadSchedule(filter: ScheduleDayFilter): ScheduleResult<List<StaffScheduleEntry>> {
        val day = ScheduleDayFilter.resolve(filter)
        val revalidation = guardFor(day)

        // A repeat visit to a day already loaded this session reads the cache.
        if (revalidation.hasRun) {
            cache?.load(day)?.let { return ScheduleResult.Success(it) }
        }
        return revalidation.runOnce { fetchAndCache(day) }
            ?: cache?.load(day)
                ?.let { ScheduleResult.Success(it) }
            ?: ScheduleResult.Failure("Could not load your timetable. Please try again.")
    }

    private suspend fun fetchAndCache(day: Int): ScheduleResult<List<StaffScheduleEntry>> = guard {
        val scopes = loadScopes()
        if (scopes.isEmpty()) return@guard ScheduleResult.Success(emptyList())

        // Fetched once for all scopes rather than per class and shift.
        val subjects = client().postgrest.from("subjects")
            .select()
            .decodeList<SubjectEntity>()
            .associateBy { it.id }

        val entries = scopes.flatMap { scope -> loadEntriesFor(scope, day, subjects) }
            .distinctBy { it.id }
            .sortedBy { it.startTime }

        // An empty day is cached too, so revisiting it stays instant instead of
        // re-querying just to be told again that nothing is booked.
        cache?.save(day, entries)

        ScheduleResult.Success(entries)
    }

    private suspend fun loadScopes(): List<StaffScope> {
        // Reuses the wire types the attendance repository already declares for this same
        // RPC, so the shape of get_my_staff_assignments is described in one place.
        val response = client().postgrest.rpc(function = "get_my_staff_assignments")
            .decodeAs<ScopesResponse>()

        if (!response.success) return emptyList()

        // The RPC expands a shift-wide assignment into one row per subject offered, so
        // several rows collapse onto the same class and shift. Grouping here means one
        // timetable request per class and shift rather than one per subject.
        return response.scopes
            .groupBy { it.classId to it.shiftId }
            .map { (key, rows) ->
                StaffScope(
                    classId = key.first,
                    shiftId = key.second,
                    className = rows.first().className,
                    shiftName = rows.first().shiftName,
                    // Empty only if the RPC ever returns a row with no subject, which
                    // widens the filter back to every subject in that class and shift.
                    subjectIds = rows.mapNotNull { it.subjectId.takeIf(String::isNotBlank) }.toSet()
                )
            }
    }

    private suspend fun loadEntriesFor(
        scope: StaffScope,
        day: Int,
        subjects: Map<String, SubjectEntity>
    ): List<StaffScheduleEntry> {
        val rows = client().postgrest.from("timetable")
            .select {
                filter {
                    eq("class_id", scope.classId)
                    eq("shift_id", scope.shiftId)
                    eq("day_of_week", day)
                }
                order(column = "start_time", order = Order.ASCENDING)
            }
            .decodeList<TimetableRow>()

        return rows
            // A subject-specific assignment sees only its own subjects. A shift-wide
            // assignment has an empty set and so keeps everything.
            .filter { scope.subjectIds.isEmpty() || it.subjectId in scope.subjectIds }
            .map { row ->
                val subject = subjects[row.subjectId]
                StaffScheduleEntry(
                    id = row.id,
                    dayOfWeek = row.dayOfWeek,
                    startTime = formatTime(row.startTime),
                    endTime = formatTime(row.endTime),
                    // No invented subject name: a subject that did not come back says
                    // nothing, so it is labelled as an unnamed session rather than guessed.
                    subjectName = subject?.name?.takeIf { it.isNotBlank() } ?: "Session",
                    room = row.room?.takeIf { it.isNotBlank() } ?: "Room TBA",
                    className = scope.className,
                    shiftName = scope.shiftName,
                    isPractical = subject?.isPractical == true
                )
            }
    }

    internal fun formatTime(value: String): String = formatScheduleTime(value)

    /**
     * Row level security is evaluated against the signed-in staff member, so a real
     * session must exist before any query. This screen is reachable while the nav graph
     * composes, which can be before sign-in.
     */
    private suspend fun awaitSession() {
        withTimeoutOrNull(SESSION_WAIT_MS) {
            client().auth.sessionStatus.first { it is SessionStatus.Authenticated }
        }
    }

    private fun client(): SupabaseClient =
        clientProvider() ?: error("Supabase client is not configured.")

    private suspend fun <T> guard(block: suspend () -> ScheduleResult<T>): ScheduleResult<T> =
        try {
            awaitSession()
            block()
        } catch (throwable: Throwable) {
            ScheduleResult.Failure(throwable.toUserMessage())
        }

    private fun Throwable.toUserMessage(): String {
        val detail = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }
        return when {
            detail.contains("42501", ignoreCase = true) ||
                detail.contains("violates row-level security", ignoreCase = true) ||
                detail.contains("permission denied", ignoreCase = true) ->
                "Sign in again to load your timetable."
            detail.contains("Unable to resolve host", ignoreCase = true) ||
                detail.contains("Failed to connect", ignoreCase = true) ||
                detail.contains("timeout", ignoreCase = true) ->
                "Cannot reach the server. Check your connection and try again."
            else -> "Something went wrong. Please try again."
        }
    }

    private companion object {
        const val SESSION_WAIT_MS = 10_000L
    }
}
