package com.example.studentappgpm.data.repository

import com.example.studentapp2.data.model.AcademicContext
import com.example.studentapp2.data.model.AuthenticatedUser
import com.example.studentapp2.data.model.DepartmentContext
import com.example.studentapp2.data.model.ShiftContext
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.UserRole
import com.example.studentappgpm.data.model.ResourceResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class SupabaseDashboardRepositoryTest {

    private val fakeContext = StudentContext(
        user = AuthenticatedUser(
            authUserId = UUID.fromString("11111111-1111-1111-1111-111111111111"),
            profileId = UUID.fromString("22222222-2222-2222-2222-222222222222"),
            role = UserRole.STUDENT,
            fullName = "Aman Agarwal",
            enrollmentNumber = "AB12CD345",
            department = DepartmentContext(
                UUID.fromString("33333333-3333-3333-3333-333333333333"), "CSE", "Computer Science"
            )
        ),
        studentId = UUID.fromString("44444444-4444-4444-4444-444444444444"),
        status = "active",
        academics = AcademicContext(UUID.fromString("55555555-5555-5555-5555-555555555555"), 3, "2026-27"),
        shift = ShiftContext(UUID.fromString("66666666-6666-6666-6666-666666666666"), "Morning")
    )

    @Test
    fun `dashboard data uses authenticated student name and greeting`() = runTest {
        val repository = SupabaseDashboardRepository(
            contextProvider = { fakeContext },
            clientProvider = { null }
        )

        val result = repository.getDashboardData()
        assertTrue(result is ResourceResult.Success)
        val data = (result as ResourceResult.Success).data
        assertEquals("Aman Agarwal", data.headerInfo.studentName)
        assertTrue(data.headerInfo.greeting.contains("Aman") || data.headerInfo.greeting.contains("Student"))
    }

    @Test
    fun `dashboard data returns error when student context is missing`() = runTest {
        val repository = SupabaseDashboardRepository(
            contextProvider = { null },
            clientProvider = { null }
        )

        val result = repository.getDashboardData()
        assertTrue(result is ResourceResult.Error)
    }

    @Test
    fun `greeting uses the given name, not the surname`() {
        // Regression: the roster stores names surname-first, so greeting on the first
        // word of full_name greeted "AGRAWAL AMAN RAJESH" as "AGRAWAL".
        assertEquals("AMAN", resolveGreetingName("AMAN", "AGRAWAL AMAN RAJESH"))
        assertEquals("AYESHA", resolveGreetingName("AYESHA", "SAYED AYESHA ZAFER ALI"))
        assertEquals("Aarav", resolveGreetingName("Aarav", "Aarav Patel"))
    }

    @Test
    fun `greeting falls back to the full name when first name is absent`() {
        // Rows written before the column existed must still greet with something.
        assertEquals("AGRAWAL", resolveGreetingName(null, "AGRAWAL AMAN RAJESH"))
        assertEquals("Aarav", resolveGreetingName("  ", "Aarav Patel"))
        assertEquals("Student", resolveGreetingName(null, "   "))
        assertEquals("Student", resolveGreetingName(null, ""))
    }

    @Test
    fun `greeting trims surrounding whitespace on the given name`() {
        assertEquals("AMAN", resolveGreetingName("  AMAN  ", "AGRAWAL AMAN RAJESH"))
    }
}
