package com.example.studentapp2.data.cache

import android.content.Context
import com.example.studentappgpm.data.model.ScheduleItem
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar

@Serializable
data class CachedTimetableEntry(
    val id: String,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val subjectName: String,
    val room: String,
    val entryType: String = "lecture",
    val dotColorHex: Long = 0xFF8B5CF6L
)

class TimetableCache(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun save(scopeKey: String, entries: List<CachedTimetableEntry>) {
        runCatching {
            val payload = json.encodeToString(entries)
            preferences.edit()
                .putString(key(scopeKey), payload)
                .putLong(timestampKey(scopeKey), System.currentTimeMillis())
                .apply()
        }
    }

    fun load(scopeKey: String): List<CachedTimetableEntry> {
        val payload = preferences.getString(key(scopeKey), null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<CachedTimetableEntry>>(payload)
        }.getOrDefault(emptyList())
    }

    fun loadTodaySchedule(scopeKey: String, dayOfWeek: Int? = null): List<ScheduleItem> {
        val targetDay = dayOfWeek ?: currentPostgresDayOfWeek()
        val entries = load(scopeKey).filter { it.dayOfWeek == targetDay }
        return entries.map { entry ->
            ScheduleItem(
                id = entry.id,
                time = "${entry.startTime} - ${entry.endTime}",
                subjectName = entry.subjectName,
                location = entry.room,
                dotColorHex = entry.dotColorHex
            )
        }
    }

    fun hasCache(scopeKey: String): Boolean =
        preferences.contains(key(scopeKey))

    fun clear(scopeKey: String) {
        preferences.edit()
            .remove(key(scopeKey))
            .remove(timestampKey(scopeKey))
            .apply()
    }

    fun clearAll() = preferences.edit().clear().apply()

    private fun key(scopeKey: String) = "timetable:$scopeKey"
    private fun timestampKey(scopeKey: String) = "timetable_ts:$scopeKey"

    companion object {
        const val PREFERENCES = "gpm_timetable_cache"

        fun currentPostgresDayOfWeek(): Int {
            val calendar = Calendar.getInstance()
            return when (val d = calendar.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> 7
                else -> d - 1
            }
        }
    }
}
