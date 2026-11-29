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
class SessionViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun restoreRoutesAuthenticatedCrToUnifiedStaffDashboard() = runTest {
        val session = StaffSession("id", "cr@gpm.ac.in", "CR", StaffRole.CR)
        val viewModel = SessionViewModel(FakeSessionRepository(StaffSessionResult.Authenticated(session)))
        var destination: String? = null

        viewModel.restore { restored -> destination = restored?.homeRoute }
        advanceUntilIdle()

        assertEquals("staff_dashboard", destination)
        assertEquals(false, viewModel.uiState.value.isLoading)
    }

    @Test
    fun restoreRoutesMissingSessionToLogin() = runTest {
        val viewModel = SessionViewModel(FakeSessionRepository(StaffSessionResult.NoSession))
        var destination: String? = null

        viewModel.restore { result ->
            destination = if (result == null) "login" else result.homeRoute
        }
        advanceUntilIdle()

        assertEquals("login", destination)
    }

    @Test
    fun signOutClearsSessionBeforeReturningToLogin() = runTest {
        val repository = FakeSessionRepository(StaffSessionResult.NoSession)
        val viewModel = SessionViewModel(repository)
        var returnedToLogin = false

        viewModel.signOut { returnedToLogin = true }
        advanceUntilIdle()

        assertEquals(true, repository.signedOut)
        assertEquals(true, returnedToLogin)
    }
}

private class FakeSessionRepository(
    private val restoreResult: StaffSessionResult
) : AuthRepository {
    var signedOut = false

    override suspend fun signIn(email: String, password: String) = StaffSessionResult.NoSession
    override suspend fun restoreSession() = restoreResult
    override suspend fun signOut() {
        signedOut = true
    }
}
