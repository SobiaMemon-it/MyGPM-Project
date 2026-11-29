package com.example.studentapp2.data.cache

import com.example.studentapp2.data.model.AcademicContext
import com.example.studentapp2.data.model.AuthenticatedUser
import com.example.studentapp2.data.model.DepartmentContext
import com.example.studentapp2.data.model.ShiftContext
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

/**
 * The cache is a hand-written Properties codec, so a field added to [AuthenticatedUser]
 * is silently dropped unless it is listed here. That is how profiles.first_name reached
 * the repository but never the dashboard, which greets from the cached context.
 */
class StudentContextCacheCodecTest {

    private val authUserId = UUID.fromString("11111111-1111-4111-8111-111111111111")
    private val profileId = UUID.fromString("22222222-2222-4222-8222-222222222222")

    private fun contextWith(firstName: String?) = StudentContext(
        user = AuthenticatedUser(
            authUserId = authUserId,
            profileId = profileId,
            role = UserRole.STUDENT,
            fullName = "SAYED AYESHA ZAFER ALI",
            firstName = firstName,
            enrollmentNumber = "SD25IF001",
            department = DepartmentContext(
                departmentId = UUID.fromString("33333333-3333-4333-8333-333333333333"),
                departmentCode = "IT",
                departmentName = "Information Technology"
            )
        ),
        studentId = UUID.fromString("44444444-4444-4444-8444-444444444444"),
        status = "active",
        academics = AcademicContext(
            academicScopeId = UUID.fromString("55555555-5555-4555-8555-555555555555"),
            semester = 5,
            academicYear = "2026-27"
        ),
        shift = ShiftContext(
            shiftId = UUID.fromString("66666666-6666-4666-8666-666666666666"),
            shiftName = "Second Shift"
        )
    )

    @Test
    fun firstNameSurvivesTheRoundTrip() {
        val decoded = StudentContextCacheCodec.decode(
            StudentContextCacheCodec.encode(contextWith("AYESHA"))
        )

        assertNotNull(decoded)
        assertEquals("AYESHA", decoded!!.user.firstName)
    }

    @Test
    fun theRestOfTheContextStillRoundTrips() {
        val original = contextWith("AYESHA")
        val decoded = StudentContextCacheCodec.decode(
            StudentContextCacheCodec.encode(original)
        )!!

        assertEquals(original.user.fullName, decoded.user.fullName)
        assertEquals(original.user.enrollmentNumber, decoded.user.enrollmentNumber)
        assertEquals(original.user.authUserId, decoded.user.authUserId)
        assertEquals(original.studentId, decoded.studentId)
        assertEquals(original.shift.shiftName, decoded.shift.shiftName)
        assertEquals(original.academics.semester, decoded.academics.semester)
    }

    @Test
    fun aPayloadWrittenBeforeFirstNameExistedStillDecodes() {
        // A student who signed in on the older build has a cached payload with no
        // firstName. Requiring the key would fail the whole decode and sign them out, so
        // its absence has to stay valid and simply leave the greeting on its fallback.
        val payload = StudentContextCacheCodec.encode(contextWith("AYESHA"))
            .lines()
            .filterNot { it.startsWith("firstName") }
            .joinToString("\n")

        val decoded = StudentContextCacheCodec.decode(payload)

        assertNotNull(decoded)
        assertNull(decoded!!.user.firstName)
        assertEquals("SAYED AYESHA ZAFER ALI", decoded.user.fullName)
    }

    @Test
    fun aContextWithNoFirstNameStillRoundTrips() {
        val decoded = StudentContextCacheCodec.decode(
            StudentContextCacheCodec.encode(contextWith(null))
        )

        assertNotNull(decoded)
        assertNull(decoded!!.user.firstName)
    }
}
