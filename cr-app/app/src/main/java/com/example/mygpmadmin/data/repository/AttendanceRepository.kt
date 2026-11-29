package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.AttendanceScopeSnapshot
import com.example.mygpmadmin.data.model.ClosedSession
import com.example.mygpmadmin.data.model.CreatedSession
import com.example.mygpmadmin.data.model.LiveSessionState
import com.example.mygpmadmin.data.model.SessionRoster
import com.example.mygpmadmin.data.model.StartedSession

/**
 * Machine-readable outcome codes shared by every attendance RPC.
 *
 * The UI branches on these rather than on message text, because the messages are
 * written for staff and may change.
 */
object AttendanceCode {
    const val UNAUTHORIZED = "UNAUTHORIZED"
    const val LOCATION_REQUIRED = "LOCATION_REQUIRED"
    const val SESSION_NOT_FOUND = "SESSION_NOT_FOUND"
    const val INVALID_STATUS = "INVALID_STATUS"
    const val WINDOW_OPEN = "WINDOW_OPEN"
    const val ALREADY_CLOSED = "ALREADY_CLOSED"
    const val SESSION_CLOSED = "SESSION_CLOSED"
    const val OVERRIDE_SAVED = "OVERRIDE_SAVED"
    const val OVERRIDE_EXPIRED = "OVERRIDE_EXPIRED"
    const val STUDENT_NOT_FOUND = "STUDENT_NOT_FOUND"
}

/** Outcome of an attendance call. [code] is null for transport-level failures. */
sealed interface AttendanceResult<out T> {
    data class Success<T>(val value: T) : AttendanceResult<T>
    data class Failure(val code: String?, val message: String) : AttendanceResult<Nothing>

    companion object {
        /** Wraps [block] into a Failure instead of throwing. */
        inline fun <T> runCatching(block: () -> AttendanceResult<T>): AttendanceResult<T> =
            block()
    }
}

interface AttendanceRepository {
    /** Scopes this staff member may run attendance for. Drives the picker. */
    suspend fun loadScopes(): AttendanceResult<AttendanceScopeSnapshot>

    /** Creates a session and returns its code. The timer is not running yet. */
    suspend fun createSession(
        subjectId: String,
        classId: String,
        shiftId: String,
        groupId: String?,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double? = null,
        accuracyMeters: Double? = null
    ): AttendanceResult<CreatedSession>

    /** Opens the join window. Server decides the real deadline. */
    suspend fun startTimer(sessionId: String): AttendanceResult<StartedSession>

    /** Polled while a session runs. */
    suspend fun loadLiveState(sessionId: String): AttendanceResult<LiveSessionState>

    /** Full class roster, used to correct individual students. */
    suspend fun loadRoster(sessionId: String): AttendanceResult<SessionRoster>

    /** Corrects one student inside the 10-minute window. */
    suspend fun overrideAttendance(
        sessionId: String,
        studentId: String,
        isPresent: Boolean,
        reason: String?
    ): AttendanceResult<Unit>

    /** Closes the session. Rejects finalizing while the window is still open. */
    suspend fun closeSession(
        sessionId: String,
        cancel: Boolean = false
    ): AttendanceResult<ClosedSession>
}