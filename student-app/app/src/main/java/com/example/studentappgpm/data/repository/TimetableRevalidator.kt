package com.example.studentappgpm.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Runs a block at most once per successful completion per app session, collapsing
 * concurrent callers onto the first in-flight attempt.
 *
 * A student's class/shift and weekly timetable cannot change while the app is running,
 * so one successful fetch per session is enough and later visits read the cache.
 */
internal class OncePerSession {
    private val mutex = Mutex()

    @Volatile
    private var completed = false

    val hasRun: Boolean get() = completed

    /**
     * Invokes [block] only on the first *successful* call for this session, and returns
     * its result. Later calls return null immediately without touching the network.
     *
     * A failed attempt deliberately does not retire the run. It used to, which meant a
     * student who launched on weak college WiFi got an empty timetable for the rest of
     * the session with no way to recover short of force-closing the app. Retiring only on
     * success means the timetable self-heals on the next visit instead.
     */
    suspend fun <T> runOnce(block: suspend () -> T): T? {
        // Fast path outside the lock: avoids queueing every tab visit behind a
        // revalidation that is already in progress.
        if (completed) return null
        return mutex.withLock {
            if (completed) {
                null
            } else {
                try {
                    val value = block()
                    // Only a result that actually arrived retires the single run.
                    completed = true
                    value
                } catch (cancellation: CancellationException) {
                    // Never swallowed: this breaks structured concurrency and leaves a
                    // cancelled screen's coroutine alive.
                    throw cancellation
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
}
