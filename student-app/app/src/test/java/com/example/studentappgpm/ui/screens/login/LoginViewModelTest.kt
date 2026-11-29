package com.example.studentappgpm.ui.screens.login

import com.example.studentapp2.data.model.AcademicContext
import com.example.studentapp2.data.model.AuthenticatedUser
import com.example.studentapp2.data.model.DepartmentContext
import com.example.studentapp2.data.model.ShiftContext
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.StudentProfileInput
import com.example.studentapp2.data.repository.StudentProfileCompletionResult
import com.example.studentapp2.data.repository.StudentSessionRepository
import com.example.studentapp2.data.repository.StudentSessionResult
import com.example.studentapp2.data.repository.StudentSignUpResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    @get:Rule
    val mainDispatcherRule = com.example.studentapp2.MainDispatcherRule()

    @Test
    fun completedStudentIsDeniedAccess() = runTest {
        val repository = FakeStudentSessionRepository(
            signInResult = StudentSessionResult.StudentAccessInactive("completed")
        )
        val viewModel = LoginViewModel(repository)

        viewModel.onUserIdChanged("SS24IF002")
        viewModel.onPasswordChanged("123456")
        viewModel.login(onAuthenticated = {}, onProfileSetupRequired = {})
        advanceUntilIdle()

        assertEquals("Your course is completed. Student app access has ended.", viewModel.uiState.value.generalError)
    }

    @Test
    fun loginConvertsEnrollmentNumberToInternalEmailAndRoutesAuthenticatedStudentToDashboard() = runTest {
        val repository = FakeStudentSessionRepository(
            signInResult = StudentSessionResult.Authenticated("ss24if002@gpm.ac.in", studentContext())
        )
        val viewModel = LoginViewModel(repository)
        var authenticated: StudentContext? = null

        viewModel.onUserIdChanged(" SS24IF2 ")
        viewModel.onPasswordChanged("password")
        viewModel.login(onAuthenticated = { authenticated = it }, onProfileSetupRequired = {})
        advanceUntilIdle()

        assertEquals("ss24if002@gpm.ac.in", repository.lastEmail)
        assertEquals(studentContext(), authenticated)
        assertEquals(false, viewModel.uiState.value.isLoading)
    }

    @Test
    fun loginConvertsEnrollmentStyleUserIdToInternalEmail() = runTest {
        val repository = FakeStudentSessionRepository()
        val viewModel = LoginViewModel(repository)

        viewModel.onUserIdChanged("FS24IF005")
        viewModel.onPasswordChanged("password")
        viewModel.login(onAuthenticated = {}, onProfileSetupRequired = {})
        advanceUntilIdle()

        assertEquals("fs24if005@gpm.ac.in", repository.lastEmail)
        assertNull(viewModel.uiState.value.userIdError)
    }

    @Test
    fun restoreSessionRoutesAuthenticatedStudentToDashboard() = runTest {
        val repository = FakeStudentSessionRepository(
            signInResult = StudentSessionResult.NoSession,
            restoreResult = StudentSessionResult.Authenticated("student@gmail.com", studentContext())
        )
        val viewModel = LoginViewModel(repository)
        var authenticated: StudentContext? = null

        viewModel.restoreSession(onAuthenticated = { authenticated = it }, onProfileSetupRequired = {})
        advanceUntilIdle()

        assertEquals(studentContext(), authenticated)
    }

    private fun studentContext(): StudentContext {
        val profileId = UUID.fromString("00000000-0000-0000-0000-000000000001")
        return StudentContext(
            user = AuthenticatedUser(
                authUserId = profileId,
                profileId = profileId,
                role = com.example.studentapp2.data.model.UserRole.STUDENT,
                fullName = "Student One",
                enrollmentNumber = "SS24IF002",
                department = DepartmentContext(
                    UUID.fromString("10000000-0000-0000-0000-000000000001"),
                    "CO",
                    "Computer Engineering"
                )
            ),
            studentId = UUID.fromString("40000000-0000-0000-0000-000000000001"),
            status = "active",
            academics = AcademicContext(
                UUID.fromString("20000000-0000-0000-0000-000000000001"),
                3,
                "2026-27"
            ),
            shift = ShiftContext(
                UUID.fromString("30000000-0000-0000-0000-000000000001"),
                "First"
            )
        )
    }
}

private class FakeStudentSessionRepository(
    private val signInResult: StudentSessionResult = StudentSessionResult.NoSession,
    private val restoreResult: StudentSessionResult = StudentSessionResult.NoSession
) : StudentSessionRepository {
    var lastEmail: String? = null

    override suspend fun signIn(email: String, password: String): StudentSessionResult {
        lastEmail = email
        return signInResult
    }

    override suspend fun signUp(
        enrollmentNumber: String,
        email: String,
        password: String
    ) = StudentSignUpResult.UnexpectedError

    override suspend fun restoreSession() = restoreResult

    override suspend fun completeStudentProfile(input: StudentProfileInput) =
        StudentProfileCompletionResult.UnexpectedError

    override suspend fun signOut(): Result<Unit> = Result.success(Unit)
}