package com.example.mygpmadmin.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.StandardTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class OncePerSessionTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `block runs on the first successful call only`() = runTest {
        val guard = OncePerSession()
        var calls = 0

        assertEquals("first", guard.runOnce { calls++; "first" })
        assertNull(guard.runOnce { calls++; "second" })
        assertNull(guard.runOnce { calls++; "third" })

        assertEquals(1, calls)
        assertTrue(guard.hasRun)
    }

    @Test
    fun `a failure does not retire the run so Try again can recover`() = runTest {
        // Regression: the single attempt was consumed before the block ran, so one
        // failure made every later retry short-circuit and the dashboard could never
        // recover without an app restart.
        val guard = OncePerSession()
        var calls = 0

        assertNull(guard.runOnce { calls++; error("network down") })
        assertFalse("a failure must leave the attempt available", guard.hasRun)

        assertEquals("recovered", guard.runOnce { calls++; "recovered" })
        assertTrue(guard.hasRun)
        assertEquals(2, calls)

        // Once it has succeeded, it is retired for the rest of the session.
        assertNull(guard.runOnce { calls++; "again" })
        assertEquals(2, calls)
    }

    @Test
    fun `repeated failures keep the door open`() = runTest {
        val guard = OncePerSession()

        repeat(3) { assertNull(guard.runOnce { error("still offline") }) }
        assertFalse(guard.hasRun)

        assertEquals("late success", guard.runOnce { "late success" })
    }

    @Test
    fun `navigation after a success reuses the cache instead of querying again`() = runTest {
        val guard = OncePerSession()
        var queries = 0

        repeat(5) { guard.runOnce { queries++ } }

        assertEquals(1, queries)
    }

    @Test
    fun `concurrent callers collapse onto a single run`() = runTest {
        val guard = OncePerSession()
        var calls = 0

        val results = (1..8).map { async { guard.runOnce { calls++; it } } }.awaitAll()

        assertEquals(1, calls)
        assertEquals(1, results.count { it != null })
    }

    @Test
    fun `cancellation propagates instead of being swallowed as a failure`() = runTest {
        val guard = OncePerSession()

        val thrown = runCatching {
            guard.runOnce { throw CancellationException("cancelled") }
        }.exceptionOrNull()

        assertTrue("cancellation must not be swallowed", thrown is CancellationException)
        assertFalse("a cancellation is not a completed run", guard.hasRun)
    }
}
/**
 * The schedule cache is keyed per day, so the single-flight guard has to be too. These
 * cover the wiring that was wrong when one guard was shared across the whole session.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SupabaseStaffScheduleRepositoryGuardTest {

    private fun repository() = SupabaseStaffScheduleRepository(
        clientProvider = { null },
        cache = null
    )

    @Test
    fun `each day gets its own guard`() = runTest {
        val repo = repository()

        val monday = repo.guardFor(1)
        val tuesday = repo.guardFor(2)

        // Regression: a single shared guard meant that once "Today" loaded, tapping
        // another day found nothing cached and was refused by the retired guard, so the
        // day chip could never load.
        assertFalse("Monday and Tuesday must not share a guard", monday === tuesday)
    }

    @Test
    fun `the same day reuses its guard`() = runTest {
        val repo = repository()

        assertTrue(repo.guardFor(3) === repo.guardFor(3))
    }

    @Test
    fun `loading one day does not block another day from fetching`() = runTest {
        val repo = repository()

        var mondayFetches = 0
        var tuesdayFetches = 0

        repo.guardFor(1).runOnce { mondayFetches++ }
        repo.guardFor(2).runOnce { tuesdayFetches++ }

        assertEquals(1, mondayFetches)
        assertEquals(1, tuesdayFetches)

        // And revisiting Monday is still a local read.
        repo.guardFor(1).runOnce { mondayFetches++ }
        assertEquals(1, mondayFetches)
    }
}
