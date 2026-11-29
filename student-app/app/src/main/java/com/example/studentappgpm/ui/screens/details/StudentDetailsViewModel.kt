package com.example.studentappgpm.ui.screens.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentapp2.data.model.AcademicOption
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.StudentProfileInput
import com.example.studentapp2.data.model.StudentProfileSetup
import com.example.studentapp2.data.repository.StudentProfileCompletionResult
import com.example.studentapp2.data.repository.StudentSessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Keeps the existing Student Details presentation while submitting only
 * Supabase-issued academic UUIDs through the profile-completion RPC.
 */
class StudentDetailsViewModel(
    private val sessionRepository: StudentSessionRepository,
    private val setup: StudentProfileSetup
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        StudentDetailsUiState(
            enrollmentNo = setup.enrollmentNumber,
            availableDepartments = setup.academicOptions
                .distinctBy { it.departmentId }
                .map(::departmentLabel)
        )
    )
    val uiState: StateFlow<StudentDetailsUiState> = _uiState.asStateFlow()

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, errorMessage = null) }
    }

    /** Enrollment number is immutable Auth signup metadata. */
    fun onEnrollmentNoChanged(@Suppress("UNUSED_PARAMETER") value: String) = Unit

    fun onDepartmentSelected(value: String) {
        _uiState.update {
            it.copy(
                selectedDepartment = value,
                selectedYear = "",
                selectedTerm = "",
                selectedShift = "",
                availableYears = semestersFor(value),
                availableTerms = emptyList(),
                availableShifts = emptyList(),
                departmentError = null,
                yearError = null,
                termError = null,
                shiftError = null,
                errorMessage = null
            )
        }
    }

    /** The existing UI field named Year now displays a real semester. */
    fun onYearSelected(value: String) {
        val department = _uiState.value.selectedDepartment
        _uiState.update {
            it.copy(
                selectedYear = value,
                selectedTerm = "",
                selectedShift = "",
                availableTerms = academicYearsFor(department, value),
                availableShifts = emptyList(),
                yearError = null,
                termError = null,
                shiftError = null,
                errorMessage = null
            )
        }
    }

    /** The existing UI field named Term now displays the academic year. */
    fun onTermSelected(value: String) {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                selectedTerm = value,
                selectedShift = "",
                availableShifts = shiftsFor(state.selectedDepartment, state.selectedYear, value),
                termError = null,
                shiftError = null,
                errorMessage = null
            )
        }
    }

    fun onShiftSelected(value: String) {
        _uiState.update { it.copy(selectedShift = value, shiftError = null, errorMessage = null) }
    }

    fun submitStudentDetails(onSuccess: (StudentContext) -> Unit) {
        val state = _uiState.value
        val nameError = validateName(state.name)
        val departmentError = if (state.selectedDepartment.isBlank()) "Please select a department." else null
        val semesterError = if (state.selectedYear.isBlank()) "Please select a semester." else null
        val academicYearError = if (state.selectedTerm.isBlank()) "Please select an academic year." else null
        val shiftError = if (state.selectedShift.isBlank()) "Please select a shift." else null
        val option = selectedOption(state)
        val optionError = if (option == null) {
            "The selected academic details are no longer available. Select them again."
        } else {
            null
        }

        if (listOf(nameError, departmentError, semesterError, academicYearError, shiftError, optionError).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    departmentError = departmentError,
                    yearError = semesterError,
                    termError = academicYearError,
                    shiftError = shiftError,
                    errorMessage = optionError,
                    hasAttemptedSubmit = true
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, hasAttemptedSubmit = true) }
        viewModelScope.launch {
            val input = StudentProfileInput(
                fullName = state.name.trim(),
                departmentId = checkNotNull(option).departmentId,
                semester = option.semester,
                academicYear = option.academicYear,
                shiftId = option.shiftId
            )
            when (val result = sessionRepository.completeStudentProfile(input)) {
                is StudentProfileCompletionResult.Complete -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(result.context)
                }
                else -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.toMessage())
                }
            }
        }
    }

    private fun selectedOption(state: StudentDetailsUiState): AcademicOption? = setup.academicOptions.firstOrNull {
        departmentLabel(it) == state.selectedDepartment &&
            semesterLabel(it) == state.selectedYear &&
            it.academicYear == state.selectedTerm &&
            it.shiftName == state.selectedShift
    }

    private fun semestersFor(department: String): List<String> = setup.academicOptions
        .filter { departmentLabel(it) == department }
        .distinctBy { it.semester }
        .map(::semesterLabel)

    private fun academicYearsFor(department: String, semester: String): List<String> = setup.academicOptions
        .filter { departmentLabel(it) == department && semesterLabel(it) == semester }
        .map { it.academicYear }
        .distinct()

    private fun shiftsFor(department: String, semester: String, academicYear: String): List<String> = setup.academicOptions
        .filter {
            departmentLabel(it) == department &&
                semesterLabel(it) == semester &&
                it.academicYear == academicYear
        }
        .map { it.shiftName }
        .distinct()

    private fun validateName(value: String): String? {
        val words = value.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return if (words.size < 2) "Please enter your official full name." else null
    }

    private fun departmentLabel(option: AcademicOption) =
        "${option.departmentName} (${option.departmentCode})"

    private fun semesterLabel(option: AcademicOption) = "Semester ${option.semester}"

    private fun StudentProfileCompletionResult.toMessage(): String = when (this) {
        StudentProfileCompletionResult.NetworkError -> "Unable to connect. Check your network and try again."
        StudentProfileCompletionResult.SessionExpired -> "Your session expired. Please sign in again."
        StudentProfileCompletionResult.DuplicateEnrollmentNumber -> "This enrollment number is already linked to another account."
        StudentProfileCompletionResult.PermissionDenied -> "Your profile could not be updated with your current permissions."
        StudentProfileCompletionResult.MissingAcademicData -> "The selected academic details are no longer available. Select them again."
        StudentProfileCompletionResult.InvalidData -> "Check your profile details and try again."
        StudentProfileCompletionResult.UnexpectedError -> "Unable to complete your profile. Please try again."
        is StudentProfileCompletionResult.Complete -> error("Handled before error mapping")
    }
}