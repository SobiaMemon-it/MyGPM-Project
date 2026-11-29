package com.example.mygpmadmin.ui.theme.screens

import com.example.mygpmadmin.data.repository.AuthRepository
import com.example.mygpmadmin.data.repository.StaffRole
import com.example.mygpmadmin.data.repository.StaffSession
import com.example.mygpmadmin.data.repository.StaffSessionResult
import com.example.mygpmadmin.ui.theme.screens.login.LoginViewModel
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
 * Guards the behaviour the redesigned staff login had to keep. The screen is declarative, so
 * these assert the contract it binds to rather than any pixel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StaffLoginScreenBehaviourTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeAuth {
        var calls = 0
        var lastEmail: String? = null
        var lastPassword: String? = null
        var result: StaffSessionResult = StaffSessionResult.Authenticated(
            StaffSession(
                profileId = UUID.randomUUID().toString(),
                email = "rahul.desai@gpm.ac.in",
                fullName = "Rahul Desai",
                role = StaffRole.TEACHER
            )
        )
    }

    private fun viewModel(auth: FakeAuth) = LoginViewModel(
        object : AuthRepository {
            override suspend fun signIn(email: String, password: String): StaffSessionResult {
                auth.calls++
                auth.lastEmail = email
                auth.lastPassword = password
                return auth.result
            }

            override suspend fun restoreSession(): StaffSessionResult =
                StaffSessionResult.NoSession

            override suspend fun signOut() = Unit
        }
    )

    @Test
    fun anEmptyFormIsRejectedWithoutCallingAuth() = runTest(dispatcher) {
        val auth = FakeAuth()
        val viewModel = viewModel(auth)

        viewModel.login {}

        assertEquals(0, auth.calls)
        assertNotNull(viewModel.uiState.value.emailError)
        assertNotNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun aValidFormSignsInAndReportsTheSession() = runTest(dispatcher) {
        val auth = FakeAuth()
        val viewModel = viewModel(auth)
        viewModel.onEmailChanged("rahul.desai@gpm.ac.in")
        viewModel.onPasswordChanged("Staff@123")

        var received: StaffSession? = null
        viewModel.login { received = it }
        advanceUntilIdle()

        assertEquals(1, auth.calls)
        assertEquals("rahul.desai@gpm.ac.in", auth.lastEmail)
        assertNotNull(received)
        assertEquals("Rahul Desai", received?.fullName)
        assertNull(viewModel.uiState.value.emailError)
        assertNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun typingClearsAStaleEmailError() = runTest(dispatcher) {
        val viewModel = viewModel(FakeAuth())
        viewModel.login {}
        assertNotNull(viewModel.uiState.value.emailError)

        viewModel.onEmailChanged("rahul")

        assertNull(viewModel.uiState.value.emailError)
    }

    @Test
    fun aRejectedSignInSurfacesTheReasonAndClearsLoading() = runTest(dispatcher) {
        val auth = FakeAuth()
        auth.result = StaffSessionResult.InvalidCredentials
        val viewModel = viewModel(auth)
        viewModel.onEmailChanged("rahul.desai@gpm.ac.in")
        viewModel.onPasswordChanged("wrong")

        viewModel.login {}
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.generalError)
        assertTrue("Loading must end even on failure", !viewModel.uiState.value.isLoading)
    }

    @Test
    fun theFieldIsValidatedAsAnEmailNotAnEnrollmentNumber() = runTest(dispatcher) {
        // The redesigned screen labels the field "Email address" because a staff session is
        // keyed on email. A college enrollment number must not be accepted here.
        val auth = FakeAuth()
        val viewModel = viewModel(auth)
        viewModel.onEmailChanged("SS24IF002")
        viewModel.onPasswordChanged("Staff@123")

        viewModel.login {}
        advanceUntilIdle()

        assertEquals("A student enrollment number is not a staff email", 0, auth.calls)
        assertNotNull(viewModel.uiState.value.emailError)
    }
}
