package com.example.studentappgpm.ui.screens.profile

import android.net.Uri

/**
 * UI State for the Profile Screen.
 * Contains student profile details (view-only) and local profile picture state.
 *
 * All student information is view-only.
 * Mock values correspond to the specified test student:
 * - Name: Aarav Sharma
 * - Enrollment Number: FS24IF005
 * - Department: Information Technology
 * - Year: Third Year
 * - Shift: First Shift
 * - Term: Even
 */
data class ProfileUiState(
    val name: String = "",
    val enrollmentNo: String = "",
    val department: String = "",
    val year: String = "",
    val semester: String = "",
    val term: String = "",
    val shift: String = "",
    val profilePictureUri: Uri? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
