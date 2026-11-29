package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.AttendanceMarkStatus
import com.example.mygpmadmin.data.model.SessionStatus
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Decodes payloads captured verbatim from the live local database.
 *
 * Decoding runs under kotlinx' strict defaults ([Json] leaves `ignoreUnknownKeys`
 * false), so a test fails when a field the server sends is missing from the wire
 * DTO, and when a field is declared that the server never sends. That makes drift
 * in either direction visible without a running backend.
 */
class AttendancePayloadContractTest {

    private val json = Json {}

    // -----------------------------------------------------------------------
    // Captured from public.get_my_staff_assignments() as SS24IF002 (role = cr).
    // The server reported scope_count=6; the scope array and the count are both
    // trimmed here so the fixture stays internally consistent.
    // -----------------------------------------------------------------------
    private val scopesPayload = """
        {
          "role": "cr",
          "scopes": [
            {
              "class_id": "d1a710cb-c524-4744-9d31-d1d3986649c8",
              "group_id": null,
              "semester": 5,
              "shift_id": "8c3cc2b5-c4a6-4eb9-bc68-6bb96e4e4ae0",
              "class_name": "TY - Information Technology",
              "group_name": null,
              "shift_name": "Second Shift",
              "shift_wide": true,
              "subject_id": "6c0e7bc2-895d-4276-9259-c79167c8bbb6",
              "offering_id": "e4a75551-312e-41bf-99c8-d04524c0555e",
              "is_practical": true,
              "subject_code": "CO23604",
              "subject_name": "Mobile Application Development",
              "academic_year": "2026-27"
            },
            {
              "class_id": "d1a710cb-c524-4744-9d31-d1d3986649c8",
              "group_id": null,
              "semester": 5,
              "shift_id": "8c3cc2b5-c4a6-4eb9-bc68-6bb96e4e4ae0",
              "class_name": "TY - Information Technology",
              "group_name": null,
              "shift_name": "Second Shift",
              "shift_wide": true,
              "subject_id": "1789a1e4-e682-4fc3-9edd-54cff7107d59",
              "offering_id": "ad65076f-9a9d-4e21-8519-2f2cd5dbeea4",
              "is_practical": false,
              "subject_code": "IT23113",
              "subject_name": "MOOC Course",
              "academic_year": "2026-27"
            }
          ],
          "success": true,
          "scope_count": 2,
          "is_shift_scoped": true,
          "can_start_attendance": true,
          "can_correct_attendance": true
        }
    """.trimIndent()

    // -----------------------------------------------------------------------
    // Captured from public.get_session_live_status(): one student self-joined,
    // one student flipped to ABSENT by cr_manual_override_attendance.
    // -----------------------------------------------------------------------
    private val livePayloadWithAbsent = """
        {
          "success": true,
          "session_id": "52f39f44-77f9-4428-bfc8-f77c4a9d6873",
          "session_code": "476385",
          "status": "active",
          "timer_seconds_left": 35,
          "override_seconds_left": 600,
          "override_window_open": true,
          "total_students": 70,
          "present_count": 1,
          "attendees": [
            {
              "student_id": "9ced9ce4-f1ae-434b-b8df-bf95754c9403",
              "roll_number": "1",
              "full_name": "SAYED AYESHA ZAFER ALI",
              "status": "present",
              "marked_at": "2026-09-30T07:14:45.448041+00:00",
              "distance_meters": 0.0,
              "is_override": false
            },
            {
              "student_id": "b313cd24-ace9-44ff-9078-eafc6d6b56e9",
              "roll_number": "2",
              "full_name": "QURESHI ABU ALL FATHA ABUZAFAR",
              "status": "absent",
              "marked_at": "2026-09-30T07:15:02.448041+00:00",
              "distance_meters": null,
              "is_override": true
            }
          ]
        }
    """.trimIndent()

    // -----------------------------------------------------------------------
    // Captured from public.get_session_student_roster(). Every student in the
    // class appears here regardless of whether they have a record.
    // -----------------------------------------------------------------------
    private val rosterPayload = """
        {
          "success": true,
          "session_id": "52f39f44-77f9-4428-bfc8-f77c4a9d6873",
          "session_code": "476385",
          "roster": [
            {
              "student_id": "9ced9ce4-f1ae-434b-b8df-bf95754c9403",
              "roll_number": "1",
              "full_name": "SAYED AYESHA ZAFER ALI",
              "enrollment_no": "SD25IF001",
              "is_present": true,
              "marked_at": "2026-09-30T07:14:45.448041+00:00",
              "distance_meters": 0.0,
              "override_reason": null
            },
            {
              "student_id": "a5dd8747-49f9-4eae-a622-9ae2e2365ad9",
              "roll_number": "10",
              "full_name": "SAYED AMAAN MOHAMMED",
              "enrollment_no": "SE24IF002",
              "is_present": false,
              "marked_at": null,
              "distance_meters": null,
              "override_reason": null
            },
            {
              "student_id": "b313cd24-ace9-44ff-9078-eafc6d6b56e9",
              "roll_number": "2",
              "full_name": "QURESHI ABU ALL FATHA ABUZAFAR",
              "enrollment_no": "SD25IF003",
              "is_present": false,
              "marked_at": "2026-09-30T07:15:02.448041+00:00",
              "distance_meters": null,
              "override_reason": "Medical leave"
            }
          ]
        }
    """.trimIndent()

    // -----------------------------------------------------------------------
    // Failure payloads. Every one of these arrives as HTTP 200 with
    // success=false; none is a transport error.
    // -----------------------------------------------------------------------
    private val windowOpenPayload =
        """{"code":"WINDOW_OPEN","message":"The 10-minute correction window is still open; corrections are still allowed.","success":false}"""

    private val unauthorizedPayload =
        """{"code":"UNAUTHORIZED","message":"You do not have an attendance scope for this class, shift and subject.","success":false}"""

    private val studentNotFoundPayload =
        """{"code":"STUDENT_NOT_FOUND","message":"Student not found in this class or shift.","success":false}"""

    private val alreadyClosedPayload =
        """{"success":true,"code":"ALREADY_CLOSED","session_id":"52f39f44-77f9-4428-bfc8-f77c4a9d6873","status":"finalized","message":"Session already closed"}"""

    // -----------------------------------------------------------------------
    // Decode contracts
    // -----------------------------------------------------------------------

    @Test
    fun scopesPayloadDecodesUnderStrictDefaults() {
        val decoded = json.decodeFromString<ScopesResponse>(scopesPayload)

        assertTrue(decoded.success)
        assertEquals("cr", decoded.role)
        assertTrue(decoded.isShiftScoped)
        assertTrue(decoded.canStartAttendance)
        assertTrue(decoded.canCorrectAttendance)
        assertEquals(2, decoded.scopes.size)

        val first = decoded.scopes.first()
        assertEquals("CO23604", first.subjectCode)
        assertEquals("Mobile Application Development", first.subjectName)
        assertEquals(5, first.semester)
        assertEquals("2026-27", first.academicYear)
        assertTrue(first.shiftWide)
        assertTrue(first.isPractical)
        assertTrue(first.groupId == null)
        assertTrue(first.groupName == null)
    }

    @Test
    fun livePayloadDecodesUnderStrictDefaults() {
        val decoded = json.decodeFromString<LiveStateResponse>(livePayloadWithAbsent)

        assertTrue(decoded.success)
        assertEquals("active", decoded.status)
        assertEquals(35, decoded.timerSecondsLeft)
        assertEquals(600, decoded.overrideSecondsLeft)
        assertEquals(70, decoded.totalStudents)
        assertEquals(1, decoded.presentCount)
        assertEquals(2, decoded.attendees.size)
    }

    @Test
    fun rosterPayloadDecodesUnderStrictDefaults() {
        val decoded = json.decodeFromString<RosterResponse>(rosterPayload)

        assertTrue(decoded.success)
        assertEquals(3, decoded.roster.size)
        assertTrue(decoded.roster[0].isPresent)
        assertFalse(decoded.roster[1].isPresent)
        assertEquals("SD25IF001", decoded.roster[0].enrollmentNumber)
        assertEquals("Medical leave", decoded.roster[2].overrideReason)
    }

    // -----------------------------------------------------------------------
    // Semantics that the Phase 2 screens must not get wrong.
    // -----------------------------------------------------------------------

    @Test
    fun serverScopeCountMatchesScopeArray() {
        val decoded = json.decodeFromString<ScopesResponse>(scopesPayload)
        assertEquals(decoded.scopes.size, decoded.scopeCount)
    }

    @Test
    fun serverOverrideWindowFlagMatchesSecondsLeft() {
        // The server sends both. The domain model derives the flag from the
        // seconds so it cannot disagree with itself; check the derivation
        // against what the server actually reported.
        val decoded = json.decodeFromString<LiveStateResponse>(livePayloadWithAbsent)

        val state = com.example.mygpmadmin.data.model.LiveSessionState(
            sessionId = decoded.sessionId.orEmpty(),
            sessionCode = decoded.sessionCode.orEmpty(),
            status = SessionStatus.fromDatabaseValue(decoded.status),
            timerSecondsLeft = decoded.timerSecondsLeft ?: 0,
            overrideSecondsLeft = decoded.overrideSecondsLeft ?: 0,
            totalStudents = decoded.totalStudents ?: 0,
            presentCount = decoded.presentCount ?: 0,
            attendees = emptyList()
        )

        assertEquals(decoded.overrideWindowOpen, state.overrideWindowOpen)
        assertTrue(state.overrideWindowOpen)
    }

    @Test
    fun attendeeCountIsNotPresentCount() {
        val decoded = json.decodeFromString<LiveStateResponse>(livePayloadWithAbsent)

        // Two students hold a record, but only one is present. A screen that
        // renders "attendees.size" as attendance will over-report by one.
        assertEquals(2, decoded.attendees.size)
        assertEquals(1, decoded.presentCount)
        assertEquals(
            1,
            decoded.attendees.count { it.status == "present" }
        )
    }

    @Test
    fun attendeesExcludeStudentsWhoNeverMarked() {
        val live = json.decodeFromString<LiveStateResponse>(livePayloadWithAbsent)
        val roster = json.decodeFromString<RosterResponse>(rosterPayload)

        // The polling payload only carries students that hold a record; the
        // full class comes from get_session_student_roster. A live list built
        // from `attendees` alone silently drops the rest of the class.
        assertEquals(2, live.attendees.size)
        assertEquals(3, roster.roster.size)
        assertEquals(70, live.totalStudents)
    }

    @Test
    fun absentStudentIsStillListedWithAResult() {
        val decoded = json.decodeFromString<LiveStateResponse>(livePayloadWithAbsent)

        val absent = decoded.attendees.first { it.status == "absent" }
        assertEquals("2", absent.rollNumber)
        assertTrue(absent.isOverride)
        assertEquals(null, absent.distanceMeters)
    }

    @Test
    fun failurePayloadsCarryMachineReadableCodes() {
        val windowOpen = json.decodeFromString<MutationResponse>(windowOpenPayload)
        assertFalse(windowOpen.success)
        assertEquals(AttendanceCode.WINDOW_OPEN, windowOpen.code)

        val unauthorized = json.decodeFromString<MutationResponse>(unauthorizedPayload)
        assertEquals(AttendanceCode.UNAUTHORIZED, unauthorized.code)

        val notFound = json.decodeFromString<MutationResponse>(studentNotFoundPayload)
        assertEquals(AttendanceCode.STUDENT_NOT_FOUND, notFound.code)

        // "Already closed" reports success=true AND a code, so callers must not
        // assume code presence implies failure.
        val alreadyClosed = json.decodeFromString<MutationResponse>(alreadyClosedPayload)
        assertTrue(alreadyClosed.success)
        assertEquals(AttendanceCode.ALREADY_CLOSED, alreadyClosed.code)
    }

    // -----------------------------------------------------------------------
    // Enum fallbacks
    // -----------------------------------------------------------------------

    @Test
    fun unknownStatusValuesFallBackInsteadOfThrowing() {
        assertEquals(SessionStatus.ACTIVE, SessionStatus.fromDatabaseValue("active"))
        assertEquals(SessionStatus.FINALIZED, SessionStatus.fromDatabaseValue("FINALIZED"))
        assertEquals(SessionStatus.UNKNOWN, SessionStatus.fromDatabaseValue(null))
        assertEquals(SessionStatus.UNKNOWN, SessionStatus.fromDatabaseValue("something_new"))

        assertEquals(AttendanceMarkStatus.PRESENT, AttendanceMarkStatus.fromDatabaseValue("present"))
        assertEquals(AttendanceMarkStatus.LATE, AttendanceMarkStatus.fromDatabaseValue("late"))
        assertEquals(AttendanceMarkStatus.UNKNOWN, AttendanceMarkStatus.fromDatabaseValue(null))
        assertEquals(AttendanceMarkStatus.UNKNOWN, AttendanceMarkStatus.fromDatabaseValue("sick"))
    }

    @Test
    fun unknownKeyIsRejectedUnderStrictDefaults() {
        // Guards the premise of this test class: if kotlinx ever starts
        // ignoring unknown keys by default, the drift tests above stop
        // detecting anything.
        // p_session_id is present and valid, so the only reason this can fail
        // is the unknown key.
        val payload = """{"p_session_id":"52f39f44-77f9-4428-bfc8-f77c4a9d6873","not_a_real_key":1}"""
        assertThrows(SerializationException::class.java) {
            json.decodeFromString<SessionIdParams>(payload)
        }
    }
}
