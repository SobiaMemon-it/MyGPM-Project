package com.example.mygpmadmin.ui.theme.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mygpmadmin.data.repository.AuthRepository
import com.example.mygpmadmin.data.repository.StaffSession
import com.example.mygpmadmin.data.repository.StaffSessionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false
)

class LoginViewModel(
    private val repository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, generalError = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, generalError = null) }
    }

    fun login(onAuthenticated: (StaffSession) -> Unit) {
        val state = _uiState.value
        val email = state.email.trim().lowercase()
        val emailError = when {
            email.isBlank() -> "Please enter your email."
            !EMAIL_PATTERN.matches(email) -> "Enter a valid email address."
            else -> null
        }
        val passwordError = if (state.password.isBlank()) "Please enter your password." else null
        if (emailError != null || passwordError != null) {
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, generalError = null) }
        viewModelScope.launch {
            when (val result = repository.signIn(email, state.password)) {
                is StaffSessionResult.Authenticated -> {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                    onAuthenticated(result.session)
                }
                else -> _uiState.update {
                    it.copy(isLoading = false, password = "", generalError = result.toMessage())
                }
            }
        }
    }

    private fun StaffSessionResult.toMessage(): String = when (this) {
        StaffSessionResult.InvalidCredentials -> "Incorrect email or password."
        StaffSessionResult.UnsupportedRole -> "Only faculty and authorized CR accounts can use this app."
        StaffSessionResult.MissingProfile -> "Your staff profile is incomplete. Contact the administrator."
        StaffSessionResult.ConfigurationMissing -> "Supabase is not configured for this build."
        StaffSessionResult.SessionExpired -> "Your session expired. Please sign in again."
        StaffSessionResult.NetworkError -> "Unable to connect. Check your network and try again."
        StaffSessionResult.NoSession -> "No active session was found."
        StaffSessionResult.UnexpectedError -> "Something went wrong. Please try again."
        is StaffSessionResult.Authenticated -> error("Authenticated is handled before error mapping")
    }

    private companion object {
        val EMAIL_PATTERN = Regex("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$", RegexOption.IGNORE_CASE)
    }
}
