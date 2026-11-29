package com.example.studentappgpm.ui.screens.login

import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.StudentProfileInput
import com.example.studentapp2.data.model.StudentProfileSetup
import com.example.studentapp2.data.repository.StudentProfileCompletionResult
import com.example.studentapp2.data.repository.StudentSessionRepository
import com.example.studentapp2.data.repository.StudentSessionResult
import com.example.studentapp2.data.repository.StudentSignUpResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

/**
 * Guards the behaviour the redesigned login screen had to keep. The screen itself is
 * declarative, so these assert the contract it binds to rather than any pixel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginScreenBehaviourTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeRepository(
        var signInResult: StudentSessionResult = StudentSessionResult.SessionExpired
    ) : StudentSessionRepository {
        var signInCalls = 0
        var lastEmail: String? = null
        var lastPassword: String? = null

        override suspend fun signIn(email: String, password: String): StudentSessionResult {
            signInCalls++
            lastEmail = email
            lastPassword = password
            return signInResult
        }

        override suspend fun signUp(
            enrollmentNumber: String,
            email: String,
            password: String
        ): StudentSignUpResult = StudentSignUpResult.ConfigurationMissing

        override suspend fun restoreSession(): StudentSessionResult = StudentSessionResult.NoSession

        override suspend fun completeStudentProfile(
            input: StudentProfileInput
        ): StudentProfileCompletionResult = StudentProfileCompletionResult.NetworkError

        override suspend fun signOut(): Result<Unit> = Result.success(Unit)
    }

    private fun context() = StudentContext(
        user = com.example.studentapp2.data.model.AuthenticatedUser(
            authUserId = UUID.randomUUID(),
            profileId = UUID.randomUUID(),
            role = com.example.studentapp2.data.model.UserRole.STUDENT,
            fullName = "SAYED AYESHA ZAFER ALI",
            firstName = "AYESHA",
            enrollmentNumber = "SD25IF1",
            department = com.example.studentapp2.data.model.DepartmentContext(
                UUID.randomUUID(), "IT", "Information Technology"
            )
        ),
        studentId = UUID.randomUUID(),
        status = "active",
        academics = com.example.studentapp2.data.model.AcademicContext(
            UUID.randomUUID(), 5, "226-27"
        ),
        shift = com.example.studentapp2.data.model.ShiftContext(UUID.randomUUID(), "Second Shift")
    )

    @Test
    fun anEmptyFormIsRejectedWithoutCallingTheRepository() = runTest(dispatcher) {
        val repository = FakeRepository()
        val viewModel = LoginViewModel(repository)

        viewModel.login({}, {})

        advanceUntilIdle()

        // The redesigned screen wires the same button to the same call, so this is the
        // guard against that binding drifting.
        assertEquals(0, repository.signInCalls)
        assertNotNull(viewModel.uiState.value.userIdError)
        assertNotNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun aValidFormSignsInAndReportsTheContext() = runTest(dispatcher) {
        val repository = FakeRepository(
            signInResult = StudentSessionResult.Authenticated("sd25if1@gpm.ac.in", context())
        )
        val viewModel = LoginViewModel(repository)
        viewModel.onUserIdChanged("SD25IF1")
        viewModel.onPasswordChanged("Student@123")

        var received: StudentContext? = null
        viewModel.login(onAuthenticated = { received = it }, onProfileSetupRequired = {})
        advanceUntilIdle()

        assertEquals(1, repository.signInCalls)
        assertNotNull(received)
        assertNull(viewModel.uiState.value.userIdError)
        assertNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun typingClearsAStaleFieldError() = runTest(dispatcher) {
        val viewModel = LoginViewModel(FakeRepository())
        viewModel.login({}, {})
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.userIdError)

        viewModel.onUserIdChanged("SD")

        assertNull(viewModel.uiState.value.userIdError)
    }

    @Test
    fun aFailedSignInSurfacesTheReasonAndClearsLoading() = runTest(dispatcher) {
        val viewModel = LoginViewModel(
            FakeRepository(signInResult = StudentSessionResult.InvalidCredentials)
        )
        viewModel.onUserIdChanged("SD25IF1")
        viewModel.onPasswordChanged("wrong")

        viewModel.login({}, {})

        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.generalError)
        assertTrue("Loading must end even on failure", !viewModel.uiState.value.isLoading)
    }

    @Test
    fun aProfileNeedingSetupTakesTheOtherBranch() = runTest(dispatcher) {
        val setup = StudentProfileSetup(
            email = "sd25if1@gpm.ac.in",
            enrollmentNumber = "SD25IF1",
            academicOptions = emptyList()
        )
        val viewModel = LoginViewModel(
            FakeRepository(signInResult = StudentSessionResult.ProfileSetupRequired(setup))
        )
        viewModel.onUserIdChanged("SD25IF1")
        viewModel.onPasswordChanged("Student@123")

        var authenticated = false
        var setupRequired: StudentProfileSetup? = null
        viewModel.login(
            onAuthenticated = { authenticated = true },
            onProfileSetupRequired = { setupRequired = it }
        )
        advanceUntilIdle()

        assertTrue("Must not report authentication", !authenticated)
        assertEquals(setup, setupRequired)
    }
}


