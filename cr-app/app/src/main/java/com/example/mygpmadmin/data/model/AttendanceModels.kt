package com.example.mygpmadmin.data.model

/**
 * Session lifecycle state, as stored in attendance_sessions.status.
 *
 * This is deliberately distinct from [AttendanceMarkStatus], which is the state of
 * a single student's record inside a session. The two are both called "status" by
 * the RPC payloads, so they are kept apart here.
 */
enum class SessionStatus(val databaseValue: String) {
    CREATED("created"),
    ACTIVE("active"),
    FINALIZED("finalized"),
    CANCELLED("cancelled"),
    CLOSED("closed"),
    EXPIRED("expired"),
    UNKNOWN("unknown");

    /** True once the session can no longer accept student joins. */
    val acceptsJoins: Boolean
        get() = this == CREATED || this == ACTIVE

    /** True once the 10-minute correction window has been resolved. */
    val isSettled: Boolean
        get() = this == FINALIZED || this == CANCELLED || this == CLOSED || this == EXPIRED

    companion object {
        fun fromDatabaseValue(value: String?): SessionStatus =
            entries.firstOrNull { it.databaseValue == value?.lowercase() } ?: UNKNOWN
    }
}

/**
 * State of one student's attendance record.
 *
 * "late" is only produced by the legacy correct_attendance flow; the CR override
 * screen only writes PRESENT or ABSENT.
 */
enum class AttendanceMarkStatus(val databaseValue: String) {
    PRESENT("present"),
    ABSENT("absent"),
    LATE("late"),
    UNKNOWN("unknown");

    /** Only PRESENT counts towards a student's attendance percentage. */
    val countsAsPresent: Boolean
        get() = this == PRESENT

    companion object {
        fun fromDatabaseValue(value: String?): AttendanceMarkStatus =
            entries.firstOrNull { it.databaseValue == value?.lowercase() } ?: UNKNOWN
    }
}

/**
 * One subject the signed-in staff member may run attendance for.
 *
 * A CR's shift-wide grant expands into one scope per active subject offering in
 * that shift; a teacher's grant names its subject directly. [shiftWide] records
 * which of the two produced this row.
 */
data class AttendanceScope(
    val classId: String,
    val className: String,
    val semester: Int?,
    val academicYear: String?,
    val shiftId: String,
    val shiftName: String,
    val groupId: String? = null,
    val groupName: String? = null,
    val subjectId: String,
    val subjectCode: String,
    val subjectName: String,
    val isPractical: Boolean = false,
    val shiftWide: Boolean = false,
    val offeringId: String? = null
) {
    val displayLabel: String
        get() = buildString {
            append(subjectCode)
            append(" - ")
            append(subjectName)
            if (groupName != null) {
                append(" (")
                append(groupName)
                append(")")
            }
        }

    val contextLabel: String
        get() = buildString {
            append(shiftName)
            if (groupName != null) {
                append(" / ")
                append(groupName)
            }
        }
}

/** Everything the app needs to decide which scopes to offer, and whether to offer any. */
data class AttendanceScopeSnapshot(
    val role: String,
    val isShiftScoped: Boolean,
    val canStartAttendance: Boolean,
    val canCorrectAttendance: Boolean,
    val scopes: List<AttendanceScope>
) {
    val isEmpty: Boolean get() = scopes.isEmpty()

    /** Scopes grouped by class and shift, for the picker's section headers. */
    val grouped: List<ScopeGroup>
        get() = scopes
            .groupBy { it.classId to it.shiftId }
            .map { (_, group) ->
                ScopeGroup(
                    classId = group.first().classId,
                    className = group.first().className,
                    shiftId = group.first().shiftId,
                    shiftName = group.first().shiftName,
                    scopes = group.sortedBy { it.subjectCode }
                )
            }
            .sortedBy { it.shiftName }
}

data class ScopeGroup(
    val classId: String,
    val className: String,
    val shiftId: String,
    val shiftName: String,
    val scopes: List<AttendanceScope>
)

/** Result of creating a session, before its timer has been started. */
data class CreatedSession(
    val sessionId: String,
    val sessionCode: String,
    val status: SessionStatus,
    val radiusMeters: Double,
    val message: String?
)

/** Result of starting the join timer on a created session. */
data class StartedSession(
    val sessionId: String,
    val sessionCode: String,
    val status: SessionStatus,
    val startedAt: String,
    val expiresAt: String,
    val durationSeconds: Int,
    val graceSeconds: Int,
    val overrideDeadline: String?,
    val message: String?
)

/** A student who has marked themselves in during the open window. */
data class LiveAttendee(
    val studentId: String,
    val rollNumber: String?,
    val fullName: String?,
    val status: AttendanceMarkStatus,
    val markedAt: String? = null,
    val distanceMeters: Double? = null,
    val isOverride: Boolean = false
)

/** Polling snapshot of a running session. */
data class LiveSessionState(
    val sessionId: String,
    val sessionCode: String,
    val status: SessionStatus,
    val timerSecondsLeft: Int,
    val overrideSecondsLeft: Int,
    val totalStudents: Int,
    val presentCount: Int,
    val attendees: List<LiveAttendee>
) {
    val overrideWindowOpen: Boolean get() = overrideSecondsLeft > 0

    val absentCount: Int get() = (totalStudents - presentCount).coerceAtLeast(0)
}

/** One row of the full class roster, used by the corrections screen. */
data class RosterStudent(
    val studentId: String,
    val rollNumber: String?,
    val fullName: String?,
    val enrollmentNumber: String? = null,
    val isPresent: Boolean = false,
    val markedAt: String? = null,
    val distanceMeters: Double? = null,
    val overrideReason: String? = null
)

data class SessionRoster(
    val sessionId: String,
    val sessionCode: String,
    val students: List<RosterStudent>
)

/** Terminal state of a session once the correction window has been resolved. */
data class ClosedSession(
    val sessionId: String,
    val status: SessionStatus,
    val message: String?
)
