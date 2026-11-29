package com.example.studentappgpm.ui.screens.details

/**
 * UI State for Student Details Screen.
 * Contains the 6 fields from Reference Page 4: Name, Enrollment No, Department, Year, Term, Shift.
 *
 * Fields start empty — values are populated from the authenticated profile
 * loaded by the ViewModel via StudentRepository.
 */
data class StudentDetailsUiState(
    val name: String = "",
    val enrollmentNo: String = "",
    val selectedDepartment: String = "",
    val selectedYear: String = "",
    val selectedTerm: String = "",
    val selectedShift: String = "",
    val availableDepartments: List<String> = listOf(
        "Information Technology"
    ),
    val availableYears: List<String> = listOf(
        "First Year",
        "Second Year",
        "Third Year"
    ),
    val availableTerms: List<String> = listOf(
        "Even",
        "Odd"
    ),
    val availableShifts: List<String> = listOf(
        "First Shift",
        "Second Shift"
    ),
    // Per-field validation errors
    val nameError: String? = null,
    val enrollmentNoError: String? = null,
    val departmentError: String? = null,
    val yearError: String? = null,
    val termError: String? = null,
    val shiftError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasAttemptedSubmit: Boolean = false
)
