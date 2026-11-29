package com.example.studentapp2.data.cache

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A display name the student chose for themselves, stored only on this device.
 *
 * Purpose: the official roster stores names surname-first and `profiles.first_name` was
 * backfilled by a rule that has to guess for two-word names, so a greeting can come out
 * as "AGRAWAL". This lets a student correct what they are called without a database write
 * and without waiting on the network.
 *
 * Keyed by [profileId] rather than a single slot. College lab phones are shared, and a
 * single slot would let the next student to sign in inherit the previous one's name.
 *
 * Every read is guarded: this is an optional nicety in front of the dashboard, so a
 * corrupt preferences file must never stop the app from opening.
 */
class DisplayNameStore(context: Context) {

    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    private val _name = MutableStateFlow<String?>(null)

    /**
     * The name currently in effect, or null when the student has not chosen one.
     * Emits on every change so the dashboard greeting updates without a reload.
     */
    val name: StateFlow<String?> = _name.asStateFlow()

    /**
     * Loads the name for [profileId]. Call once per session, after the context is known.
     *
     * A profile change is treated as a different student: the previous name is discarded
     * rather than carried over, so switching accounts cannot leak a name.
     */
    fun load(profileId: String) {
        _name.value = read(profileId)
    }

    fun nameFor(profileId: String): String? = read(profileId)

    /** Stores the chosen name. Blank input clears it and restores the roster name. */
    fun set(profileId: String, name: String) {
        val trimmed = name.trim()
        runCatching {
            if (trimmed.isEmpty()) {
                preferences.edit().remove(key(profileId)).apply()
                _name.value = null
            } else {
                preferences.edit().putString(key(profileId), trimmed.take(MAX_LENGTH)).apply()
                _name.value = trimmed.take(MAX_LENGTH)
            }
        }.onFailure {
            // Keep whatever was already on screen rather than half-applying the change.
            _name.value = read(profileId)
        }
    }

    fun clear(profileId: String) {
        runCatching { preferences.edit().remove(key(profileId)).apply() }
        if (read(profileId) == null) _name.value = null
    }

    private fun read(profileId: String): String? = runCatching {
        preferences.getString(key(profileId), null)?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun key(profileId: String) = "display_name:$profileId"

    private companion object {
        const val PREFERENCES = "gpm_display_name"
        const val MAX_LENGTH = 40
    }
}