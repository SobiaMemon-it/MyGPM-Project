package com.example.studentappgpm.data.mock

import com.example.studentappgpm.data.model.AuthResponse
import com.example.studentappgpm.data.model.AuthSession
import com.example.studentappgpm.data.model.LoginRequest
import com.example.studentappgpm.data.model.Profile
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.AuthRepository
import kotlinx.coroutines.delay

/**
 * Mock Auth Repository providing simulated authentication for MyGPM frontend.
 *
 * Accepted mock credentials:
 *   User ID:  FS24IF005
 *   Password: student123
 *
 * This implementation will be replaced by a real Supabase Auth repository
 * when the backend is connected. The AuthRepository interface remains the
 * same, so no UI changes will be required.
 */
class MockAuthRepository : AuthRepository {

    companion object {
        private const val MOCK_USER_ID = "FS24IF005"
        private const val MOCK_PASSWORD = "student123"
    }

    private var activeSession: AuthSession? = null

    override suspend fun login(request: LoginRequest): ResourceResult<AuthResponse> {
        // Simulate network latency for realistic loading-state testing
        delay(1200)

        val trimmedUser = request.enrollmentNumber.trim()
        val trimmedPass = request.password.trim()

        // Validation — empty fields
        if (trimmedUser.isEmpty() || trimmedPass.isEmpty()) {
            return ResourceResult.Error("Please enter both User ID and Password")
        }

        // Credential check
        if (trimmedUser != MOCK_USER_ID || trimmedPass != MOCK_PASSWORD) {
            return ResourceResult.Error("Invalid User ID or password")
        }

        // Build a mock profile adhering to API Contract v3.0 profiles table
        val mockProfile = Profile(
            id = "usr_gpm_it_101",
            role = "student",
            fullName = "Aarav Sharma",
            enrollmentNumber = trimmedUser,
            departmentId = "dept_it_01",
            createdAt = "2024-07-15T09:00:00Z",
            updatedAt = "2024-07-15T09:00:00Z"
        )

        val response = AuthResponse(
            session = "mock_jwt_session_token_gpm_${System.currentTimeMillis()}",
            userId = mockProfile.id,
            role = mockProfile.role,
            profile = mockProfile
        )

        activeSession = AuthSession(
            token = response.session,
            userProfile = mockProfile
        )

        return ResourceResult.Success(response)
    }

    override fun getCurrentSession(): AuthSession? = activeSession

    override suspend fun logout(): ResourceResult<Unit> {
        delay(300)
        activeSession = null
        return ResourceResult.Success(Unit)
    }
}
