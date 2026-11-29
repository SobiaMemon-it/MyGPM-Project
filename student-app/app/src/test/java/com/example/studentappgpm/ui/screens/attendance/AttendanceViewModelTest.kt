package com.example.studentappgpm.ui.screens.attendance

import com.example.studentappgpm.data.model.AttendanceData
import com.example.studentappgpm.data.model.AttendanceDateRecord
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.AttendanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
import java.util.Calendar

/**
 * Regression cover for the calendar's honesty.
 *
 * An earlier build filled months that had no attendance rows with a synthetic ~85%
 * present pattern derived from `subjectId.hashCode()`, and rendered it as real marks.
 * These tests pin the corrected behaviour: only rows the database actually returned are
 * shown, and an empty month is reported as empty.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a month with real records shows exactly those records`() = runTest(dispatcher) {
        val now = Calendar.getInstance()
        val month = now.get(Calendar.MONTH) + 1
        val year = now.get(Calendar.YEAR)

        val records = listOf(
            record(3, month, year),
            record(4, month, year),
            record(10, month, year)
        )
        val viewModel = loadedViewModel(records)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.currentDateRecords.size)
        assertEquals(listOf(3, 4, 10), state.currentDateRecords.map { it.day })
        assertFalse(state.hasNoRecordsForMonth)
    }

    @Test
    fun `a month with no records is reported empty rather than filled in`() = runTest(dispatcher) {
        // Data exists, but all of it belongs to a different month.
        val other = Calendar.getInstance().apply { set(Calendar.MONTH, 0) }
        val viewModel = loadedViewModel(listOf(record(5, other.get(Calendar.MONTH) + 1, other.get(Calendar.YEAR))))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("no invented records may appear", state.currentDateRecords.isEmpty())
        assertTrue(state.hasNoRecordsForMonth)
    }

    @Test
    fun `an entirely empty dataset produces an empty calendar`() = runTest(dispatcher) {
        val viewModel = loadedViewModel(emptyList())
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.currentDateRecords.isEmpty())
        assertTrue(state.hasNoRecordsForMonth)
    }

    @Test
    fun `every displayed record came from the database`() = runTest(dispatcher) {
        val realDays = listOf(2, 9, 16, 23)
        val now = Calendar.getInstance()
        val month = now.get(Calendar.MONTH) + 1
        val year = now.get(Calendar.YEAR)

        val viewModel = loadedViewModel(realDays.map { record(it, month, year) })
        advanceUntilIdle()

        // Every day shown must be one the database supplied; nothing may be interpolated.
        assertEquals(realDays.sorted(), viewModel.uiState.value.currentDateRecords.map { it.day }.sorted())
    }

    @Test
    fun `the status of a shown record is preserved`() = runTest(dispatcher) {
        val now = Calendar.getInstance()
        val month = now.get(Calendar.MONTH) + 1
        val year = now.get(Calendar.YEAR)

        val viewModel = loadedViewModel(
            listOf(
                record(7, month, year, com.example.studentappgpm.data.model.AttendanceStatus.ABSENT),
                record(8, month, year, com.example.studentappgpm.data.model.AttendanceStatus.PRESENT)
            )
        )
        advanceUntilIdle()

        val byDay = viewModel.uiState.value.currentDateRecords.associateBy { it.day }
        assertEquals(
            com.example.studentappgpm.data.model.AttendanceStatus.ABSENT,
            byDay.getValue(7).status
        )
        assertEquals(
            com.example.studentappgpm.data.model.AttendanceStatus.PRESENT,
            byDay.getValue(8).status
        )
    }

    @Test
    fun `navigating to another month re-evaluates emptiness for that month`() = runTest(dispatcher) {
        val viewModel = loadedViewModel(emptyList())
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasNoRecordsForMonth)

        viewModel.nextMonth()
        advanceUntilIdle()

        // Still empty, and still honestly reported as such.
        assertTrue(viewModel.uiState.value.currentDateRecords.isEmpty())
        assertTrue(viewModel.uiState.value.hasNoRecordsForMonth)
    }

    @Test
    fun `selecting a subject with no records yields an empty calendar`() = runTest(dispatcher) {
        val now = Calendar.getInstance()
        val month = now.get(Calendar.MONTH) + 1
        val year = now.get(Calendar.YEAR)

        val viewModel = loadedViewModel(
            mapOf(
                "sub-a" to listOf(record(5, month, year))
            )
        )
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.hasNoRecordsForMonth)

        viewModel.selectSubjectForDateWise("sub-with-no-records")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.currentDateRecords.isEmpty())
        assertTrue(viewModel.uiState.value.hasNoRecordsForMonth)
    }

    @Test
    fun `a repository failure surfaces an error and no calendar data`() = runTest(dispatcher) {
        val viewModel = AttendanceViewModel(FailingAttendanceRepository())
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.errorMessage)
        assertTrue(state.currentDateRecords.isEmpty())
        assertFalse(state.isLoading)
    }

    @Test
    fun `resetSessionState clears the code without touching the calendar`() = runTest(dispatcher) {
        val now = Calendar.getInstance()
        val month = now.get(Calendar.MONTH) + 1
        val year = now.get(Calendar.YEAR)
        val viewModel = loadedViewModel(listOf(record(5, month, year)))
        advanceUntilIdle()

        viewModel.updateSessionCode("AB12CD")
        viewModel.resetSessionState()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.sessionCode)
        assertNull(state.sessionMessage)
        assertEquals(1, state.currentDateRecords.size)
    }

    // -----------------------------------------------------------------------

    private suspend fun TestScope.loadedViewModel(
        records: List<AttendanceDateRecord>
    ): AttendanceViewModel = loadedViewModel(mapOf("sub-a" to records))

    private suspend fun TestScope.loadedViewModel(
        recordsBySubject: Map<String, List<AttendanceDateRecord>>
    ): AttendanceViewModel = AttendanceViewModel(StubAttendanceRepository(recordsBySubject))
        .also { advanceUntilIdle() }

    private fun record(
        day: Int,
        month: Int,
        year: Int,
        status: com.example.studentappgpm.data.model.AttendanceStatus =
            com.example.studentappgpm.data.model.AttendanceStatus.PRESENT
    ) = AttendanceDateRecord(day = day, month = month, year = year, status = status)
}

private class StubAttendanceRepository(
    private val recordsBySubject: Map<String, List<AttendanceDateRecord>>
) : AttendanceRepository {

    override suspend fun getAttendanceData(forceRefresh: Boolean): ResourceResult<AttendanceData> =
        ResourceResult.Success(
            AttendanceData(
                subjectAttendanceList = emptyList(),
                dateRecords = recordsBySubject,
                historyItems = emptyList(),
                summary = com.example.studentappgpm.data.model.AttendanceSummaryData(0, 0, 0, 0)
            )
        )

    override suspend fun getDateRecordsForSubject(
        subjectId: String
    ): ResourceResult<List<AttendanceDateRecord>> =
        ResourceResult.Success(recordsBySubject[subjectId].orEmpty())

    override suspend fun markAttendance(
        sessionCode: String,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Double?
    ): ResourceResult<com.example.studentappgpm.data.model.AttendanceMarkResult> =
        ResourceResult.Error("not used in these tests")
}

private class FailingAttendanceRepository : AttendanceRepository {
    override suspend fun getAttendanceData(forceRefresh: Boolean): ResourceResult<AttendanceData> =
        ResourceResult.Error("offline")

    override suspend fun getDateRecordsForSubject(
        subjectId: String
    ): ResourceResult<List<AttendanceDateRecord>> = ResourceResult.Error("offline")

    override suspend fun markAttendance(
        sessionCode: String,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Double?
    ): ResourceResult<com.example.studentappgpm.data.model.AttendanceMarkResult> =
        ResourceResult.Error("offline")
}
