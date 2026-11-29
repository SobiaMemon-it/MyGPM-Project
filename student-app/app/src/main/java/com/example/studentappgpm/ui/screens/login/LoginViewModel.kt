package com.example.studentappgpm.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.StudentLoginIdentifier
import com.example.studentapp2.data.model.StudentProfileSetup
import com.example.studentapp2.data.repository.StudentSessionRepository
import com.example.studentapp2.data.repository.StudentSessionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel managing login state and authentication flow.
 * Consumes cleanly from AuthRepository abstraction.
 */
class LoginViewModel(
    private val sessionRepository: StudentSessionRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onUserIdChanged(value: String) {
        _uiState.update {
            it.copy(userIdInput = value, userIdError = null, generalError = null)
        }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update {
            it.copy(passwordInput = value, passwordError = null, generalError = null)
        }
    }

    fun restoreSession(
        onAuthenticated: (StudentContext) -> Unit,
        onProfileSetupRequired: (StudentProfileSetup) -> Unit
    ) {
        viewModelScope.launch {
            when (val result = sessionRepository.restoreSession()) {
                is StudentSessionResult.Authenticated -> onAuthenticated(result.context)
                is StudentSessionResult.ProfileSetupRequired -> onProfileSetupRequired(result.setup)
                else -> Unit
            }
        }
    }

    fun login(
        onAuthenticated: (StudentContext) -> Unit,
        onProfileSetupRequired: (StudentProfileSetup) -> Unit
    ) {
        val currentState = _uiState.value
        val email = StudentLoginIdentifier.normalize(currentState.userIdInput)
        val emailError = email.exceptionOrNull()?.message
        val password = currentState.passwordInput
        val passwordError = if (password.isBlank()) "Password is required" else null
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(userIdError = emailError, passwordError = passwordError)
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, generalError = null) }
        viewModelScope.launch {
            when (val result = sessionRepository.signIn(email.getOrThrow(), password)) {
                is StudentSessionResult.Authenticated -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onAuthenticated(result.context)
                }
                is StudentSessionResult.ProfileSetupRequired -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onProfileSetupRequired(result.setup)
                }
                else -> _uiState.update {
                    it.copy(isLoading = false, generalError = result.toMessage())
                }
            }
        }
    }

    fun login(onSuccess: () -> Unit) {
        login(
            onAuthenticated = { onSuccess() },
            onProfileSetupRequired = {
                _uiState.update {
                    it.copy(generalError = "Your academic profile must be completed before you can continue.")
                }
            }
        )
    }

    private fun StudentSessionResult.toMessage(): String = when (this) {
        StudentSessionResult.InvalidCredentials -> "Incorrect email or password."
        StudentSessionResult.NetworkError -> "Unable to connect. Check your network and try again."
        StudentSessionResult.MissingProfile -> "Your account setup is incomplete."
        StudentSessionResult.MissingStudent -> "Your academic profile is not complete yet."
        is StudentSessionResult.WrongRole -> "This account cannot access the Student App."
        StudentSessionResult.SessionExpired -> "Your session expired. Please sign in again."
        StudentSessionResult.ConfigurationMissing -> "Supabase is not configured. See the README."
        StudentSessionResult.InvalidStudentData -> "Your student profile contains incomplete academic data."
        is StudentSessionResult.StudentAccessInactive -> if (status == "completed") {
            "Your course is completed. Student app access has ended."
        } else {
            "Your student account is not active. Contact your class teacher."
        }
        StudentSessionResult.UnexpectedError -> "Something went wrong. Please try again."
        StudentSessionResult.NoSession -> "No active session was found. Please sign in."
        is StudentSessionResult.Authenticated,
        is StudentSessionResult.ProfileSetupRequired -> error("Handled before error mapping")
    }
}
