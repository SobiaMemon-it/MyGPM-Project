package com.example.mygpmadmin.ui.theme.screens

import com.example.mygpmadmin.data.model.ScheduleDayFilter
import com.example.mygpmadmin.data.model.StaffScheduleEntry
import com.example.mygpmadmin.data.repository.ScheduleResult
import com.example.mygpmadmin.data.repository.StaffScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun entry(id: String, start: String) = StaffScheduleEntry(
        id = id,
        dayOfWeek = 1,
        startTime = start,
        endTime = "10:00",
        subjectName = "NIS",
        room = "Room 204",
        className = "TY - IT",
        shiftName = "Second Shift"
    )

    private fun viewModelOf(
        vararg entries: StaffScheduleEntry,
        failure: String? = null
    ): HomeViewModel {
        val requested = mutableListOf<ScheduleDayFilter>()
        val vm = HomeViewModel(
            object : StaffScheduleRepository {
                override suspend fun loadSchedule(filter: ScheduleDayFilter): ScheduleResult<List<StaffScheduleEntry>> {
                    requested += filter
                    return if (failure != null) {
                        ScheduleResult.Failure(failure)
                    } else {
                        ScheduleResult.Success(entries.toList())
                    }
                }
            }
        )
        lastRequested = requested
        return vm
    }

    private var lastRequested: MutableList<ScheduleDayFilter> = mutableListOf()

    @Test
    fun openingTheScreenLoadsTodaysLectures() = runTest(dispatcher) {
        val vm = viewModelOf(entry("1", "09:30"), entry("2", "11:30"))
        vm.onScreenEntered()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(listOf("1", "2"), state.entries.map { it.id })
        assertEquals(ScheduleDayFilter.Today, state.selectedDay)
        assertFalse(state.isLoadingSchedule)
        assertNull(state.scheduleError)
    }

    @Test
    fun todayResolvesAgainstTheDeviceClock() {
        val cal = Calendar.getInstance()
        val expected = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> 7
            else -> cal.get(Calendar.DAY_OF_WEEK) - 1
        }
        assertEquals(expected, ScheduleDayFilter.resolve(ScheduleDayFilter.Today))
    }

    @Test
    fun anExplicitDayResolvesToItsPostgresDayNumber() {
        // Postgres uses 1 = Monday ... 7 = Sunday.
        assertEquals(1, ScheduleDayFilter.resolve(ScheduleDayFilter.Monday))
        assertEquals(6, ScheduleDayFilter.resolve(ScheduleDayFilter.Saturday))
        assertEquals(7, ScheduleDayFilter.resolve(ScheduleDayFilter.Sunday))
    }

    @Test
    fun noLecturesIsAnEmptyStateRatherThanAnError() = runTest(dispatcher) {
        val vm = viewModelOf()
        vm.onScreenEntered()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.isEmpty)
        assertNull(state.scheduleError)
        assertEquals(emptyList<StaffScheduleEntry>(), state.entries)
    }

    @Test
    fun aFailureIsSurfacedAndRetried() = runTest(dispatcher) {
        val vm = viewModelOf(failure = "Cannot reach the server.")
        vm.onScreenEntered()
        advanceUntilIdle()
        assertEquals("Cannot reach the server.", vm.uiState.value.scheduleError)

        vm.retry()
        advanceUntilIdle()
        assertEquals(2, lastRequested.size)
    }

    @Test
    fun pickingADayAsksTheRepositoryForThatDay() = runTest(dispatcher) {
        val vm = viewModelOf(entry("1", "09:30"))
        vm.onScreenEntered()
        advanceUntilIdle()

        vm.onDaySelected(ScheduleDayFilter.Wednesday)
        advanceUntilIdle()

        assertEquals(ScheduleDayFilter.Wednesday, vm.uiState.value.selectedDay)
        assertEquals(ScheduleDayFilter.Wednesday, lastRequested.last())
    }

    @Test
    fun reopeningTheScreenRefetchesSoTheTimetableIsNotStale() = runTest(dispatcher) {
        val vm = viewModelOf(entry("1", "09:30"))
        vm.onScreenEntered()
        advanceUntilIdle()
        vm.onScreenEntered()
        advanceUntilIdle()

        // The timetable changes between visits, so a load captured when the nav graph was
        // built would show yesterday's lectures.
        assertEquals(2, lastRequested.size)
    }
}

class HomeGreetingTest {

    @Test
    fun `dashboard greeting follows the time of day instead of always saying morning`() {
        // Regression: the dashboard hardcoded "Good morning", so an evening visit
        // greeted the member as though it were dawn.
        assertEquals("Good morning", greetingForHour(5))
        assertEquals("Good morning", greetingForHour(9))
        assertEquals("Good morning", greetingForHour(11))
        assertEquals("Good afternoon", greetingForHour(12))
        assertEquals("Good afternoon", greetingForHour(16))
        assertEquals("Good evening", greetingForHour(17))
        assertEquals("Good evening", greetingForHour(21))
    }

    @Test
    fun `small hours fall back to a neutral greeting`() {
        assertEquals("Hey", greetingForHour(0))
        assertEquals("Hey", greetingForHour(4))
        assertEquals("Hey", greetingForHour(22))
        assertEquals("Hey", greetingForHour(23))
    }

    @Test
    fun `greeting boundaries are contiguous with no gap or overlap`() {
        // Every hour of the day must map to exactly one bucket.
        (0..23).forEach { hour ->
            assertTrue(
                "hour $hour produced an unexpected greeting",
                greetingForHour(hour) in setOf("Good morning", "Good afternoon", "Good evening", "Hey")
            )
        }
    }
}
