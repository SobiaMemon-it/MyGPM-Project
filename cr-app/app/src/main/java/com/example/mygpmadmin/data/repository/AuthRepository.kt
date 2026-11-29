package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.remote.SupabaseProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class StaffRole(val databaseValue: String) {
    TEACHER("teacher"),
    CR("cr");

    companion object {
        fun fromDatabaseValue(value: String): StaffRole? =
            entries.firstOrNull { it.databaseValue == value.lowercase() }
    }
}

data class StaffSession(
    val profileId: String,
    val email: String,
    val fullName: String,
    val role: StaffRole,
    val enrollmentNumber: String? = null,
    val departmentId: String? = null
) {
    val homeRoute: String
        get() = "staff_dashboard"
}

sealed interface StaffSessionResult {
    data class Authenticated(val session: StaffSession) : StaffSessionResult
    data object NoSession : StaffSessionResult
    data object InvalidCredentials : StaffSessionResult
    data object UnsupportedRole : StaffSessionResult
    data object MissingProfile : StaffSessionResult
    data object ConfigurationMissing : StaffSessionResult
    data object SessionExpired : StaffSessionResult
    data object NetworkError : StaffSessionResult
    data object UnexpectedError : StaffSessionResult
}

interface AuthRepository {
    suspend fun signIn(email: String, password: String): StaffSessionResult
    suspend fun restoreSession(): StaffSessionResult
    suspend fun signOut()
}

object AuthRepositoryFactory {
    fun create(): AuthRepository {
        val client = SupabaseProvider.createClientOrNull()
            ?: return MissingConfigurationAuthRepository
        return SupabaseAuthRepository(client)
    }
}

private object MissingConfigurationAuthRepository : AuthRepository {
    override suspend fun signIn(email: String, password: String) =
        StaffSessionResult.ConfigurationMissing

    override suspend fun restoreSession() = StaffSessionResult.ConfigurationMissing

    override suspend fun signOut() = Unit
}

@Serializable
private data class ProfileRow(
    val id: String,
    val role: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("enrollment_number") val enrollmentNumber: String? = null,
    @SerialName("department_id") val departmentId: String? = null
)

class SupabaseAuthRepository(
    private val client: SupabaseClient
) : AuthRepository {
    override suspend fun signIn(email: String, password: String): StaffSessionResult = try {
        client.auth.signInWith(Email) {
            this.email = email.trim().lowercase()
            this.password = password
        }
        loadSession()
    } catch (throwable: Throwable) {
        throwable.toSessionFailure()
    }

    override suspend fun restoreSession(): StaffSessionResult = try {
        when (client.auth.sessionStatus.first { it != SessionStatus.Initializing }) {
            is SessionStatus.Authenticated -> loadSession()
            is SessionStatus.RefreshFailure -> StaffSessionResult.SessionExpired
            is SessionStatus.NotAuthenticated -> StaffSessionResult.NoSession
            SessionStatus.Initializing -> StaffSessionResult.UnexpectedError
        }
    } catch (throwable: Throwable) {
        throwable.toSessionFailure()
    }

    override suspend fun signOut() {
        client.auth.signOut()
    }

    private suspend fun loadSession(): StaffSessionResult {
        val authSession = client.auth.currentSessionOrNull()
            ?: return StaffSessionResult.SessionExpired
        val profileId = authSession.user?.id
            ?: return StaffSessionResult.SessionExpired
        val profile = client.from("profiles").select {
            filter { eq("id", profileId) }
        }.decodeSingleOrNull<ProfileRow>()
            ?: return StaffSessionResult.MissingProfile
        val role = StaffRole.fromDatabaseValue(profile.role)
            ?: return StaffSessionResult.UnsupportedRole

        return StaffSessionResult.Authenticated(
            StaffSession(
                profileId = profile.id,
                email = authSession.user?.email.orEmpty(),
                fullName = profile.fullName,
                role = role,
                enrollmentNumber = profile.enrollmentNumber,
                departmentId = profile.departmentId
            )
        )
    }

    private fun Throwable.toSessionFailure(): StaffSessionResult {
        val description = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }
        return when {
            description.contains("invalid login credentials", ignoreCase = true) ->
                StaffSessionResult.InvalidCredentials
            description.contains("network", ignoreCase = true) ||
                description.contains("timeout", ignoreCase = true) ||
                description.contains("unable to resolve host", ignoreCase = true) ||
                description.contains("connect", ignoreCase = true) ->
                StaffSessionResult.NetworkError
            description.contains("refresh", ignoreCase = true) &&
                description.contains("session", ignoreCase = true) ->
                StaffSessionResult.SessionExpired
            else -> StaffSessionResult.UnexpectedError
        }
    }
}
