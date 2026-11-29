package com.example.mygpmadmin.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Runs a block at most once per successful completion per app session, collapsing
 * concurrent callers onto the first in-flight attempt.
 *
 * A staff member's assignments and timetable cannot change while the app is running,
 * so once a load succeeds the cached copy is reused and the queries are not repeated.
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
     * A failed attempt deliberately does not retire the run. It used to, which silently
     * killed the dashboard's "Try again" button: the first failure consumed the only
     * attempt, so every retry short-circuited to the same unrecoverable error and the
     * schedule could never recover without restarting the app.
     */
    suspend fun <T> runOnce(block: suspend () -> T): T? {
        // Fast path outside the lock: avoids queueing every navigation behind a
        // revalidation that is already in progress.
        if (completed) return null
        return mutex.withLock {
            if (completed) {
                null
            } else {
                try {
                    val value = block()
                    // Only a result that arrived retires the single run.
                    completed = true
                    value
                } catch (cancellation: CancellationException) {
                    // Never swallowed: this would break structured concurrency and let a
                    // cancelled screen keep its coroutine alive.
                    throw cancellation
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
}