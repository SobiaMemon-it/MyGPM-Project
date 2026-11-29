package com.example.studentappgpm.ui.screens.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentapp2.data.cache.StudentContextCache
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.repository.StudentSessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Displays the authenticated student's locally cached Supabase context. */
class ProfileViewModel(
    private val contextCache: StudentContextCache,
    private val sessionRepository: StudentSessionRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        contextCache.loadLast()?.let(::updateFromContext)
    }

    fun updateFromContext(context: StudentContext) {
        _uiState.update {
            it.copy(
                name = context.user.fullName,
                enrollmentNo = context.user.enrollmentNumber,
                department = context.user.department.departmentName,
                year = formatYearFromSemester(context.academics.semester),
                semester = "Semester ${context.academics.semester}",
                term = context.academics.academicYear,
                shift = context.shift.shiftName,
                isLoading = false,
                errorMessage = null
            )
        }
    }

    companion object {
        fun formatYearFromSemester(semester: Int): String {
            return when (semester) {
                1, 2 -> "1st Year"
                3, 4 -> "2nd Year"
                5, 6 -> "3rd Year"
                else -> "Year ${(semester + 1) / 2}"
            }
        }
    }

    fun updateProfilePicture(uri: Uri?) {
        _uiState.update { it.copy(profilePictureUri = uri) }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            sessionRepository.signOut()
            contextCache.clearAll()
            _uiState.value = ProfileUiState()
            onLoggedOut()
        }
    }
}