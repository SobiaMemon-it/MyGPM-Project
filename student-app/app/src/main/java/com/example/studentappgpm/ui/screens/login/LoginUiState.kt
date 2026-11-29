package com.example.studentappgpm.ui.screens.login

/**
 * UI State for Student Login Screen.
 */
data class LoginUiState(
    val userIdInput: String = "",
    val passwordInput: String = "",
    val isLoading: Boolean = false,
    val userIdError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null
)
