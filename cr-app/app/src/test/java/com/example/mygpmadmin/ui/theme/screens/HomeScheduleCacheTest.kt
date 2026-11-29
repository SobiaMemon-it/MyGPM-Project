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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The dashboard timetable used to be fetched from the cloud on every screen entry and
 * every day-chip change. These cover the cache-first behaviour that replaced it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeScheduleCacheTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun entry(id: String) = StaffScheduleEntry(
        id = id,
        dayOfWeek = 1,
        startTime = "09:30",
        endTime = "10:30",
        subjectName = "NIS",
        room = "Room 204",
        className = "TY - IT",
        shiftName = "Second Shift"
    )

    private class FakeRepository(
        var cached: List<StaffScheduleEntry>? = null,
        var networkResult: ScheduleResult<List<StaffScheduleEntry>> =
            ScheduleResult.Success(emptyList())
    ) : StaffScheduleRepository {
        var networkCalls = 0
            private set
        var cachedReads = 0
            private set

        override fun loadCachedSchedule(filter: ScheduleDayFilter): List<StaffScheduleEntry>? {
            cachedReads++
            return cached
        }

        override suspend fun loadSchedule(filter: ScheduleDayFilter): ScheduleResult<List<StaffScheduleEntry>> {
            networkCalls++
            return networkResult
        }
    }

    @Test
    fun `cached lectures are shown before the network answers`() = runTest {
        val repository = FakeRepository(cached = listOf(entry("cached-1")))
        val vm = HomeViewModel(repository)

        // Asserted with no advanceUntilIdle: the cache must have painted synchronously,
        // so the schedule is on screen while the request is still in flight.
        assertEquals(listOf("cached-1"), vm.uiState.value.entries.map { it.id })
        assertFalse("cache should avoid a blocking spinner", vm.uiState.value.isLoadingSchedule)
        assertEquals(0, repository.networkCalls)

        vm.onScreenEntered()
        advanceUntilIdle()
        assertEquals(1, repository.networkCalls)
    }

    @Test
    fun `with no cache the loading state is kept until the network responds`() = runTest {
        val repository = FakeRepository(
            cached = null,
            networkResult = ScheduleResult.Success(listOf(entry("fresh")))
        )
        val vm = HomeViewModel(repository)

        assertTrue("first run must still show a loading state", vm.uiState.value.isLoadingSchedule)
        assertTrue(vm.uiState.value.entries.isEmpty())

        vm.onScreenEntered()
        advanceUntilIdle()

        assertEquals(listOf("fresh"), vm.uiState.value.entries.map { it.id })
    }

    @Test
    fun `switching day reads the cache instead of blanking the card`() = runTest {
        val repository = FakeRepository(cached = listOf(entry("mon")))
        val vm = HomeViewModel(repository)

        vm.onDaySelected(ScheduleDayFilter.Monday)

        // Checked before the network answers: the point is that the day chip never
        // blanks the card, because the day is a local cache read.
        assertEquals(listOf("mon"), vm.uiState.value.entries.map { it.id })
        assertFalse(vm.uiState.value.isLoadingSchedule)

        // The response still wins once it arrives.
        advanceUntilIdle()
        assertEquals(1, repository.networkCalls)
    }

    @Test
    fun `a network failure keeps cached lectures on screen`() = runTest {
        val repository = FakeRepository(
            cached = listOf(entry("cached-1")),
            networkResult = ScheduleResult.Failure("Cannot reach the server.")
        )
        val vm = HomeViewModel(repository)

        vm.onScreenEntered()
        advanceUntilIdle()

        // Losing the timetable to an error banner is worse than showing slightly stale
        // lectures, so the cached copy must survive the failure.
        assertEquals(listOf("cached-1"), vm.uiState.value.entries.map { it.id })
        assertEquals("Cannot reach the server.", vm.uiState.value.scheduleError)
    }

    @Test
    fun `network results replace the cached lectures`() = runTest {
        val repository = FakeRepository(
            cached = listOf(entry("cached-1")),
            networkResult = ScheduleResult.Success(listOf(entry("fresh-1"), entry("fresh-2")))
        )
        val vm = HomeViewModel(repository)

        vm.onScreenEntered()
        advanceUntilIdle()

        assertEquals(listOf("fresh-1", "fresh-2"), vm.uiState.value.entries.map { it.id })
        assertEquals(null, vm.uiState.value.scheduleError)
    }
}