package com.example.studentappgpm.data.repository

import com.example.studentapp2.data.model.AcademicContext
import com.example.studentapp2.data.model.AuthenticatedUser
import com.example.studentapp2.data.model.DepartmentContext
import com.example.studentapp2.data.model.ShiftContext
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.UserRole
import com.example.studentappgpm.data.model.AttendanceStatus
import com.example.studentappgpm.data.model.ResourceResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class SupabaseAttendanceRepositoryTest {

    private val fakeContext = StudentContext(
        user = AuthenticatedUser(
            authUserId = UUID.fromString("11111111-1111-1111-1111-111111111111"),
            profileId = UUID.fromString("22222222-2222-2222-2222-222222222222"),
            role = UserRole.STUDENT,
            fullName = "Aman Agarwal",
            enrollmentNumber = "AB12CD345",
            department = DepartmentContext(
                UUID.fromString("33333333-3333-3333-3333-333333333333"), "IF", "Information Technology"
            )
        ),
        studentId = UUID.fromString("44444444-4444-4444-4444-444444444444"),
        status = "active",
        academics = AcademicContext(UUID.fromString("55555555-5555-5555-5555-555555555555"), 5, "2026-27"),
        shift = ShiftContext(UUID.fromString("66666666-6666-6666-6666-666666666666"), "First Shift")
    )

    @Test
    fun `returns error when client is null`() = runTest {
        val repository = SupabaseAttendanceRepository(
            contextProvider = { fakeContext },
            clientProvider = { null }
        )

        val result = repository.getAttendanceData()
        assertTrue(result is ResourceResult.Error)
        assertEquals("Supabase client is not available", (result as ResourceResult.Error).message)
    }

    @Test
    fun `markAttendance returns error when client is null`() = runTest {
        val repository = SupabaseAttendanceRepository(
            contextProvider = { fakeContext },
            clientProvider = { null }
        )

        val result = repository.markAttendance("GPM101", 19.0760, 72.8777, 10.0)
        assertTrue(result is ResourceResult.Error)
        assertEquals("Supabase client is not available", (result as ResourceResult.Error).message)
    }
}
