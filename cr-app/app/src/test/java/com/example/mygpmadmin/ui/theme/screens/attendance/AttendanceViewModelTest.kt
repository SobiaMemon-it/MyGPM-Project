package com.example.mygpmadmin.ui.theme.screens.attendance
import androidx.lifecycle.SavedStateHandle
import com.example.mygpmadmin.data.model.AttendanceMarkStatus
import com.example.mygpmadmin.data.model.AttendanceScope
import com.example.mygpmadmin.data.model.AttendanceScopeSnapshot
import com.example.mygpmadmin.data.model.ClosedSession
import com.example.mygpmadmin.data.model.CreatedSession
import com.example.mygpmadmin.data.model.LiveAttendee
import com.example.mygpmadmin.data.model.LiveSessionState
import com.example.mygpmadmin.data.model.RosterStudent
import com.example.mygpmadmin.data.model.SessionRoster
import com.example.mygpmadmin.data.model.SessionStatus
import com.example.mygpmadmin.data.model.StartedSession
import com.example.mygpmadmin.data.repository.AttendanceRepository
import com.example.mygpmadmin.data.repository.AttendanceResult
import com.example.mygpmadmin.data.repository.LocationResult
import com.example.mygpmadmin.data.repository.LocationSource
import com.example.mygpmadmin.util.UserLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)

class AttendanceViewModelTest {
    
private 
val dispatcher = 
StandardTestDispatcher()
    
@Before    
fun setUp() {
        Dispatchers.setMain(dispatcher)    
}    
@After    
fun tearDown() {
        Dispatchers.resetMain()    
}    // -- scope loading -----------------------------------------------------    

@Test    
fun scopesLoadIntoGroupedPicker() = 
runTest {
        
val viewModel = 
AttendanceViewModel(FakeAttendanceRepository(), FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.PICKER, state.step)
        assertEquals(1, state.groups.size)
        assertEquals(2, state.groups[0].scopes.size)
        assertEquals(2, state.scopedCount)
        assertTrue(state.canStartAttendance)
        assertTrue(state.isShiftScoped)
        assertNull(state.error)    
}    
@Test    
fun scopeLoadFailureSurfacesMessageAndStaysOnLoadingStep() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            scopesResult = 
AttendanceResult.Failure("UNAUTHORIZED", "Not authorized")        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.LOADING, state.step)
        assertEquals("Not authorized", state.error)
        assertTrue(state.groups.isEmpty())
        repository.scopesResult = 
AttendanceResult.Success(snapshot())
        viewModel.retryLoadScopes()
        advanceUntilIdle()
        assertEquals(AttendanceStep.PICKER, viewModel.uiState.value.step)
        assertNull(viewModel.uiState.value.error)    
}    // -- session creation --------------------------------------------------    

@Test    
fun createSessionMovesToCodeScreenWithServerAssignedCode() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(19.0760, 72.8777))
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.CODE, state.step)
        assertEquals("XYZ789", state.createdSession?.sessionCode)
        assertFalse(state.isBusy)
        assertNull(state.error)
        assertEquals("sub-1", repository.lastCreateArgs?.subjectId)
        assertEquals("cls-ty", repository.lastCreateArgs?.classId)
        assertEquals("sh-first", repository.lastCreateArgs?.shiftId)
        assertEquals(19.0760, repository.lastCreateArgs!!.latitude, 0.0001)
        assertEquals(72.8777, repository.lastCreateArgs!!.longitude, 0.0001)
        assertEquals(12.0, repository.lastCreateArgs!!.accuracyMeters!!, 0.0001)    
}    
@Test    
fun createSessionRejectsAFixWorseThanFiftyMetres() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(            repository,            FixedLocation(LocationResult.Available(UserLocation(19.0760, 72.8777, 66.0)))        )
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.PICKER, state.step)
        assertEquals(0, repository.createCallCount)
        assertNull(repository.lastCreateArgs)
        assertNotNull(state.error)
        assertTrue(state.error!!.contains("66m"))    
}    
@Test    
fun createSessionRejectsAFixThatReportsNoAccuracy() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(            repository,            FixedLocation(LocationResult.Available(UserLocation(19.0760, 72.8777)))        )
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.PICKER, state.step)
        assertEquals(0, repository.createCallCount)
        assertNotNull(state.error)    
}    
@Test    
fun missingLocationPermissionBlocksCreationAndKeepsPicker() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(LocationResult.PermissionDenied))
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(            "Location permission is required to open an attendance session.",            state.error        )
        assertEquals(AttendanceStep.PICKER, state.step)
        assertFalse(state.isBusy)
        assertEquals(0, repository.createCallCount)    
}    
@Test    
fun disabledGpsBlocksCreation() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(LocationResult.ProviderDisabled))
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals("Turn on GPS to open an attendance session.", viewModel.uiState.value.error)
        assertEquals(0, repository.createCallCount)    
}    
@Test    
fun createWithoutSelectedScopeDoesNothing() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals(0, repository.createCallCount)
        assertEquals(AttendanceStep.PICKER, viewModel.uiState.value.step)    
}    
@Test    
fun createFailureKeepsPickerAndShowsMessage() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            createResult = 
AttendanceResult.Failure("UNAUTHORIZED", "You cannot run attendance")        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals(AttendanceStep.PICKER, viewModel.uiState.value.step)
        assertEquals("You cannot run attendance", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isBusy)    
}    // -- timer + live session ---------------------------------------------    

@Test    
fun startTimerEntersLiveWithFullRoster() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
live(SessionStatus.FINALIZED, present = 1, total = 3)        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.LIVE, state.step)
        assertEquals("sess-1", state.startedSession?.sessionId)
        assertEquals(30, state.startedSession?.durationSeconds)
        assertEquals(3, state.roster.size)
        assertEquals(1, state.live?.presentCount)
        assertEquals(3, state.live?.totalStudents)
        // Let the settling poll arrive so the polling loop terminates.
        advanceTimeBy(2200)
        assertEquals(SessionStatus.FINALIZED, viewModel.uiState.value.live?.status)
        advanceUntilIdle()
        assertEquals(2, repository.pollCount)
}    
@Test    
fun pollingStopsOnceTheSessionIsSettled() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
live(SessionStatus.CLOSED, present = 1, total = 3)        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        advanceTimeBy(2200)
        assertEquals(2, repository.pollCount)
        // No further polls are scheduled after the settled response.
        advanceTimeBy(60_000)
        assertEquals(2, repository.pollCount)
}    
@Test    
fun droppedPollDoesNotBlankAlreadyRenderedState() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
AttendanceResult.Failure(null, "network down")
            liveResults += 
live(SessionStatus.FINALIZED, present = 2, total = 3)        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        assertEquals(1, viewModel.uiState.value.live?.presentCount)
        assertNull(viewModel.uiState.value.error)
        advanceTimeBy(2200)        // The snapshot we already rendered survives the dropped poll,        
// and a fresh failure is not painted over a populated screen.
        assertEquals(SessionStatus.ACTIVE, viewModel.uiState.value.live?.status)
        assertEquals(1, viewModel.uiState.value.live?.presentCount)
        assertNull(viewModel.uiState.value.error)
        advanceTimeBy(2200)
        assertEquals(2, viewModel.uiState.value.live?.presentCount)
        assertNull(viewModel.uiState.value.error)
        assertEquals(3, repository.pollCount)
}    
@Test    
fun firstPollFailureWhileStillEmptyReportsError() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
AttendanceResult.Failure(null, "server exploded")
            liveResults += 
live(SessionStatus.CLOSED, present = 0, total = 3)        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        assertNull(viewModel.uiState.value.live)
        assertEquals("server exploded", viewModel.uiState.value.error)
        assertEquals(3, viewModel.uiState.value.roster.size)
        advanceTimeBy(2200)
        advanceUntilIdle()    
}    // -- corrections (10-minute override window) ---------------------------------------    

@Test    
fun overrideStudentMarksPresentAndReReadsRoster() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        assertFalse(viewModel.uiState.value.roster.any { it.isPresent })
        // The server now reports the student as present; re-read it back.
        repository.rosterResult = AttendanceResult.Success(rosterPresent("s1"))
        viewModel.overrideStudent("s1", isPresent = true, reason = "Was in the lab")
        advanceUntilIdle()

val state = 
viewModel.uiState.value        
assertEquals(1, repository.overrideCallCount)
        assertEquals("s1", repository.lastOverrideStudentId)
        assertEquals("present", repository.lastOverrideStatus)
        assertEquals("Was in the lab", repository.lastOverrideReason)
        assertTrue(state.roster.first {
 it.studentId == "s1" 
}
.isPresent)
        assertEquals("Student marked present.", state.notice)
        assertNull(state.error)
        assertFalse(state.isBusy)    
}    
@Test    
fun overrideFailureSurfacesServerMessageAndKeepsRosterUntouched() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            overrideResult =                
AttendanceResult.Failure("OVERRIDE_EXPIRED", "The override window has closed.")        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        viewModel.overrideStudent("s1", isPresent = true)
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals("The override window has closed.", state.error)
        assertNull(state.notice)
        assertFalse(state.roster.any {
 it.isPresent 
})
        assertFalse(state.isBusy)    
}    
@Test    
fun overrideWithoutAnActiveSessionNeverReachesTheServer() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.overrideStudent("s1", isPresent = true)
        advanceUntilIdle()
        assertEquals(0, repository.overrideCallCount)    
}    
@Test    
fun endingWhileTheWindowIsOpenExplainsInsteadOfJustFailing() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            closeResult = 
AttendanceResult.Failure(                "WINDOW_OPEN",                "The 10-minute correction window is still open; corrections are still allowed."            )        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        assertEquals(600, viewModel.uiState.value.live?.overrideSecondsLeft)
        assertEquals(1, repository.pollCount)
        viewModel.endSession()
        advanceTimeBy(100)
        
var state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.LIVE, state.step)
        assertFalse(state.isBusy)
        assertEquals(1, repository.closeCallCount)
        assertNull(state.error)
        assertTrue(state.info!!.contains("600s"))        // The poller must survive the refused close, otherwise the screen freezes        
        // on a stale countdown and a stale present count.
        advanceTimeBy(2000)
        assertEquals(2, repository.pollCount)
        state = viewModel.uiState.value
        assertEquals(AttendanceStep.LIVE, state.step)
        assertNotNull(state.info)
        advanceUntilIdle()
}    
@Test    
fun theInfoCardClearsOnceTheCorrectionWindowCloses() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
live(SessionStatus.ACTIVE, present = 2, total = 3)
            liveResults += 
live(SessionStatus.FINALIZED, present = 2, total = 3)
            closeResult = 
AttendanceResult.Failure(                "WINDOW_OPEN",                "The 10-minute correction window is still open; corrections are still allowed."            )        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        viewModel.endSession()
        advanceTimeBy(100)
        assertNotNull(viewModel.uiState.value.info)
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertNull(state.info)
        assertNull(state.error)
        assertEquals(AttendanceStep.LIVE, state.step)
        assertEquals(3, repository.pollCount)    
}    // -- route re-entry + process death -----------------------------------    

@Test    
fun reloadingScopesWhileTheCodeScreenIsOpenKeepsTheSession() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals(AttendanceStep.CODE, viewModel.uiState.value.step)
        viewModel.loadScopes()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.CODE, state.step)
        assertEquals("XYZ789", state.createdSession?.sessionCode)
        assertEquals(2, state.scopedCount)    
}    
@Test    
fun reloadingScopesWhileLiveKeepsTheRosterAndTheSession() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
live(SessionStatus.FINALIZED, present = 1, total = 3)        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        assertEquals(AttendanceStep.LIVE, viewModel.uiState.value.step)
        
val rosterSize = 
viewModel.uiState.value.roster.size        
viewModel.loadScopes()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.LIVE, state.step)
        assertEquals(rosterSize, state.roster.size)
        assertEquals("sess-1", state.startedSession?.sessionId)
        assertEquals(2, state.scopedCount)
        assertTrue(state.hasActiveSession)    
}    
@Test    
fun scopeLoadFailureWhileASessionIsOpenDoesNotBlankIt() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
live(SessionStatus.FINALIZED, present = 1, total = 3)        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        repository.scopesResult = 
AttendanceResult.Failure("UNAUTHORIZED", "Not authorized")
        viewModel.loadScopes()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.LIVE, state.step)
        assertEquals("sess-1", state.startedSession?.sessionId)
        assertNull(state.error)    
}    
@Test    
fun restoresTheCodeScreenAfterProcessDeath() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.CREATED, present = 0, total = 3)        
}        
val handle = 
SavedStateHandle().apply {
 set(ACTIVE_SESSION_ID_KEY, "sess-1") 
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(), handle)
        viewModel.loadScopes()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.CODE, state.step)
        assertEquals("XYZ789", state.createdSession?.sessionCode)
        assertEquals(2, state.scopedCount)
        assertEquals(100.0, state.createdSession!!.radiusMeters, 0.001)    
}    
@Test    
fun restoresTheLiveSessionAfterProcessDeath() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
live(SessionStatus.FINALIZED, present = 1, total = 3)        
}        
val handle = 
SavedStateHandle().apply {
 set(ACTIVE_SESSION_ID_KEY, "sess-1") 
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(), handle)
        viewModel.loadScopes()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.LIVE, state.step)
        assertEquals("sess-1", state.createdSession?.sessionId)
        assertEquals(3, state.roster.size)
        assertEquals(SessionStatus.FINALIZED, state.live?.status)
        assertEquals(2, state.scopedCount)
        assertTrue(state.hasActiveSession)    
}    
@Test    
fun aSettledSessionIsNotResurrected() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.FINALIZED, present = 1, total = 3)        
}        
val handle = 
SavedStateHandle().apply {
 set(ACTIVE_SESSION_ID_KEY, "sess-1") 
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(), handle)
        viewModel.loadScopes()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.PICKER, state.step)
        assertNull(state.createdSession)
        assertNull(handle.get<String>(ACTIVE_SESSION_ID_KEY))    
}    
@Test    
fun aResumeThatFailsFallsBackToThePicker() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
AttendanceResult.Failure("SESSION_NOT_FOUND", "Session not found")        
}        
val handle = 
SavedStateHandle().apply {
 set(ACTIVE_SESSION_ID_KEY, "sess-1") 
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(), handle)
        viewModel.loadScopes()
        advanceUntilIdle()
        assertEquals(AttendanceStep.PICKER, viewModel.uiState.value.step)
        assertNull(handle.get<String>(ACTIVE_SESSION_ID_KEY))    
}    
@Test    
fun discardingTheSessionClearsTheSavedIdSoItCannotBeResurrected() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val handle = 
SavedStateHandle()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(), handle)
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals(AttendanceStep.CODE, viewModel.uiState.value.step)
        assertEquals("sess-1", handle.get<String>(ACTIVE_SESSION_ID_KEY))
        viewModel.discardCreatedSession()
        advanceUntilIdle()
        assertEquals(AttendanceStep.PICKER, viewModel.uiState.value.step)
        assertNull(handle.get<String>(ACTIVE_SESSION_ID_KEY))    
}    
@Test    
fun endingTheSessionClearsTheSavedIdSoItCannotBeResurrected() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)        
}        
val handle = 
SavedStateHandle()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(), handle)
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        assertEquals("sess-1", handle.get<String>(ACTIVE_SESSION_ID_KEY))
        viewModel.endSession()
        advanceUntilIdle()
        assertEquals(AttendanceStep.PICKER, viewModel.uiState.value.step)
        assertNull(handle.get<String>(ACTIVE_SESSION_ID_KEY))    
}    
@Test    
fun correctionsStillReachASessionRestoredAfterProcessDeath() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)
            liveResults += 
live(SessionStatus.FINALIZED, present = 1, total = 3)
            rosterResult = 
AttendanceResult.Success(rosterPresent("s1"))        
}        
val handle = 
SavedStateHandle().apply {
 set(ACTIVE_SESSION_ID_KEY, "sess-1") 
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation(), handle)
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.overrideStudent("s1", isPresent = true, reason = "Was in the lab")
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(1, repository.overrideCallCount)
        assertEquals("sess-1", repository.lastOverrideSessionId)
        assertEquals("s1", repository.lastOverrideStudentId)
        assertEquals("sess-1", state.startedSession?.sessionId ?: state.createdSession?.sessionId)
        assertTrue(state.roster.first {
 it.studentId == "s1" 
}
.isPresent)    
}    // -- teardown ----------------------------------------------------------    

@Test    
fun endSessionCancelsPollingAndReturnsToPicker() = 
runTest {
        
val repository = 
FakeAttendanceRepository().apply {
            liveResults += 
live(SessionStatus.ACTIVE, present = 1, total = 3)        
}        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        viewModel.startTimer()
        advanceTimeBy(100)
        assertEquals(AttendanceStep.LIVE, viewModel.uiState.value.step)
        viewModel.endSession()
        advanceUntilIdle()
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.PICKER, state.step)
        assertNull(state.createdSession)
        assertNull(state.startedSession)
        assertNull(state.live)
        assertTrue(state.roster.isEmpty())
        assertFalse(state.isBusy)
        assertEquals(1, repository.closeCallCount)
        assertEquals(false, repository.lastCloseCancel)
        // once to open, once when resetToPicker() refreshes the picker
        assertEquals(2, repository.scopeLoadCount)

}    
@Test    
fun discardCreatedSessionLeavesWithoutCallingTheServer() = 
runTest {
        
val repository = 
FakeAttendanceRepository()
        
val viewModel = 
AttendanceViewModel(repository, FixedLocation())
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals(AttendanceStep.CODE, viewModel.uiState.value.step)
        viewModel.discardCreatedSession()
        advanceUntilIdle()
        assertEquals(AttendanceStep.PICKER, viewModel.uiState.value.step)
        assertNull(viewModel.uiState.value.createdSession)
        assertEquals(0, repository.closeCallCount)
        assertEquals(1, repository.scopeLoadCount)    
}
}
// ---------------------------------------------------------------------------
// mergeRosterWithLive
// ---------------------------------------------------------------------------
@OptIn(ExperimentalCoroutinesApi::class)
class MergeRosterWithLiveTest {

private 
val roster = listOf(        student("s1", present = false),        student("s2", present = true),        student("s3", present = false)    )
    
@Test    
fun emptyAttendeesLeaveTheRosterUntouched() {
        
val merged = 
mergeRosterWithLive(roster, emptyList())
        assertEquals(roster, merged)    
}    
@Test    
fun attendeeMarksTheMatchingStudentPresent() {
        
val merged = 
mergeRosterWithLive(            roster,            listOf(attendee("s1", AttendanceMarkStatus.PRESENT, markedAt = "12:00:00", distance = 12.5))        )
        assertTrue(merged[0].isPresent)
        assertEquals("12:00:00", merged[0].markedAt)
        assertEquals(12.5, merged[0].distanceMeters!!, 0.001)
        assertEquals(3, merged.size)    
}    
@Test    
fun absentAttendeeClearsAPreviouslyPresentStudent() {
        
val merged = 
mergeRosterWithLive(            roster,            listOf(attendee("s2", AttendanceMarkStatus.ABSENT, markedAt = "12:01:00"))        )
        assertFalse(merged[1].isPresent)
        assertEquals("12:01:00", merged[1].markedAt)    
}    
@Test    
fun unknownStatusLeavesTheStudentExactlyAsTheRosterReported() {
        
val original = 
roster[0]        
val merged = 
mergeRosterWithLive(            roster,            listOf(attendee("s1", AttendanceMarkStatus.UNKNOWN))        )
        assertEquals(original, merged[0])    
}    
@Test    
fun attendeesOutsideTheRosterNeverInventNewRows() {
        
val merged = 
mergeRosterWithLive(            roster,            listOf(attendee("ghost", AttendanceMarkStatus.PRESENT))        )
        assertEquals(3, merged.size)
        assertEquals(roster, merged)    
}    
@Test    
fun emptyRosterStaysEmptyEvenWhenAttendeesArrive() {
        
val merged = 
mergeRosterWithLive(            emptyList(),            listOf(attendee("s1", AttendanceMarkStatus.PRESENT))        )
        assertTrue(merged.isEmpty())    
}    
@Test    
fun lateStatusDoesNotCountAsPresent() {
        
val merged = 
mergeRosterWithLive(            roster,            listOf(attendee("s3", AttendanceMarkStatus.LATE, markedAt = "12:02:00"))        )
        assertFalse(merged[2].isPresent)
        assertEquals("12:02:00", merged[2].markedAt)    
}
}
// ---------------------------------------------------------------------------
// Fakes
// ---------------------------------------------------------------------------
private 

class FixedLocation(    
private 
val result: LocationResult =        LocationResult.Available(UserLocation(19.0760, 72.8777, 12.0))) : LocationSource {
    constructor(latitude: Double, longitude: Double) : this(        LocationResult.Available(UserLocation(latitude, longitude, 12.0))    )
    
override 
suspend 
fun currentLocation(): LocationResult = result
}

private 
class FakeAttendanceRepository : AttendanceRepository {
    
var scopesResult: AttendanceResult<AttendanceScopeSnapshot> = AttendanceResult.Success(snapshot())
    
var createResult: AttendanceResult<CreatedSession> =        AttendanceResult.Success(CreatedSession("sess-1", "XYZ789", SessionStatus.CREATED, 100.0, null))
    
var startResult: AttendanceResult<StartedSession> =        AttendanceResult.Success(            StartedSession(                sessionId = "sess-1",                sessionCode = "XYZ789",                status = SessionStatus.ACTIVE,                startedAt = "2026-09-30T10:00:00Z",                expiresAt = "2026-09-30T10:00:30Z",                durationSeconds = 30,                graceSeconds = 5,                overrideDeadline = "2026-09-30T10:10:30Z",                message = null            )        )
    
var rosterResult: AttendanceResult<SessionRoster> = AttendanceResult.Success(roster())
    
var closeResult: AttendanceResult<ClosedSession> =        AttendanceResult.Success(ClosedSession("sess-1", SessionStatus.FINALIZED, null))
    
val liveResults = mutableListOf<AttendanceResult<LiveSessionState>>()
    
var scopeLoadCount = 0    
var createCallCount = 0    
var pollCount = 0    
var closeCallCount = 0    
var overrideCallCount = 0    
var lastCloseCancel: Boolean? = null    
var lastCreateArgs: CreateArgs? = null    
var lastOverrideSessionId: String? = null    
var lastOverrideStudentId: String? = null    
var lastOverrideStatus: String? = null    
var lastOverrideReason: String? = null    
var overrideResult: AttendanceResult<Unit> = AttendanceResult.Success(Unit)
    
override 
suspend 
fun loadScopes(): AttendanceResult<AttendanceScopeSnapshot> {
        scopeLoadCount++
        
return scopesResult    
}    
override 
suspend 
fun createSession(        subjectId: String,        classId: String,        shiftId: String,        groupId: String?,        latitude: Double,        longitude: Double,        radiusMeters: Double?,        accuracyMeters: Double?    ): AttendanceResult<CreatedSession> {
        createCallCount++
        lastCreateArgs = 
CreateArgs(subjectId, classId, shiftId, groupId, latitude, longitude, accuracyMeters)
        
return createResult    
}    
override 
suspend 
fun startTimer(sessionId: String): AttendanceResult<StartedSession> = startResult    
    override
    suspend
    fun loadLiveState(sessionId: String): AttendanceResult<LiveSessionState> {
        val index = pollCount
        pollCount++
        if (index < liveResults.size) {
            return liveResults[index]
        }
        // Once a script runs out, settle. The ViewModel polls on a fixed 2s loop
        // that only stops when the session is settled, so an endless ACTIVE
        // fallback would spin forever under advanceUntilIdle().
        return live(SessionStatus.FINALIZED, present = 0, total = 3)
    }
override 
suspend 
fun loadRoster(sessionId: String): AttendanceResult<SessionRoster> = rosterResult    
override 
suspend 
fun overrideAttendance(        sessionId: String,        studentId: String,        isPresent: Boolean,        reason: String?    ): AttendanceResult<Unit> {
        overrideCallCount++
        lastOverrideSessionId = 
sessionId        
lastOverrideStudentId = 
studentId        
lastOverrideStatus = 
if (isPresent)
 "present"
 
else "absent"
        lastOverrideReason = 
reason        
return overrideResult    
}    
override 
suspend 
fun closeSession(        sessionId: String,        cancel: Boolean    ): AttendanceResult<ClosedSession> {
        closeCallCount++
        lastCloseCancel = 
cancel        
return closeResult    
}
}

private 
data 
class CreateArgs(    
val subjectId: String,    
val classId: String,    
val shiftId: String,    
val groupId: String?,    
val latitude: Double,    
val longitude: Double,    
val accuracyMeters: Double?)

private 
fun scope(subjectId: String = "sub-1") = AttendanceScope(    classId = "cls-ty",    className = "TY - Information Technology",    semester = 5,    academicYear = "2026-27",    shiftId = "sh-first",    shiftName = "First Shift",    subjectId = subjectId,    subjectCode = "CS501",    subjectName = "Distributed Systems",    shiftWide = true,    offeringId = "off-1")

private 
fun snapshot() = AttendanceScopeSnapshot(    role = "cr",    isShiftScoped = true,    canStartAttendance = true,    canCorrectAttendance = true,    scopes = listOf(scope("sub-1"), scope("sub-2")))

private 
fun roster() = SessionRoster(    sessionId = "sess-1",    sessionCode = "XYZ789",    students = listOf(        RosterStudent("s1", "01", "Asha Patil"),        RosterStudent("s2", "02", "Rohan Shah"),        RosterStudent("s3", "03", "Meera Nair")    ))

private 
fun rosterPresent(studentId: String) = SessionRoster(    sessionId = "sess-1",    sessionCode = "XYZ789",    students = listOf(        RosterStudent("s1", "01", "Asha Patil"),        RosterStudent("s2", "02", "Rohan Shah"),        RosterStudent("s3", "03", "Meera Nair")    ).map {
 
if (it.studentId == studentId) it.copy(isPresent = true) 
else it 
})

private 
fun live(status: SessionStatus, present: Int, total: Int) =    AttendanceResult.Success(        LiveSessionState(            sessionId = "sess-1",            sessionCode = "XYZ789",            status = status,            timerSecondsLeft = 30,            overrideSecondsLeft = 600,            totalStudents = total,            presentCount = present,            attendees = emptyList()        )    )

private 
fun student(id: String, present: Boolean) = RosterStudent(    studentId = id,    rollNumber = id,    fullName = "Student $id",    isPresent = present)

private 
fun attendee(    id: String,    status: AttendanceMarkStatus,    markedAt: String? = null,    distance: Double? = null) = LiveAttendee(    studentId = id,    rollNumber = id,    fullName = "Student $id",    status = status,    markedAt = markedAt,    distanceMeters = distance)/** * Creating a session used to take a single reading and fail outright if it was worse * than 50m. That read as a fault even though the very next reading was often fine, so * these cover the retry-and-explain behaviour that replaced it. */
@OptIn(ExperimentalCoroutinesApi::class)

class AttendanceGpsRetryTest {
    
private 
val dispatcher = StandardTestDispatcher()
    
@Before    
fun setUp() = Dispatchers.setMain(dispatcher)
    
@After    
fun tearDown() = Dispatchers.resetMain()    /** Hands back a queued sequence of readings, repeating the last one forever. */    
private 
class SequenceLocation(
private 
val results: List<LocationResult>) : LocationSource {
        
var calls = 0            
private set        
override 
suspend 
fun currentLocation(): LocationResult =            
results[minOf(calls++, results.lastIndex)]    
}    
private 
fun accurate(meters: Double) =        LocationResult.Available(UserLocation(19.0760, 72.8777, meters))
    
@Test    
fun `a marginal first reading is retried and succeeds instead of erroring`() = runTest {
        
val location = 
SequenceLocation(listOf(accurate(95.0), accurate(120.0), accurate(28.0)))
        
val viewModel = 
AttendanceViewModel(FakeAttendanceRepository(), location)
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        runCurrent()        // Checked mid-flight: the wait has to be visible, otherwise the member is        
// left staring at a button that appears to have stopped working.        

val wait = 
viewModel.uiState.value.gpsWait        
assertNotNull("a marginal fix should put the screen into a visible wait", wait)
        assertEquals(95.0, wait!!.accuracyMeters!!, 0.01)
        assertEquals(1, wait.attempt)
        assertTrue("the wait should report time left", wait.secondsRemaining > 0)
        advanceUntilIdle()
        assertEquals(3, location.calls)
        assertEquals(AttendanceStep.CODE, viewModel.uiState.value.step)
        assertNull(viewModel.uiState.value.error)
        assertNull("the banner clears once the session opens", viewModel.uiState.value.gpsWait)    
}    
@Test    
fun `an accurate first reading is used immediately`() = runTest {
        
val location = 
SequenceLocation(listOf(accurate(12.0)))
        
val viewModel = 
AttendanceViewModel(FakeAttendanceRepository(), location)
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals("no retry is needed for a good fix", 1, location.calls)
        assertEquals(AttendanceStep.CODE, viewModel.uiState.value.step)    
}    
@Test    
fun `the wait is bounded and names the best reading when it gives up`() = runTest {
        
val location = 
SequenceLocation(listOf(accurate(300.0)))
        
val viewModel = 
AttendanceViewModel(FakeAttendanceRepository(), location)
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals(MAX_GPS_ATTEMPTS, location.calls)
        
val state = 
viewModel.uiState.value        
assertEquals(AttendanceStep.PICKER, state.step)
        assertNotNull(state.error)
        assertTrue(            "expected the closest reading in the message, got: ${state.error}",            state.error!!.contains("300m")        )
        assertNull("the wait banner must be cleared once it fails", state.gpsWait)    
}    
@Test    
fun `a reading with no accuracy is retried before giving up`() = runTest {
        
val location = 
SequenceLocation(            listOf(LocationResult.Available(UserLocation(19.0760, 72.8777, accuracyMeters = null)))        )
        
val viewModel = 
AttendanceViewModel(FakeAttendanceRepository(), location)
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals(MAX_GPS_ATTEMPTS, location.calls)
        assertEquals(AttendanceStep.PICKER, viewModel.uiState.value.step)
        assertNotNull(viewModel.uiState.value.error)    
}    
@Test    
fun `permission denial is not retried because waiting cannot help`() = runTest {
        
val location = 
SequenceLocation(listOf(LocationResult.PermissionDenied))
        
val viewModel = 
AttendanceViewModel(FakeAttendanceRepository(), location)
        viewModel.loadScopes()
        advanceUntilIdle()
        viewModel.selectScope(scope())
        viewModel.createSession()
        advanceUntilIdle()
        assertEquals(1, location.calls)
        assertEquals(            "Location permission is required to open an attendance session.",            viewModel.uiState.value.error        )
        assertNull(viewModel.uiState.value.gpsWait)    
}    
@Test    
fun `the fifty metre requirement is unchanged`() {
        // The retry loop makes the wait visible; it must not quietly relax the        
// geofence that the attendance records depend on.
        assertEquals(50.0, MAX_ACCURACY_METERS, 0.001)

}
}
