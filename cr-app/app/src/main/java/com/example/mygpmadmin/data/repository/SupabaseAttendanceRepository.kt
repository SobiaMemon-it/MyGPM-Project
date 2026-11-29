package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.AttendanceMarkStatus
import com.example.mygpmadmin.data.model.AttendanceScope
import com.example.mygpmadmin.data.model.AttendanceScopeSnapshot
import com.example.mygpmadmin.data.model.ClosedSession
import com.example.mygpmadmin.data.model.CreatedSession
import com.example.mygpmadmin.data.model.LiveAttendee
import com.example.mygpmadmin.data.model.LiveSessionState
import com.example.mygpmadmin.data.model.RosterStudent
import com.example.mygpmadmin.data.model.SessionRoster
import com.example.mygpmadmin.data.model.SessionStatus
import com.example.mygpmadmin.data.model.StartedSession
import com.example.mygpmadmin.data.remote.SupabaseProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc as supabaseRpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Wire types. These mirror the jsonb shapes returned by the attendance RPCs.
// ---------------------------------------------------------------------------

@Serializable
internal data class ScopeEntity(
    @SerialName("class_id") val classId: String,
    @SerialName("class_name") val className: String,
    val semester: Int? = null,
    @SerialName("academic_year") val academicYear: String? = null,
    @SerialName("shift_id") val shiftId: String,
    @SerialName("shift_name") val shiftName: String,
    @SerialName("group_id") val groupId: String? = null,
    @SerialName("group_name") val groupName: String? = null,
    @SerialName("subject_id") val subjectId: String,
    @SerialName("subject_code") val subjectCode: String,
    @SerialName("subject_name") val subjectName: String,
    @SerialName("is_practical") val isPractical: Boolean = false,
    @SerialName("shift_wide") val shiftWide: Boolean = false,
    @SerialName("offering_id") val offeringId: String? = null
)

@Serializable
internal data class ScopesResponse(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    val role: String? = null,
    @SerialName("scope_count") val scopeCount: Int? = null,
    @SerialName("is_shift_scoped") val isShiftScoped: Boolean = false,
    @SerialName("can_start_attendance") val canStartAttendance: Boolean = false,
    @SerialName("can_correct_attendance") val canCorrectAttendance: Boolean = false,
    val scopes: List<ScopeEntity> = emptyList()
)

@Serializable
internal data class CreateSessionParams(
    @SerialName("p_subject_id") val subjectId: String,
    @SerialName("p_class_id") val classId: String,
    @SerialName("p_shift_id") val shiftId: String,
    @SerialName("p_latitude") val latitude: Double,
    @SerialName("p_longitude") val longitude: Double,
    @SerialName("p_radius_meters") val radiusMeters: Double? = null,
    @SerialName("p_group_id") val groupId: String? = null,
    @SerialName("p_accuracy_meters") val accuracyMeters: Double? = null
)

@Serializable
internal data class SessionCreatedResponse(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("session_code") val sessionCode: String? = null,
    val status: String? = null,
    @SerialName("radius_meters") val radiusMeters: Double? = null
)

@Serializable
internal data class SessionIdParams(@SerialName("p_session_id") val sessionId: String)

@Serializable
internal data class TimerStartedResponse(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("session_code") val sessionCode: String? = null,
    val status: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    @SerialName("grace_seconds") val graceSeconds: Int? = null,
    @SerialName("override_deadline") val overrideDeadline: String? = null
)

@Serializable
internal data class AttendeeEntity(
    @SerialName("student_id") val studentId: String,
    @SerialName("roll_number") val rollNumber: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    val status: String? = null,
    @SerialName("marked_at") val markedAt: String? = null,
    @SerialName("distance_meters") val distanceMeters: Double? = null,
    @SerialName("is_override") val isOverride: Boolean = false
)

@Serializable
internal data class LiveStateResponse(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("session_code") val sessionCode: String? = null,
    val status: String? = null,
    @SerialName("timer_seconds_left") val timerSecondsLeft: Int? = null,
    @SerialName("override_seconds_left") val overrideSecondsLeft: Int? = null,
    @SerialName("override_window_open") val overrideWindowOpen: Boolean? = null,
    @SerialName("total_students") val totalStudents: Int? = null,
    @SerialName("present_count") val presentCount: Int? = null,
    val attendees: List<AttendeeEntity> = emptyList()
)

@Serializable
internal data class RosterEntryEntity(
    @SerialName("student_id") val studentId: String,
    @SerialName("roll_number") val rollNumber: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("enrollment_no") val enrollmentNumber: String? = null,
    @SerialName("is_present") val isPresent: Boolean = false,
    @SerialName("marked_at") val markedAt: String? = null,
    @SerialName("distance_meters") val distanceMeters: Double? = null,
    @SerialName("override_reason") val overrideReason: String? = null
)

@Serializable
internal data class RosterResponse(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("session_code") val sessionCode: String? = null,
    val roster: List<RosterEntryEntity> = emptyList()
)

@Serializable
internal data class OverrideParams(
    @SerialName("p_session_id") val sessionId: String,
    @SerialName("p_student_id") val studentId: String,
    @SerialName("p_status") val status: String,
    @SerialName("p_reason") val reason: String
)

@Serializable
internal data class MutationResponse(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    @SerialName("session_id") val sessionId: String? = null,
    val status: String? = null
)

@Serializable
internal data class CloseSessionParams(
    @SerialName("p_session_id") val sessionId: String,
    @SerialName("p_target_status") val targetStatus: String
)

class SupabaseAttendanceRepository(
    private val clientProvider: () -> SupabaseClient? = { SupabaseProvider.createClientOrNull() }
) : AttendanceRepository {

    override suspend fun loadScopes(): AttendanceResult<AttendanceScopeSnapshot> = guard {
        val response = rpc("get_my_staff_assignments").decodeAs<ScopesResponse>()
        if (!response.success) {
            AttendanceResult.Failure(
                response.code,
                response.message ?: "Could not load attendance scopes."
            )
        } else {
            AttendanceResult.Success(
                AttendanceScopeSnapshot(
                    role = response.role.orEmpty(),
                    isShiftScoped = response.isShiftScoped,
                    canStartAttendance = response.canStartAttendance,
                    canCorrectAttendance = response.canCorrectAttendance,
                    scopes = response.scopes.map { it.toDomain() }
                )
            )
        }
    }

    override suspend fun createSession(
        subjectId: String,
        classId: String,
        shiftId: String,
        groupId: String?,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double?,
        accuracyMeters: Double?
    ): AttendanceResult<CreatedSession> = guard {
        val response = rpc(
            "create_attendance_session",
            CreateSessionParams(
                subjectId = subjectId,
                classId = classId,
                shiftId = shiftId,
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters,
                groupId = groupId,
                accuracyMeters = accuracyMeters
            )
        ).decodeAs<SessionCreatedResponse>()

        val sessionId = response.sessionId
        val sessionCode = response.sessionCode
        if (!response.success || sessionId == null || sessionCode == null) {
            AttendanceResult.Failure(
                response.code,
                response.message ?: "Could not create the attendance session."
            )
        } else {
            AttendanceResult.Success(
                CreatedSession(
                    sessionId = sessionId,
                    sessionCode = sessionCode,
                    status = SessionStatus.fromDatabaseValue(response.status),
                    radiusMeters = response.radiusMeters ?: DEFAULT_RADIUS_METERS,
                    message = response.message
                )
            )
        }
    }

    override suspend fun startTimer(sessionId: String): AttendanceResult<StartedSession> = guard {
        val response = rpc(
            "start_attendance_timer",
            SessionIdParams(sessionId)
        ).decodeAs<TimerStartedResponse>()

        if (!response.success || response.sessionId == null || response.expiresAt == null) {
            AttendanceResult.Failure(
                response.code,
                response.message ?: "Could not start the attendance timer."
            )
        } else {
            AttendanceResult.Success(
                StartedSession(
                    sessionId = response.sessionId,
                    sessionCode = response.sessionCode.orEmpty(),
                    status = SessionStatus.fromDatabaseValue(response.status),
                    startedAt = response.startedAt.orEmpty(),
                    expiresAt = response.expiresAt,
                    durationSeconds = response.durationSeconds ?: DEFAULT_JOIN_WINDOW_SECONDS,
                    graceSeconds = response.graceSeconds ?: DEFAULT_GRACE_SECONDS,
                    overrideDeadline = response.overrideDeadline,
                    message = response.message
                )
            )
        }
    }

    override suspend fun loadLiveState(sessionId: String): AttendanceResult<LiveSessionState> = guard {
        val response = rpc(
            "get_session_live_status",
            SessionIdParams(sessionId)
        ).decodeAs<LiveStateResponse>()

        if (!response.success || response.sessionId == null) {
            AttendanceResult.Failure(
                response.code,
                response.message ?: "Could not load the session."
            )
        } else {
            AttendanceResult.Success(
                LiveSessionState(
                    sessionId = response.sessionId,
                    sessionCode = response.sessionCode.orEmpty(),
                    status = SessionStatus.fromDatabaseValue(response.status),
                    timerSecondsLeft = response.timerSecondsLeft ?: 0,
                    overrideSecondsLeft = response.overrideSecondsLeft ?: 0,
                    totalStudents = response.totalStudents ?: 0,
                    presentCount = response.presentCount ?: 0,
                    attendees = response.attendees.map { it.toDomain() }
                )
            )
        }
    }

    override suspend fun loadRoster(sessionId: String): AttendanceResult<SessionRoster> = guard {
        val response = rpc(
            "get_session_student_roster",
            SessionIdParams(sessionId)
        ).decodeAs<RosterResponse>()

        if (!response.success || response.sessionId == null) {
            AttendanceResult.Failure(
                response.code,
                response.message ?: "Could not load the roster."
            )
        } else {
            AttendanceResult.Success(
                SessionRoster(
                    sessionId = response.sessionId,
                    sessionCode = response.sessionCode.orEmpty(),
                    students = response.roster.map { entry ->
                        RosterStudent(
                            studentId = entry.studentId,
                            rollNumber = entry.rollNumber,
                            fullName = entry.fullName,
                            enrollmentNumber = entry.enrollmentNumber,
                            isPresent = entry.isPresent,
                            markedAt = entry.markedAt,
                            distanceMeters = entry.distanceMeters,
                            overrideReason = entry.overrideReason
                        )
                    }
                )
            )
        }
    }

    override suspend fun overrideAttendance(
        sessionId: String,
        studentId: String,
        isPresent: Boolean,
        reason: String?
    ): AttendanceResult<Unit> = guard {
        val response = rpc(
            "cr_manual_override_attendance",
            OverrideParams(
                sessionId = sessionId,
                studentId = studentId,
                status = if (isPresent) "present" else "absent",
                reason = reason?.takeIf { it.isNotBlank() } ?: defaultOverrideReason(isPresent)
            )
        ).decodeAs<MutationResponse>()

        if (response.success) {
            AttendanceResult.Success(Unit)
        } else {
            AttendanceResult.Failure(
                response.code,
                response.message ?: "Could not update this student."
            )
        }
    }

    override suspend fun closeSession(
        sessionId: String,
        cancel: Boolean
    ): AttendanceResult<ClosedSession> = guard {
        val response = rpc(
            "finalize_attendance_session",
            CloseSessionParams(
                sessionId = sessionId,
                targetStatus = if (cancel) "cancelled" else "finalized"
            )
        ).decodeAs<MutationResponse>()

        // The live-status poll lazily closes expired sessions, so "already closed"
        // is a success from the caller's point of view.
        if (response.success || response.code == AttendanceCode.ALREADY_CLOSED) {
            AttendanceResult.Success(
                ClosedSession(
                    sessionId = response.sessionId ?: sessionId,
                    status = SessionStatus.fromDatabaseValue(response.status),
                    message = response.message
                )
            )
        } else {
            AttendanceResult.Failure(
                response.code,
                response.message ?: "Could not close the session."
            )
        }
    }

    // -----------------------------------------------------------------------

    private suspend fun rpc(function: String) =
        client().postgrest.rpc(function = function)

    // `Postgrest.rpc` is `inline fun <reified T : Any>` and encodes the arguments through
    // `serializer.encodeToJsonElement(parameters)`, so T must be the concrete params type.
    // Declaring `parameters: Any` here would pin T to Any and fail at runtime with
    // "Serializer for class 'Any' is not found"; `<reified T>` (nullable bound) doesn't
    // satisfy the library's `T : Any` bound either.
    private suspend inline fun <reified T : Any> rpc(function: String, parameters: T) =
        client().postgrest.supabaseRpc(function = function, parameters = parameters)

    private fun client(): SupabaseClient =
        clientProvider() ?: error("Supabase client is not configured.")

    /**
     * Converts a thrown transport/decode error into a [AttendanceResult.Failure]
     * with a null code, so callers only branch on codes for server-sent failures.
     */
    private suspend fun <T> guard(block: suspend () -> AttendanceResult<T>): AttendanceResult<T> =
        try {
            block()
        } catch (throwable: Throwable) {
            AttendanceResult.Failure(null, throwable.toUserMessage())
        }

    private fun Throwable.toUserMessage(): String {
        val detail = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }
        return when {
            detail.contains("Unable to resolve host", ignoreCase = true) ||
                detail.contains("Failed to connect", ignoreCase = true) ||
                detail.contains("Connection refused", ignoreCase = true) ||
                detail.contains("timeout", ignoreCase = true) ->
                "Cannot reach the server. Check your connection and try again."
            else -> "Something went wrong. Please try again."
        }
    }

    private fun defaultOverrideReason(isPresent: Boolean) =
        if (isPresent) "Marked present by staff" else "Marked absent by staff"

    private fun ScopeEntity.toDomain() = AttendanceScope(
        classId = classId,
        className = className,
        semester = semester,
        academicYear = academicYear,
        shiftId = shiftId,
        shiftName = shiftName,
        groupId = groupId,
        groupName = groupName,
        subjectId = subjectId,
        subjectCode = subjectCode,
        subjectName = subjectName,
        isPractical = isPractical,
        shiftWide = shiftWide,
        offeringId = offeringId
    )

    private fun AttendeeEntity.toDomain() = LiveAttendee(
        studentId = studentId,
        rollNumber = rollNumber,
        fullName = fullName,
        status = AttendanceMarkStatus.fromDatabaseValue(status),
        markedAt = markedAt,
        distanceMeters = distanceMeters,
        isOverride = isOverride
    )

    private companion object {
        const val DEFAULT_RADIUS_METERS = 100.0
        const val DEFAULT_JOIN_WINDOW_SECONDS = 30
        const val DEFAULT_GRACE_SECONDS = 5
    }
}