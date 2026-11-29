package com.example.studentapp2.data.repository

import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.StudentProfileInput
import com.example.studentapp2.data.model.StudentProfileSetup

sealed interface StudentSessionResult {
    data class Authenticated(
        val email: String,
        val context: StudentContext
    ) : StudentSessionResult
    data class ProfileSetupRequired(val setup: StudentProfileSetup) : StudentSessionResult
    data object NoSession : StudentSessionResult
    data object InvalidCredentials : StudentSessionResult
    data object NetworkError : StudentSessionResult
    data object MissingProfile : StudentSessionResult
    data object MissingStudent : StudentSessionResult
    data class WrongRole(val actualRole: String) : StudentSessionResult
    data object SessionExpired : StudentSessionResult
    data object ConfigurationMissing : StudentSessionResult
    data object InvalidStudentData : StudentSessionResult
    data class StudentAccessInactive(val status: String) : StudentSessionResult
    data object UnexpectedError : StudentSessionResult
}

sealed interface StudentProfileCompletionResult {
    data class Complete(val email: String, val context: StudentContext) : StudentProfileCompletionResult
    data object NetworkError : StudentProfileCompletionResult
    data object SessionExpired : StudentProfileCompletionResult
    data object DuplicateEnrollmentNumber : StudentProfileCompletionResult
    data object PermissionDenied : StudentProfileCompletionResult
    data object MissingAcademicData : StudentProfileCompletionResult
    data object InvalidData : StudentProfileCompletionResult
    data object UnexpectedError : StudentProfileCompletionResult
}

sealed interface StudentSignUpResult {
    data class Complete(val emailConfirmationRequired: Boolean) : StudentSignUpResult
    data object Rejected : StudentSignUpResult
    data object NetworkError : StudentSignUpResult
    data object ConfigurationMissing : StudentSignUpResult
    data object UnexpectedError : StudentSignUpResult
}

interface StudentSessionRepository {
    suspend fun signIn(email: String, password: String): StudentSessionResult
    suspend fun signUp(
        enrollmentNumber: String,
        email: String,
        password: String
    ): StudentSignUpResult
    suspend fun restoreSession(): StudentSessionResult
    suspend fun completeStudentProfile(input: StudentProfileInput): StudentProfileCompletionResult
    suspend fun signOut(): Result<Unit>
}
