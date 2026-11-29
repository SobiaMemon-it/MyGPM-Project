package com.example.mygpmadmin.ui.theme.screens.attendance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.mygpmadmin.data.model.AttendanceMarkStatus
import com.example.mygpmadmin.data.model.AttendanceScope
import com.example.mygpmadmin.data.model.CreatedSession
import com.example.mygpmadmin.data.model.LiveAttendee
import com.example.mygpmadmin.data.model.LiveSessionState
import com.example.mygpmadmin.data.model.RosterStudent
import com.example.mygpmadmin.data.model.ScopeGroup
import com.example.mygpmadmin.data.model.SessionRoster
import com.example.mygpmadmin.data.model.SessionStatus
import com.example.mygpmadmin.data.model.StartedSession
import com.example.mygpmadmin.data.repository.AttendanceCode
import com.example.mygpmadmin.data.repository.AttendanceRepository
import com.example.mygpmadmin.data.repository.AttendanceResult
import com.example.mygpmadmin.data.repository.LocationResult
import com.example.mygpmadmin.data.repository.LocationSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val ACTIVE_SESSION_ID_KEY = "attendance.active_session_id"
internal const val ACTIVE_SESSION_RADIUS_KEY = "attendance.active_session_radius"

/**
 * A session may only be opened on a GPS fix at least this accurate.
 *
 * Internal rather than private so the screen can show it as the target the member is
 * being asked to reach, instead of a bare "error".
 */
internal const val MAX_ACCURACY_METERS = 50.0

/**
 * How many location reads to attempt before giving up, and roughly how long that takes.
 *
 * Each read already has its own timeout inside the location source, so the worst case is
 * around thirty seconds of trying before the member is told the fix is not good enough.
 *
 * Bounded by attempt count rather than a wall clock on purpose: it terminates predictably
 * and behaves identically under a test scheduler, where elapsed time never advances.
 */
internal const val MAX_GPS_ATTEMPTS = 3
internal const val GPS_SECONDS_PER_ATTEMPT = 10

enum class AttendanceStep { LOADING, PICKER, CODE, LIVE }

/**
 * Live progress while the app is still working on a precise GPS fix.
 *
 * A fix below [MAX_ACCURACY_METERS] often arrives on the second or third attempt, so the
 * wait is reported explicitly instead of appearing to hang and then failing. [accuracyMeters]
 * is the best reading so far and [secondsRemaining] is the budget left to improve on it.
 */
data class GpsWaitState(
    val accuracyMeters: Double?,
    val attempt: Int,
    val secondsRemaining: Int
)

data class AttendanceUiState(
    val step: AttendanceStep = AttendanceStep.LOADING,
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val groups: List<ScopeGroup> = emptyList(),
    val canStartAttendance: Boolean = false,
    val isShiftScoped: Boolean = false,
    val selectedScope: AttendanceScope? = null,
    val createdSession: CreatedSession? = null,
    val startedSession: StartedSession? = null,
    val live: LiveSessionState? = null,
    val roster: List<RosterStudent> = emptyList(),
    val error: String? = null,
    val notice: String? = null,
    val info: String? = null,
    /** Non-null only while a precise fix is still being sought. */
    val gpsWait: GpsWaitState? = null
) {
    val scopedCount: Int get() = groups.sumOf { it.scopes.size }

    val hasActiveSession: Boolean
        get() = (step == AttendanceStep.CODE || step == AttendanceStep.LIVE) &&
            (createdSession != null || startedSession != null)
}

class AttendanceViewModel(
    private val repository: AttendanceRepository,
    private val locationSource: LocationSource,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AttendanceUiState())
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null

    init {
        resumeSavedSession()
    }

    private fun resumeSavedSession() {
        val sessionId = savedStateHandle.get<String>(ACTIVE_SESSION_ID_KEY) ?: return
        viewModelScope.launch {
            when (val result = repository.loadLiveState(sessionId)) {
                is AttendanceResult.Success -> when (result.value.status) {
                    SessionStatus.CREATED -> restoreCreatedSession(result.value)
                    SessionStatus.ACTIVE -> restoreActiveSession(result.value)
                    else -> forgetSavedSession()
                }
                is AttendanceResult.Failure -> forgetSavedSession()
            }
        }
    }

    private fun restoreCreatedSession(live: LiveSessionState) {
        _uiState.update {
            it.copy(
                step = AttendanceStep.CODE,
                createdSession = CreatedSession(
                    sessionId = live.sessionId,
                    sessionCode = live.sessionCode,
                    status = SessionStatus.CREATED,
                    radiusMeters = savedStateHandle.get<Double>(ACTIVE_SESSION_RADIUS_KEY)
                        ?: DEFAULT_RADIUS_METERS,
                    message = null
                )
            )
        }
    }

    private fun restoreActiveSession(live: LiveSessionState) {
        val sessionId = live.sessionId
        _uiState.update {
            it.copy(
                step = AttendanceStep.LIVE,
                createdSession = CreatedSession(
                    sessionId = sessionId,
                    sessionCode = live.sessionCode,
                    status = SessionStatus.ACTIVE,
                    radiusMeters = savedStateHandle.get<Double>(ACTIVE_SESSION_RADIUS_KEY)
                        ?: DEFAULT_RADIUS_METERS,
                    message = null
                ),
                live = live,
                roster = emptyList(),
                error = null
            )
        }
        loadRoster(sessionId)
        startPolling(sessionId)
    }

    private fun rememberSavedSession(sessionId: String, radiusMeters: Double?) {
        savedStateHandle[ACTIVE_SESSION_ID_KEY] = sessionId
        if (radiusMeters != null) {
            savedStateHandle[ACTIVE_SESSION_RADIUS_KEY] = radiusMeters
        }
    }

    private fun forgetSavedSession() {
        savedStateHandle.remove<String>(ACTIVE_SESSION_ID_KEY)
        savedStateHandle.remove<Double>(ACTIVE_SESSION_RADIUS_KEY)
    }

    fun loadScopes() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.loadScopes()) {
                is AttendanceResult.Success -> _uiState.update { current ->
                    val active = current.hasActiveSession
                    current.copy(
                        isLoading = false,
                        groups = result.value.grouped,
                        canStartAttendance = result.value.canStartAttendance,
                        isShiftScoped = result.value.isShiftScoped,
                        step = if (active) current.step else AttendanceStep.PICKER,
                        error = if (active) current.error else null
                    )
                }
                is AttendanceResult.Failure -> _uiState.update { current ->
                    if (current.hasActiveSession) {
                        current.copy(isLoading = false)
                    } else {
                        current.copy(isLoading = false, step = AttendanceStep.LOADING, error = result.message)
                    }
                }
            }
        }
    }

    fun retryLoadScopes() = loadScopes()

    fun selectScope(scope: AttendanceScope) {
        _uiState.update { it.copy(selectedScope = scope, error = null, notice = null) }
    }

    fun createSession() {
        val scope = _uiState.value.selectedScope ?: return
        if (_uiState.value.isBusy) return

        _uiState.update { it.copy(isBusy = true, error = null, gpsWait = null) }
        viewModelScope.launch {
            awaitPreciseFix(scope)
        }
    }

    /**
     * Keeps asking for a location until one is precise enough, rather than failing on the
     * first reading.
     *
     * The required 50m threshold is unchanged; what changed is that a marginal reading is
     * treated as "not yet" instead of "no". A member who simply tapped too early now sees
     * the accuracy improving and the session opens by itself, instead of the screen sitting
     * blank for twelve seconds and then reporting an error that reads like a fault.
     */
    private suspend fun awaitPreciseFix(scope: AttendanceScope) {
        var attempt = 0
        var bestAccuracy: Double? = null

        while (attempt < MAX_GPS_ATTEMPTS) {
            attempt++
            when (val location = locationSource.currentLocation()) {
                is LocationResult.Available -> {
                    val accuracy = location.location.accuracyMeters
                    if (accuracy != null && accuracy <= MAX_ACCURACY_METERS) {
                        _uiState.update { it.copy(gpsWait = null) }
                        createWith(scope, location)
                        return
                    }

                    // Keep the closest reading so the final message can say how near it got.
                    if (accuracy != null && (bestAccuracy == null || accuracy < bestAccuracy!!)) {
                        bestAccuracy = accuracy
                    }

                    // Attempts left are reported instead of a wall-clock countdown, so the
                    // wait is bounded the same way in a test as it is on a device.
                    val remaining = (MAX_GPS_ATTEMPTS - attempt) * GPS_SECONDS_PER_ATTEMPT
                    _uiState.update {
                        it.copy(gpsWait = GpsWaitState(bestAccuracy, attempt, remaining))
                    }

                    if (remaining <= 0) {
                        _uiState.update {
                            it.copy(isBusy = false, gpsWait = null, error = accuracyMessage(bestAccuracy))
                        }
                        return
                    }
                    delay(GPS_RETRY_PAUSE_MS)
                }

                // These are not accuracy problems, so there is nothing to wait for.
                LocationResult.PermissionDenied -> _uiState.update {
                    it.copy(isBusy = false, gpsWait = null, error = MSG_LOCATION_PERMISSION)
                }.let { return }

                LocationResult.ProviderDisabled -> _uiState.update {
                    it.copy(isBusy = false, gpsWait = null, error = MSG_LOCATION_DISABLED)
                }.let { return }

                is LocationResult.Unavailable -> _uiState.update {
                    it.copy(isBusy = false, gpsWait = null, error = location.message)
                }.let { return }
            }
        }
    }

    private suspend fun createWith(
        scope: AttendanceScope,
        location: LocationResult.Available
    ) {
        val accuracy = location.location.accuracyMeters
        if (accuracy == null || accuracy > MAX_ACCURACY_METERS) {
            _uiState.update {
                it.copy(isBusy = false, error = accuracyMessage(accuracy))
            }
            return
        }

        val result = repository.createSession(
            subjectId = scope.subjectId,
            classId = scope.classId,
            shiftId = scope.shiftId,
            groupId = scope.groupId,
            latitude = location.location.latitude,
            longitude = location.location.longitude,
            accuracyMeters = accuracy
        )
        when (result) {
            is AttendanceResult.Success -> {
                rememberSavedSession(result.value.sessionId, result.value.radiusMeters)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        step = AttendanceStep.CODE,
                        createdSession = result.value,
                        error = null
                    )
                }
            }
            is AttendanceResult.Failure -> _uiState.update {
                it.copy(isBusy = false, error = result.message)
            }
        }
    }

    fun startTimer() {
        val session = _uiState.value.createdSession ?: return
        if (_uiState.value.isBusy) return

        _uiState.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.startTimer(session.sessionId)) {
                is AttendanceResult.Success -> enterLive(result.value)
                is AttendanceResult.Failure -> _uiState.update {
                    it.copy(isBusy = false, error = result.message)
                }
            }
        }
    }

    private fun enterLive(started: StartedSession) {
        savedStateHandle[ACTIVE_SESSION_ID_KEY] = started.sessionId
        _uiState.update {
            it.copy(
                isBusy = false,
                step = AttendanceStep.LIVE,
                startedSession = started,
                live = null,
                roster = emptyList(),
                error = null,
                info = null
            )
        }
        loadRoster(started.sessionId)
        startPolling(started.sessionId)
    }

    private fun loadRoster(sessionId: String) {
        viewModelScope.launch {
            when (val result = fetchRoster(sessionId)) {
                is AttendanceResult.Success -> _uiState.update {
                    it.copy(roster = result.value.students, error = null)
                }
                is AttendanceResult.Failure -> _uiState.update {
                    it.copy(error = if (it.roster.isEmpty()) result.message else it.error)
                }
            }
        }
    }

    private suspend fun fetchRoster(sessionId: String): AttendanceResult<SessionRoster> =
        repository.loadRoster(sessionId)

    /**
     * Manually records a student inside the 10-minute override window.
     *
     * The roster is re-read afterwards because `get_session_student_roster` is the
     * only source that marks every student in the class, not just the ones that
     * already have a record.
     */
    fun overrideStudent(studentId: String, isPresent: Boolean, reason: String? = null) {
        val sessionId = _uiState.value.startedSession?.sessionId
            ?: _uiState.value.createdSession?.sessionId
            ?: return
        if (_uiState.value.isBusy) return

        _uiState.update { it.copy(isBusy = true, error = null, notice = null) }
        viewModelScope.launch {
            when (val result = repository.overrideAttendance(sessionId, studentId, isPresent, reason)) {
                is AttendanceResult.Success -> {
                    val rosterResult = fetchRoster(sessionId)
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            roster = (rosterResult as? AttendanceResult.Success)
                                ?.value?.students ?: it.roster,
                            error = (rosterResult as? AttendanceResult.Failure)?.message,
                            notice = if (isPresent) MSG_MARKED_PRESENT else MSG_MARKED_ABSENT
                        )
                    }
                }
                is AttendanceResult.Failure -> _uiState.update {
                    it.copy(isBusy = false, error = result.message, notice = null)
                }
            }
        }
    }

    fun clearNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    /**
     * Polls the server every 2 seconds. The server owns the clock, so the UI
     * only ever renders `timer_seconds_left` from the response.
     */
    private fun startPolling(sessionId: String) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (true) {
                when (val result = repository.loadLiveState(sessionId)) {
                    is AttendanceResult.Success -> {
                        _uiState.update {
                            it.copy(
                                live = result.value,
                                error = null,
                                info = if (result.value.overrideWindowOpen &&
                                    !result.value.status.isSettled
                                ) {
                                    it.info
                                } else {
                                    null
                                }
                            )
                        }
                        if (result.value.status.isSettled) {
                            // Session was closed by the lazy lifecycle; stop asking.
                            break
                        }
                    }
                    is AttendanceResult.Failure -> _uiState.update {
                        // A dropped poll must not blank an already-populated screen.
                        it.copy(error = if (it.live == null) result.message else it.error)
                    }
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun endSession() {
        val sessionId = _uiState.value.startedSession?.sessionId
            ?: _uiState.value.createdSession?.sessionId
            ?: return
        val cancel = _uiState.value.step == AttendanceStep.CODE

        _uiState.update { it.copy(isBusy = true, error = null, info = null) }
        viewModelScope.launch {
            when (val result = repository.closeSession(sessionId, cancel = cancel)) {
                is AttendanceResult.Success -> {
                    pollJob?.cancel()
                    pollJob = null
                    resetToPicker()
                }
                is AttendanceResult.Failure -> _uiState.update {
                    if (result.code == AttendanceCode.WINDOW_OPEN) {
                        it.copy(
                            isBusy = false,
                            error = null,
                            info = windowOpenMessage(it.live?.overrideSecondsLeft ?: 0)
                        )
                    } else {
                        it.copy(isBusy = false, error = result.message, info = null)
                    }
                }
            }
        }
    }

    private fun windowOpenMessage(secondsLeft: Int): String =
        "Corrections are open for ${secondsLeft}s. The session locks automatically when the " +
            "window closes; add or fix students from Corrections until then."

    /** Abandons a created-but-not-started session without calling the server. */
    fun discardCreatedSession() {
        pollJob?.cancel()
        pollJob = null
        forgetSavedSession()
        _uiState.update {
            it.copy(
                step = AttendanceStep.PICKER,
                createdSession = null,
                startedSession = null,
                live = null,
                roster = emptyList(),
                error = null,
                info = null
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun resetToPicker() {
        forgetSavedSession()
        _uiState.update {
            it.copy(
                isBusy = false,
                step = AttendanceStep.PICKER,
                createdSession = null,
                startedSession = null,
                live = null,
                roster = emptyList(),
                error = null,
                info = null
            )
        }
        loadScopes()
    }

    override fun onCleared() {
        pollJob?.cancel()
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
        const val POLL_INTERVAL_MS = 2_000L
        const val DEFAULT_RADIUS_METERS = 100.0

        const val GPS_RETRY_PAUSE_MS = 1_000L

        const val MSG_LOCATION_PERMISSION =
            "Location permission is required to open an attendance session."
        const val MSG_LOCATION_DISABLED =
            "Turn on GPS to open an attendance session."
        const val MSG_MARKED_PRESENT = "Student marked present."
        const val MSG_MARKED_ABSENT = "Student marked absent."
    }
}

class AttendanceViewModelFactory(
    private val repository: AttendanceRepository,
    private val locationSource: LocationSource
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        instantiate(modelClass, SavedStateHandle())

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
        instantiate(modelClass, savedStateHandleOf(extras))

    private fun <T : ViewModel> instantiate(modelClass: Class<T>, handle: SavedStateHandle): T =
        when {
            modelClass.isAssignableFrom(AttendanceViewModel::class.java) ->
                AttendanceViewModel(repository, locationSource, handle) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }

    private fun savedStateHandleOf(extras: CreationExtras): SavedStateHandle =
        runCatching { extras.createSavedStateHandle() }.getOrElse { SavedStateHandle() }
}

/**
 * Projects the full class roster onto the freshest polling snapshot.
 *
 * `get_session_student_roster` returns every student in the class but is only
 * fetched once, while `get_session_live_status.attendees` is current but holds
 * only the students that have a record. Neither alone is correct: rendering the
 * poll list drops students who never marked themselves, and rendering the roster
 * alone freezes everyone at their state when the session started.
 */
internal fun mergeRosterWithLive(
    roster: List<RosterStudent>,
    attendees: List<LiveAttendee>
): List<RosterStudent> {
    if (attendees.isEmpty()) return roster

    val fresh = attendees.associateBy { it.studentId }
    return roster.map { student ->
        val attendee = fresh[student.studentId] ?: return@map student
        if (attendee.status == AttendanceMarkStatus.UNKNOWN) return@map student

        student.copy(
            isPresent = attendee.status == AttendanceMarkStatus.PRESENT,
            markedAt = attendee.markedAt ?: student.markedAt,
            distanceMeters = attendee.distanceMeters ?: student.distanceMeters
        )
    }
}
