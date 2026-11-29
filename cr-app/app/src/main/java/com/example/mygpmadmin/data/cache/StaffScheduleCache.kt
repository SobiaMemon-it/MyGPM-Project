package com.example.mygpmadmin.data.cache

import android.content.Context
import com.example.mygpmadmin.data.model.StaffScheduleEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * On-device store for a staff member's timetable.
 *
 * The dashboard used to hit `get_my_staff_assignments`, `subjects` and `timetable` on
 * every screen entry and every day-filter change. Those results cannot change while the
 * app is running, so the lectures are cached per day and the dashboard paints from here
 * first, then revalidates once per session.
 *
 * Entries are stored per Postgres day-of-week so switching the day chip is a local read.
 */
class StaffScheduleCache(context: Context) {

    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    /** Writes the lectures for one day, replacing whatever was cached for it. */
    fun save(dayOfWeek: Int, entries: List<StaffScheduleEntry>) {
        // Encoded through the serializable wire type rather than the domain model.
        // StaffScheduleEntry is deliberately not @Serializable, so encoding it directly
        // threw at runtime and the previous runCatching swallowed that, leaving the cache
        // permanently empty without any visible symptom.
        val payload = runCatching {
            json.encodeToString(entries.map { it.toCached() })
        }.getOrElse { error ->
            android.util.Log.w(TAG, "Could not cache the timetable for day $dayOfWeek", error)
            null
        } ?: return

        preferences.edit()
            .putString(key(dayOfWeek), payload)
            .putLong(timestampKey(dayOfWeek), System.currentTimeMillis())
            .apply()
    }

    /**
     * Cached lectures for [dayOfWeek], or null when nothing is cached.
     *
     * Null is deliberately distinct from an empty list: an empty list is a real answer
     * meaning "nothing booked", while null means "not fetched yet" and the caller should
     * show a loading state instead of an empty timetable.
     */
    fun load(dayOfWeek: Int): List<StaffScheduleEntry>? {
        val payload = preferences.getString(key(dayOfWeek), null) ?: return null
        return runCatching {
            json.decodeFromString<List<CachedScheduleEntry>>(payload).map { it.toEntry() }
        }.getOrNull()
    }

    fun has(dayOfWeek: Int): Boolean = preferences.contains(key(dayOfWeek))

    fun lastUpdated(dayOfWeek: Int): Long = preferences.getLong(timestampKey(dayOfWeek), 0L)

    /**
     * Drops every cached day. Called on sign-out so one staff member's lectures are never
     * shown to whoever signs in next on a shared device.
     */
    fun clear() {
        preferences.edit().clear().apply()
    }

    /**
     * Bumped whenever the stored shape or the meaning of a stored value changes.
     *
     * Times were switched from 24-hour to 12-hour, and a cached entry keeps whatever
     * string it was written with. Without this, everyone who had already used the app
     * would keep seeing "13:30" until the cache happened to expire. Versioning the key
     * makes old entries unreachable in one step.
     */
    private fun key(dayOfWeek: Int) = "schedule:v$FORMAT_VERSION:$dayOfWeek"
    private fun timestampKey(dayOfWeek: Int) = "schedule:v$FORMAT_VERSION:ts:$dayOfWeek"

    private companion object {
        const val PREFERENCES = "gpm_staff_schedule_cache"
        const val TAG = "StaffScheduleCache"
        const val FORMAT_VERSION = 2
    }
}

/**
 * Wire shape for a cached lecture.
 *
 * Kept separate from [StaffScheduleEntry] so adding a field to the domain model later
 * cannot invalidate an existing cache written by an older build, which would otherwise
 * decode to null and silently blank the dashboard.
 */
@Serializable
internal data class CachedScheduleEntry(
    val id: String,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val subjectName: String,
    val room: String,
    val className: String,
    val shiftName: String,
    val isPractical: Boolean = false
) {
    fun toEntry() = StaffScheduleEntry(
        id = id,
        dayOfWeek = dayOfWeek,
        startTime = startTime,
        endTime = endTime,
        subjectName = subjectName,
        room = room,
        className = className,
        shiftName = shiftName,
        isPractical = isPractical
    )

    companion object {
        fun from(entry: StaffScheduleEntry) = CachedScheduleEntry(
            id = entry.id,
            dayOfWeek = entry.dayOfWeek,
            startTime = entry.startTime,
            endTime = entry.endTime,
            subjectName = entry.subjectName,
            room = entry.room,
            className = entry.className,
            shiftName = entry.shiftName,
            isPractical = entry.isPractical
        )
    }
}

internal fun StaffScheduleEntry.toCached() = CachedScheduleEntry.from(this)