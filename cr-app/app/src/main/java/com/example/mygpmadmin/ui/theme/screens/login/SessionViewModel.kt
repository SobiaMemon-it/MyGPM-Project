package com.example.mygpmadmin.ui.theme.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygpmadmin.data.repository.AuthRepository
import com.example.mygpmadmin.data.repository.StaffSession
import com.example.mygpmadmin.data.repository.StaffSessionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    /**
     * Last authenticated session.
     *
     * The navigation shell also caches role/name/email in `rememberSaveable`, which is
     * lost when Android recreates the process. Holding the session here as well lets the
     * shell re-read identity from Supabase instead of rendering a blank header.
     */
    val session: StaffSession? = null
)

class SessionViewModel(
    private val repository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    fun restore(onComplete: (StaffSession?) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.restoreSession()) {
                is StaffSessionResult.Authenticated -> {
                    _uiState.update { it.copy(session = result.session) }
                    onComplete(result.session)
                }
                StaffSessionResult.NetworkError -> {
                    _uiState.update { it.copy(error = "Unable to restore your session. Check your connection.") }
                    onComplete(null)
                }
                else -> onComplete(null)
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    /** Records a session established by an explicit sign-in, for the same reason as [restore]. */
    fun onSignedIn(session: StaffSession) {
        _uiState.update { it.copy(session = session, error = null) }
    }

    fun signOut(onComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching { repository.signOut() }
                .onFailure { _uiState.update { state -> state.copy(error = "Unable to sign out cleanly.") } }
            _uiState.update { it.copy(isLoading = false, session = null) }
            onComplete()
        }
    }
}

class LoginViewModelFactory(
    private val repository: AuthRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(LoginViewModel::class.java) -> LoginViewModel(repository) as T
        modelClass.isAssignableFrom(SessionViewModel::class.java) -> SessionViewModel(repository) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
