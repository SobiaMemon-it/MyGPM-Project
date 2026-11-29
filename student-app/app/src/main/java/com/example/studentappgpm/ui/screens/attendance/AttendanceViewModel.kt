package com.example.studentappgpm.ui.screens.attendance

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentappgpm.data.model.AttendanceData
import com.example.studentappgpm.data.model.AttendanceDateRecord
import com.example.studentappgpm.data.model.AttendanceHistoryItem
import com.example.studentappgpm.data.model.AttendanceStatus
import com.example.studentappgpm.data.model.AttendanceSummaryData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.SessionState
import com.example.studentappgpm.data.model.SubjectAttendance
import com.example.studentappgpm.data.repository.AttendanceRepository
import com.example.studentappgpm.util.CrashReporter
import com.example.studentappgpm.util.LocationFetchResult
import com.example.studentappgpm.util.LocationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Tab identifiers for the Attendance screen.
 */
enum class AttendanceTab { SUBJECT_WISE, DATE_WISE, OVERALL_HISTORY }

/**
 * UI State for the Attendance screen.
 */
data class AttendanceUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val attendanceData: AttendanceData? = null,
    val selectedTab: AttendanceTab = AttendanceTab.SUBJECT_WISE,
    val selectedSubjectId: String? = "ALL",
    val selectedSubjectName: String? = "All Subjects",
    val currentDateRecords: List<AttendanceDateRecord> = emptyList(),
    /**
     * True when the displayed month genuinely has no attendance rows in the database.
     * The calendar renders an explicit "no records" state instead of inventing marks.
     */
    val hasNoRecordsForMonth: Boolean = false,
    // Mark Today's Attendance fields
    val sessionCode: String = "",
    val sessionState: SessionState = SessionState.IDLE,
    val sessionMessage: String? = null,
    val isLocationPermissionGranted: Boolean = false,
    /**
     * A refresh that failed while attendance had already been marked successfully.
     *
     * Kept separate from [errorMessage] on purpose. A whole class marking itself at once
     * can overload the analytics RPC, and a failed refresh must not replace the "Present!"
     * confirmation with a full-screen error: the mark is already committed, and showing
     * failure would push students to tap "Mark present" a second time, doubling the load
     * on an already struggling backend.
     */
    val refreshWarning: String? = null,
    // Calendar month/year navigation
    val calendarMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val calendarYear: Int = Calendar.getInstance().get(Calendar.YEAR)
)

/**
 * ViewModel for the Attendance screen.
 * Follows unidirectional data flow (UDF) pattern.
 */
class AttendanceViewModel(
    private val attendanceRepository: AttendanceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AttendanceUiState(isLoading = true))
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    init {
        loadAttendanceData()
    }

    /** Reset session state when re-entering the screen */
    fun resetSessionState() {
        _uiState.update {
            it.copy(
                sessionState = SessionState.IDLE,
                sessionMessage = null,
                sessionCode = ""
            )
        }
    }

    /**
     * Loads the attendance analytics.
     *
     * [isBackgroundRefresh] is set for the refresh that follows a successful mark. That
     * refresh is a nicety: the attendance row is already written, so a failure is reported
     * as a small warning and must not become a full-screen error that hides the
     * confirmation and invites the student to mark twice.
     */
    fun loadAttendanceData(forceRefresh: Boolean = false, isBackgroundRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = if (isBackgroundRefresh) false else true,
                    // Cleared unconditionally. We are re-fetching, so any error left over
                    // from an earlier attempt is stale and would otherwise keep the
                    // full-screen error up even after the data arrived.
                    errorMessage = null
                )
            }
            when (val result = attendanceRepository.getAttendanceData(forceRefresh)) {
                is ResourceResult.Success -> {
                    val data = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            attendanceData = data,
                            errorMessage = null,
                            refreshWarning = null
                        )
                    }
                    loadDateRecords(_uiState.value.selectedSubjectId ?: "ALL")
                }
                is ResourceResult.Error -> {
                    _uiState.update {
                        if (isBackgroundRefresh) {
                            it.copy(
                                isLoading = false,
                                refreshWarning = "Marked successfully, but the summary could not be refreshed."
                            )
                        } else {
                            it.copy(isLoading = false, errorMessage = result.message)
                        }
                    }
                }
                is ResourceResult.Loading -> {
                    if (!isBackgroundRefresh) _uiState.update { it.copy(isLoading = true) }
                }
            }
        }
    }

    /** Switch between Subject Wise / Date Wise / Overall History tabs. */
    fun selectTab(tab: AttendanceTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == AttendanceTab.DATE_WISE) {
            loadDateRecords(_uiState.value.selectedSubjectId ?: "ALL")
        }
    }

    /**
     * Select a subject from Subject Wise tab.
     * Automatically switches to Date Wise tab and loads date records.
     */
    fun selectSubject(subjectId: String) {
        val subject = _uiState.value.attendanceData?.subjectAttendanceList
            ?.find { it.id == subjectId }
        val subjectName = if (subjectId == "ALL") "All Subjects" else subject?.subjectName ?: "All Subjects"
        _uiState.update {
            it.copy(
                selectedSubjectId = subjectId,
                selectedSubjectName = subjectName,
                selectedTab = AttendanceTab.DATE_WISE
            )
        }
        loadDateRecords(subjectId)
    }

    /** Select a subject directly in Date Wise tab. */
    fun selectSubjectForDateWise(subjectId: String) {
        val subject = _uiState.value.attendanceData?.subjectAttendanceList
            ?.find { it.id == subjectId }
        val subjectName = if (subjectId == "ALL") "All Subjects" else subject?.subjectName ?: "All Subjects"
        _uiState.update {
            it.copy(
                selectedSubjectId = subjectId,
                selectedSubjectName = subjectName
            )
        }
        loadDateRecords(subjectId)
    }

    /** Load date records for the selected subject and current calendar month. */
    private fun loadDateRecords(subjectId: String) {
        viewModelScope.launch {
            val state = _uiState.value
            val data = state.attendanceData
            val month = state.calendarMonth
            val year = state.calendarYear

            val existingRecords = if (subjectId == "ALL") {
                data?.dateRecords?.values?.flatten() ?: emptyList()
            } else {
                data?.dateRecords?.get(subjectId) ?: emptyList()
            }

            val matchingMonthRecords =
                existingRecords.filter { it.month == month && it.year == year }

            // Only real rows are shown. A month with no attendance is reported as empty
            // rather than filled with a plausible-looking pattern.
            _uiState.update {
                it.copy(
                    currentDateRecords = matchingMonthRecords,
                    hasNoRecordsForMonth = matchingMonthRecords.isEmpty()
                )
            }
        }
    }

    // ─── Mark Today's Attendance ─────────────────────────────────────────

    fun updateLocationPermission(granted: Boolean) {
        _uiState.update { it.copy(isLocationPermissionGranted = granted) }
    }

    fun updateSessionCode(code: String) {
        _uiState.update { it.copy(sessionCode = code) }
        // Breadcrumbs deliberately record only that a code was entered, never the code
        // itself: it is a live shared secret that authorises marking, and breadcrumbs are
        // uploaded to the server.
        if (code.length == CODE_LENGTH && code.all { it.isDigit() }) {
            CrashReporter.breadcrumb("attendance: 6-digit session code entered")
        }
    }

    /**
     * Join an attendance session with real-time GPS location verification.
     */
    fun joinSession(context: Context) {
        val state = _uiState.value
        if (state.sessionCode.isBlank()) {
            _uiState.update {
                it.copy(
                    sessionState = SessionState.SESSION_INVALID,
                    sessionMessage = "Please enter 6-digit session code"
                )
            }
            return
        }

        if (!LocationHelper.hasLocationPermission(context)) {
            _uiState.update {
                it.copy(
                    isLocationPermissionGranted = false,
                    sessionState = SessionState.LOCATION_FAILED,
                    sessionMessage = "Location permission is required to mark attendance."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    sessionState = SessionState.VERIFYING_LOCATION,
                    sessionMessage = "Verifying classroom GPS location..."
                )
            }
            CrashReporter.breadcrumb("attendance: verifying location")

            val locationResult = LocationHelper.getCurrentLocation(context)
            val (lat, lng, acc) = when (locationResult) {
                is LocationFetchResult.Success -> Triple(
                    locationResult.location.latitude,
                    locationResult.location.longitude,
                    locationResult.location.accuracyMeters
                )
                is LocationFetchResult.LocationDisabled -> {
                    _uiState.update {
                        it.copy(
                            sessionState = SessionState.LOCATION_FAILED,
                            sessionMessage = "Please turn ON device GPS/Location in system settings."
                        )
                    }
                    return@launch
                }
                is LocationFetchResult.PermissionDenied -> {
                    _uiState.update {
                        it.copy(
                            isLocationPermissionGranted = false,
                            sessionState = SessionState.LOCATION_FAILED,
                            sessionMessage = "Location permission denied."
                        )
                    }
                    return@launch
                }
                is LocationFetchResult.Error -> {
                    Triple(null, null, null)
                }
            }

            if (lat != null && lng != null && (acc == null || acc > MAX_ACCURACY_METERS)) {
                _uiState.update {
                    it.copy(
                        sessionState = SessionState.LOCATION_FAILED,
                        sessionMessage = accuracyMessage(acc)
                    )
                }
                // Rejected before the server was ever contacted. This is the failure most
                // likely to affect a whole class, since indoor GPS rarely reaches 50m, so
                // it is reported rather than left invisible.
                CrashReporter.reportNonFatal(
                    context = context,
                    category = "AttendanceGlitch",
                    message = "CLIENT_ACCURACY_REJECTED accuracy=${acc ?: "none"} " +
                        "allowed=${MAX_ACCURACY_METERS.toInt()}"
                )
                return@launch
            }

            CrashReporter.breadcrumb("attendance: marking (accuracy=${acc ?: "none"}m)")
            when (val result = attendanceRepository.markAttendance(state.sessionCode, lat, lng, acc)) {
                is ResourceResult.Success -> {
                    val markData = result.data
                    val distanceText = if (markData.distanceMeters != null) {
                        " • ${markData.distanceMeters.toInt()}m from CR"
                    } else ""
                    val subjectText = if (!markData.subjectName.isNullOrBlank()) {
                        " for ${markData.subjectName}"
                    } else ""

                    _uiState.update {
                        it.copy(
                            sessionState = SessionState.ATTENDANCE_MARKED,
                            sessionMessage = "Present! Marked$subjectText$distanceText ✓"
                        )
                    }
                    CrashReporter.breadcrumb("attendance: marked")
                    loadAttendanceData(forceRefresh = true, isBackgroundRefresh = true)
                }
                is ResourceResult.Error -> {
                    val errorMsg = result.message.ifBlank { "Failed to mark attendance" }
                    val isLocationIssue = errorMsg.contains("location", ignoreCase = true) ||
                            errorMsg.contains("boundary", ignoreCase = true) ||
                            errorMsg.contains("away", ignoreCase = true) ||
                            errorMsg.contains("range", ignoreCase = true)

                    _uiState.update {
                        it.copy(
                            sessionState = if (isLocationIssue) SessionState.LOCATION_FAILED else SessionState.SESSION_INVALID,
                            sessionMessage = errorMsg
                        )
                    }

                    // The single most useful signal from a live run: how many students were
                    // refused, and why. errorMsg is server-authored and carries no student
                    // identity; the session code is deliberately not included.
                    CrashReporter.reportNonFatal(
                        context = context,
                        category = "AttendanceGlitch",
                        message = "SERVER_REJECTED $errorMsg"
                    )
                }
                is ResourceResult.Loading -> { /* Handled */ }
            }
        }
    }

    fun resetSession() {
        _uiState.update {
            it.copy(
                sessionCode = "",
                sessionState = SessionState.IDLE,
                sessionMessage = null
            )
        }
    }

    // ─── Calendar Month Navigation ────────────────────────────────────────

    fun previousMonth() {
        var newMonth = _uiState.value.calendarMonth - 1
        var newYear = _uiState.value.calendarYear
        if (newMonth < 1) {
            newMonth = 12
            newYear -= 1
        }
        _uiState.update { it.copy(calendarMonth = newMonth, calendarYear = newYear) }
        loadDateRecords(_uiState.value.selectedSubjectId ?: "ALL")
    }

    fun nextMonth() {
        var newMonth = _uiState.value.calendarMonth + 1
        var newYear = _uiState.value.calendarYear
        if (newMonth > 12) {
            newMonth = 1
            newYear += 1
        }
        _uiState.update { it.copy(calendarMonth = newMonth, calendarYear = newYear) }
        loadDateRecords(_uiState.value.selectedSubjectId ?: "ALL")
    }

    private fun accuracyMessage(accuracyMeters: Double?): String =
        if (accuracyMeters == null) {
            "Your GPS did not report an accuracy. Move near a window or into the open and try again."
        } else {
            "Your GPS fix is only ${"%.0f".format(accuracyMeters)}m accurate - we need " +
                "${MAX_ACCURACY_METERS.toInt()}m or better. Move near a window or into the open " +
                "and try again."
        }

    private companion object {
        const val MAX_ACCURACY_METERS = 50.0
        const val CODE_LENGTH = 6
    }
}
