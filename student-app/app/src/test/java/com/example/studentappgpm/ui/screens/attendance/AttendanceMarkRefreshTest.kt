package com.example.studentappgpm.ui.screens.attendance

import com.example.studentappgpm.data.model.AttendanceData
import com.example.studentappgpm.data.model.AttendanceDateRecord
import com.example.studentappgpm.data.model.AttendanceMarkResult
import com.example.studentappgpm.data.model.AttendanceSummaryData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.AttendanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Cover for the refresh that follows a successful mark.
 *
 * With a whole class marking at once the analytics RPC can fail under load. That refresh
 * used to set the same errorMessage the screen renders as a full-screen red state, which
 * hid the "Present!" confirmation even though the attendance row was already written.
 * Students then tapped again, doubling the load on an already struggling backend.
 */
private fun attendanceData() = AttendanceData(
    subjectAttendanceList = emptyList(),
    dateRecords = emptyMap(),
    historyItems = emptyList(),
    summary = AttendanceSummaryData(
        totalClasses = 10,
        presentCount = 8,
        absentCount = 2,
        overallPercentage = 80
    )
)
@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceMarkRefreshTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class Fake(
        var loadResult: ResourceResult<AttendanceData> = ResourceResult.Success(attendanceData())
    ) : AttendanceRepository {
        var loadCalls = 0
            private set

        override suspend fun getAttendanceData(forceRefresh: Boolean): ResourceResult<AttendanceData> {
            loadCalls++
            return loadResult
        }

        override suspend fun getDateRecordsForSubject(subjectId: String):
            ResourceResult<List<AttendanceDateRecord>> = ResourceResult.Success(emptyList())

        override suspend fun markAttendance(
            sessionCode: String,
            latitude: Double?,
            longitude: Double?,
            accuracyMeters: Double?
        ): ResourceResult<AttendanceMarkResult> =
            ResourceResult.Success(AttendanceMarkResult(isSuccess = true, message = "Present!"))
    }

    @Test
    fun `a failed background refresh keeps the mark confirmed`() = runTest(dispatcher) {
        val vm = AttendanceViewModel(
            Fake(loadResult = ResourceResult.Error("Could not reach the server."))
        )
        advanceUntilIdle()

        // The refresh that follows a successful mark must not escalate to a full-screen
        // error, because the attendance row is already committed.
        vm.loadAttendanceData(forceRefresh = true, isBackgroundRefresh = true)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertNull("no full-screen error for a post-mark refresh", state.errorMessage)
        assertNotNull("the student should be told the summary is stale", state.refreshWarning)
        assertTrue(state.refreshWarning!!.contains("Marked successfully"))
        assertEquals(false, state.isLoading)
    }

    @Test
    fun `a successful background refresh clears the warning`() = runTest(dispatcher) {
        val vm = AttendanceViewModel(Fake())
        advanceUntilIdle()

        vm.loadAttendanceData(forceRefresh = true, isBackgroundRefresh = true)
        advanceUntilIdle()

        assertNull(vm.uiState.value.refreshWarning)
        assertNull(vm.uiState.value.errorMessage)
        assertNotNull(vm.uiState.value.attendanceData)
    }

    @Test
    fun `a foreground load failure still surfaces as a full-screen error`() = runTest(dispatcher) {
        // The background path must not soften genuine load failures: opening the screen
        // with no data should still tell the student clearly.
        val vm = AttendanceViewModel(
            Fake(loadResult = ResourceResult.Error("Cannot reach the server."))
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("Cannot reach the server.", state.errorMessage)
        assertNull(state.refreshWarning)
    }

    @Test
    fun `the background refresh does not blank data already on screen`() = runTest(dispatcher) {
        val repository = Fake()
        val vm = AttendanceViewModel(repository)
        advanceUntilIdle()
        val loaded = vm.uiState.value.attendanceData

        repository.loadResult = ResourceResult.Error("Could not reach the server.")
        vm.loadAttendanceData(forceRefresh = true, isBackgroundRefresh = true)
        advanceUntilIdle()

        assertEquals(loaded, vm.uiState.value.attendanceData)
    }
}