package com.example.studentapp2.data.repository

import com.example.studentapp2.data.remote.SupabaseProvider
import io.github.jan.supabase.SupabaseClient

object StudentRepositoryFactory {
    fun create(): StudentSessionRepository {
        val client = createClientOrNull()
        return if (client == null) {
            UnconfiguredStudentSessionRepository()
        } else {
            SupabaseStudentSessionRepository(client)
        }
    }

    fun createClientOrNull(): SupabaseClient? = SupabaseProvider.createClientOrNull()
}

private class UnconfiguredStudentSessionRepository : StudentSessionRepository {
    override suspend fun signIn(email: String, password: String) =
        StudentSessionResult.ConfigurationMissing

    override suspend fun signUp(enrollmentNumber: String, email: String, password: String) =
        StudentSignUpResult.ConfigurationMissing

    override suspend fun restoreSession() = StudentSessionResult.ConfigurationMissing

    override suspend fun completeStudentProfile(input: com.example.studentapp2.data.model.StudentProfileInput) =
        StudentProfileCompletionResult.UnexpectedError

    override suspend fun signOut(): Result<Unit> = Result.success(Unit)
}
