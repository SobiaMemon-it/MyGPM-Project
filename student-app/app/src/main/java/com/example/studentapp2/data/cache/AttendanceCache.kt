package com.example.studentapp2.data.cache

import android.content.Context
import com.example.studentappgpm.data.model.AttendanceData
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AttendanceCache(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun save(studentId: String, data: AttendanceData) {
        runCatching {
            val payload = json.encodeToString(data)
            preferences.edit()
                .putString(key(studentId), payload)
                .putLong(timestampKey(studentId), System.currentTimeMillis())
                .apply()
        }
    }

    fun load(studentId: String): AttendanceData? {
        val payload = preferences.getString(key(studentId), null) ?: return null
        return runCatching {
            json.decodeFromString<AttendanceData>(payload)
        }.getOrNull()
    }

    fun hasCache(studentId: String): Boolean =
        preferences.contains(key(studentId))

    fun clear(studentId: String) {
        preferences.edit()
            .remove(key(studentId))
            .remove(timestampKey(studentId))
            .apply()
    }

    fun clearAll() = preferences.edit().clear().apply()

    private fun key(studentId: String) = "attendance:$studentId"
    private fun timestampKey(studentId: String) = "attendance_ts:$studentId"

    companion object {
        const val PREFERENCES = "gpm_attendance_cache"
    }
}