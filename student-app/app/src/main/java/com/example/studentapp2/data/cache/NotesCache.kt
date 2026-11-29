package com.example.studentapp2.data.cache

import android.content.Context
import com.example.studentappgpm.data.model.NotesData
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Local mirror of the student's notes.
 *
 * Exists so repeat visits to the Notes screen cost no database queries at all on a
 * free-tier project: the repository serves this first and only revalidates when the
 * caller forces a refresh or the entry has gone stale.
 *
 * An interface rather than a concrete class so the repository can be unit tested
 * without an Android Context.
 */
interface NotesCache {
    fun save(studentId: String, data: NotesData)
    fun load(studentId: String): NotesData?
    fun hasCache(studentId: String): Boolean

    /**
     * True when the cached copy is older than [maxAgeMillis]. A stale entry is still
     * worth showing, so callers serve it and refresh behind it.
     */
    fun isStale(studentId: String, maxAgeMillis: Long, now: Long = System.currentTimeMillis()): Boolean

    fun clear(studentId: String)
    fun clearAll()

    companion object {
        /** Notes change rarely; a day-old mirror is not worth a round trip on its own. */
        const val DEFAULT_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}

class SharedPrefsNotesCache(context: Context) : NotesCache {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun save(studentId: String, data: NotesData) {
        runCatching {
            preferences.edit()
                .putString(key(studentId), json.encodeToString(data))
                .putLong(timestampKey(studentId), System.currentTimeMillis())
                .apply()
        }
    }

    override fun load(studentId: String): NotesData? {
        val payload = preferences.getString(key(studentId), null) ?: return null
        return runCatching { json.decodeFromString<NotesData>(payload) }.getOrNull()
    }

    override fun hasCache(studentId: String): Boolean = preferences.contains(key(studentId))

    override fun isStale(
        studentId: String,
        maxAgeMillis: Long,
        now: Long
    ): Boolean {
        val writtenAt = if (preferences.contains(key(studentId))) {
            preferences.getLong(timestampKey(studentId), 0L)
        } else {
            return true
        }
        return now - writtenAt >= maxAgeMillis
    }

    override fun clear(studentId: String) {
        preferences.edit()
            .remove(key(studentId))
            .remove(timestampKey(studentId))
            .apply()
    }

    override fun clearAll() = preferences.edit().clear().apply()

    private fun key(studentId: String) = "notes:$studentId"
    private fun timestampKey(studentId: String) = "notes_ts:$studentId"

    companion object {
        const val PREFERENCES = "gpm_notes_cache"
    }
}