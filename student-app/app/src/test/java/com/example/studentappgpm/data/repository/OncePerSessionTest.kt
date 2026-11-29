package com.example.studentappgpm.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OncePerSessionTest {

    @Test
    fun `block runs on the first call only`() = runTest {
        val guard = OncePerSession()
        var calls = 0

        assertEquals("first", guard.runOnce { calls++; "first" })
        assertNull(guard.runOnce { calls++; "second" })
        assertNull(guard.runOnce { calls++; "third" })

        assertEquals(1, calls)
    }

    @Test
    fun `dashboard revisits reuse the first result without re-running the block`() = runTest {
        // This is the tab-navigation case: the same repository instance is asked for
        // data repeatedly and must not re-issue the timetable query each time.
        val guard = OncePerSession()
        var queries = 0

        val results = (1..5).map { guard.runOnce { queries++; it } }

        assertEquals(listOf(1, null, null, null, null), results)
        assertEquals(1, queries)
    }

    @Test
    fun `concurrent callers collapse onto a single run`() = runTest {
        val guard = OncePerSession()
        var calls = 0

        val results = (1..8).map {
            async { guard.runOnce { calls++; it } }
        }.awaitAll()

        assertEquals(1, calls)
        assertEquals(1, results.count { it != null })
    }

    @Test
    fun `a failed attempt leaves the run available so the timetable can self-heal`() = runTest {
        // Regression: the attempt used to be consumed before the block ran, so a student
        // who launched on weak WiFi saw an empty timetable for the whole session with no
        // way to recover except force-closing the app.
        val guard = OncePerSession()
        var calls = 0

        assertNull(guard.runOnce { calls++; error("weak network") })
        assertFalse("a failure must not retire the attempt", guard.hasRun)

        assertEquals("recovered", guard.runOnce { calls++; "recovered" })
        assertTrue(guard.hasRun)
        assertEquals(2, calls)

        // Once it has succeeded, it stays retired for the rest of the session.
        assertNull(guard.runOnce { calls++; "again" })
        assertEquals(2, calls)
    }

    @Test
    fun `repeated failures keep retrying available`() = runTest {
        val guard = OncePerSession()

        repeat(3) { assertNull(guard.runOnce { error("still offline") }) }
        assertFalse(guard.hasRun)

        assertEquals("late success", guard.runOnce { "late success" })
    }

    @Test
    fun `cancellation propagates instead of being swallowed`() = runTest {
        val guard = OncePerSession()

        val thrown = runCatching {
            guard.runOnce { throw CancellationException("cancelled") }
        }.exceptionOrNull()

        assertTrue("cancellation must not be swallowed", thrown is CancellationException)
        assertFalse(guard.hasRun)
    }

    @Test
    fun `hasRun is false before the first call and true afterwards`() = runTest {
        val guard = OncePerSession()
        assertFalse(guard.hasRun)

        guard.runOnce { "value" }

        assertTrue(guard.hasRun)
    }
}
