package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.AuthResponse
import com.example.studentappgpm.data.model.AuthSession
import com.example.studentappgpm.data.model.LoginRequest
import com.example.studentappgpm.data.model.ResourceResult

/**
 * Authentication repository interface.
 * Abstracts /auth/login, /auth/me, and /auth/logout operations.
 */
interface AuthRepository {
    suspend fun login(request: LoginRequest): ResourceResult<AuthResponse>
    fun getCurrentSession(): AuthSession?
    suspend fun logout(): ResourceResult<Unit>
}
