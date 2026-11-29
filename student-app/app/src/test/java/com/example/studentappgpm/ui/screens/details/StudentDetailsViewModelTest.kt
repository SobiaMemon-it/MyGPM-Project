package com.example.studentappgpm.ui.screens.details

import com.example.studentapp2.MainDispatcherRule
import com.example.studentapp2.data.model.AcademicOption
import com.example.studentapp2.data.model.StudentProfileInput
import com.example.studentapp2.data.model.StudentProfileSetup
import com.example.studentapp2.data.repository.StudentProfileCompletionResult
import com.example.studentapp2.data.repository.StudentSessionRepository
import com.example.studentapp2.data.repository.StudentSessionResult
import com.example.studentapp2.data.repository.StudentSignUpResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class StudentDetailsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun submitSendsSelectedAcademicOptionIdsToProfileCompletionRpc() = runTest {
        val option = academicOption()
        val repository = FakeStudentSessionRepository(
            completionResult = StudentProfileCompletionResult.Complete(
                email = "student@gmail.com",
                context = studentContext()
            )
        )
        val viewModel = StudentDetailsViewModel(repository, profileSetup(option))
        var completed = false

        viewModel.onNameChanged("Student One")
        viewModel.onDepartmentSelected("Computer Engineering (CO)")
        viewModel.onYearSelected("Semester 3")
        viewModel.onTermSelected("2026-27")
        viewModel.onShiftSelected("First")
        viewModel.submitStudentDetails(onSuccess = { completed = true })
        advanceUntilIdle()

        assertEquals("Student One", repository.lastInput?.fullName)
        assertEquals(option.departmentId, repository.lastInput?.departmentId)
        assertEquals(option.semester, repository.lastInput?.semester)
        assertEquals(option.academicYear, repository.lastInput?.academicYear)
        assertEquals(option.shiftId, repository.lastInput?.shiftId)
        assertEquals(true, completed)
    }

    private fun academicOption() = AcademicOption(
        departmentId = UUID.fromString("10000000-0000-0000-0000-000000000001"),
        departmentCode = "CO",
        departmentName = "Computer Engineering",
        semester = 3,
        academicYear = "2026-27",
        shiftId = UUID.fromString("30000000-0000-0000-0000-000000000001"),
        shiftName = "First"
    )

    private fun profileSetup(option: AcademicOption) = StudentProfileSetup(
        email = "student@gmail.com",
        enrollmentNumber = "SS24IF002",
        academicOptions = listOf(option)
    )

    private fun studentContext() = com.example.studentapp2.data.model.StudentContext(
        user = com.example.studentapp2.data.model.AuthenticatedUser(
            authUserId = UUID.fromString("00000000-0000-0000-0000-000000000001"),
            profileId = UUID.fromString("00000000-0000-0000-0000-000000000001"),
            role = com.example.studentapp2.data.model.UserRole.STUDENT,
            fullName = "Student One",
            enrollmentNumber = "SS24IF002",
            department = com.example.studentapp2.data.model.DepartmentContext(
                UUID.fromString("10000000-0000-0000-0000-000000000001"), "CO", "Computer Engineering"
            )
        ),
        studentId = UUID.fromString("40000000-0000-0000-0000-000000000001"),
        status = "active",
        academics = com.example.studentapp2.data.model.AcademicContext(
            UUID.fromString("20000000-0000-0000-0000-000000000001"), 3, "2026-27"
        ),
        shift = com.example.studentapp2.data.model.ShiftContext(
            UUID.fromString("30000000-0000-0000-0000-000000000001"), "First"
        )
    )
}

private class FakeStudentSessionRepository(
    private val completionResult: StudentProfileCompletionResult
) : StudentSessionRepository {
    var lastInput: StudentProfileInput? = null

    override suspend fun signIn(email: String, password: String) = StudentSessionResult.NoSession
    override suspend fun signUp(enrollmentNumber: String, email: String, password: String) =
        StudentSignUpResult.UnexpectedError
    override suspend fun restoreSession() = StudentSessionResult.NoSession
    override suspend fun completeStudentProfile(input: StudentProfileInput): StudentProfileCompletionResult {
        lastInput = input
        return completionResult
    }
    override suspend fun signOut(): Result<Unit> = Result.success(Unit)
}