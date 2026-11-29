package com.example.studentappgpm.data.model

/**
 * Authentication request payload matching /auth/login.
 * Uses enrollment number as proposed in MyGPM API Contract v3.0 Section 5.
 */
data class LoginRequest(
    val enrollmentNumber: String,
    val password: String
)

/**
 * Successful authentication response payload from /auth/login.
 * Returns session, user ID, role, and profile as specified in Contract v3.0 Section 5.
 */
data class AuthResponse(
    val session: String,
    val userId: String,
    val role: String,
    val profile: Profile
)

/**
 * Active user session holder.
 */
data class AuthSession(
    val token: String,
    val userProfile: Profile,
    val studentDetails: Student? = null
)

/**
 * Generic result wrapper for frontend state and repository calls.
 */
sealed interface ResourceResult<out T> {
    data class Success<out T>(val data: T) : ResourceResult<T>
    data class Error(val message: String, val code: Int? = null) : ResourceResult<Nothing>
    object Loading : ResourceResult<Nothing>
}
