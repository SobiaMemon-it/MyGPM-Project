package com.example.mygpmadmin.ui.theme.screens.login

import com.example.mygpmadmin.data.repository.AuthRepository
import com.example.mygpmadmin.data.repository.StaffRole
import com.example.mygpmadmin.data.repository.StaffSession
import com.example.mygpmadmin.data.repository.StaffSessionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun authenticatedTeacherIsReturnedToNavigation() = runTest {
        val session = StaffSession("id", "teacher@gpm.ac.in", "Teacher", StaffRole.TEACHER)
        val repository = FakeAuthRepository(StaffSessionResult.Authenticated(session))
        val viewModel = LoginViewModel(repository)
        var authenticated: StaffSession? = null

        viewModel.onEmailChanged(" Teacher@GPM.ac.in ")
        viewModel.onPasswordChanged("secret")
        viewModel.login { authenticated = it }
        advanceUntilIdle()

        assertEquals("teacher@gpm.ac.in", repository.lastEmail)
        assertEquals(session, authenticated)
        assertEquals(false, viewModel.uiState.value.isLoading)
    }

    @Test
    fun studentRoleFailureShowsAccessMessage() = runTest {
        val viewModel = LoginViewModel(FakeAuthRepository(StaffSessionResult.UnsupportedRole))
        viewModel.onEmailChanged("student@gpm.ac.in")
        viewModel.onPasswordChanged("secret")

        viewModel.login {}
        advanceUntilIdle()

        assertEquals(
            "Only faculty and authorized CR accounts can use this app.",
            viewModel.uiState.value.generalError
        )
    }
}

private class FakeAuthRepository(
    private val signInResult: StaffSessionResult
) : AuthRepository {
    var lastEmail: String? = null

    override suspend fun signIn(email: String, password: String): StaffSessionResult {
        lastEmail = email
        return signInResult
    }

    override suspend fun restoreSession() = StaffSessionResult.NoSession

    override suspend fun signOut() = Unit
}
