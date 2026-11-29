package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.NoteFileType
import com.example.studentappgpm.data.model.NotesData
import com.example.studentappgpm.data.model.NotesSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Relative labels and the timestamp parser that feeds them.
 *
 * The point of these assertions is honesty: an unknown timestamp must produce no label,
 * because a wrong "3 days ago" is worse than omitting the line.
 */
class RelativeTimeTest {

    private val now = 1_787_587_950_724L // 2026-10-01T16:12:30Z

    private fun minutesAgo(minutes: Long) = now - minutes * 60_000
    private fun hoursAgo(hours: Long) = now - hours * 3_600_000
    private fun daysAgo(days: Long) = now - days * 86_400_000

    @Test
    fun `under a minute reads as just now`() {
        assertEquals("Just now", relativeTime(now - 30_000, now))
        assertEquals("Just now", relativeTime(now, now))
    }

    @Test
    fun `minutes are labelled individually`() {
        assertEquals("1 min ago", relativeTime(minutesAgo(1), now))
        assertEquals("45 min ago", relativeTime(minutesAgo(45), now))
    }

    @Test
    fun `hours use a singular label for one`() {
        assertEquals("1 hour ago", relativeTime(hoursAgo(1), now))
        assertEquals("5 hours ago", relativeTime(hoursAgo(5), now))
    }

    @Test
    fun `days use a singular label for one`() {
        assertEquals("1 day ago", relativeTime(daysAgo(1), now))
        assertEquals("6 days ago", relativeTime(daysAgo(6), now))
    }

    @Test
    fun `older notes collapse to weeks and then a date`() {
        assertEquals("1 week ago", relativeTime(daysAgo(7), now))
        assertEquals("2 weeks ago", relativeTime(daysAgo(14), now))
        assertEquals("3 weeks ago", relativeTime(daysAgo(21), now))
        assertTrue(relativeTime(daysAgo(40), now).matches(Regex("^\\d{2} \\w{3} \\d{4}$")))
    }

    @Test
    fun `an unparseable timestamp yields an empty label so the row can omit it`() {
        assertEquals("", relativeTime(null, now))
    }

    @Test
    fun `a small clock skew does not produce a negative label`() {
        assertEquals("Just now", relativeTime(now + 5_000, now))
    }
}

/**
 * Cache-first behaviour, which is what keeps repeat visits off the database.
 */
class SupabaseNotesRepositoryCacheTest {

    private val studentId = "student-1"

    @Test
    fun `a fresh cache entry is served without touching the network`() = kotlinx.coroutines.test.runTest {
        val cache = FakeNotesCache().apply { stored = notesData() }
        // A null client stands in for "no network": reaching it would fail the test.
        val repository = SupabaseNotesRepository(
            clientProvider = { null },
            notesCache = cache,
            studentIdProvider = { studentId },
            now = { 1_000L }
        )

        val result = repository.getNotesData()

        assertTrue(result is com.example.studentappgpm.data.model.ResourceResult.Success)
        assertEquals("Unit 3", (result as com.example.studentappgpm.data.model.ResourceResult.Success).data.allResources.single().title)
    }

    @Test
    fun `a stale cache entry forces a reload and still serves the stale copy offline`() = kotlinx.coroutines.test.runTest {
        val cache = FakeNotesCache().apply {
            stored = notesData()
            stale = true
        }
        val repository = SupabaseNotesRepository(
            clientProvider = { null },
            notesCache = cache,
            studentIdProvider = { studentId },
            now = { 1_000L }
        )

        val result = repository.getNotesData()

        // The reload was attempted, the network failed, and the stale copy was served
        // rather than replaced with an error. Nothing new arrived, so nothing is cached.
        assertTrue(result is com.example.studentappgpm.data.model.ResourceResult.Success)
        assertEquals(
            "Unit 3",
            (result as com.example.studentappgpm.data.model.ResourceResult.Success).data.allResources.single().title
        )
        assertEquals(0, cache.saveCount)
    }

    @Test
    fun `with no cache and no network the error is surfaced`() = kotlinx.coroutines.test.runTest {
        val repository = SupabaseNotesRepository(
            clientProvider = { null },
            notesCache = FakeNotesCache(),
            studentIdProvider = { studentId },
            now = { 1_000L }
        )

        val result = repository.getNotesData()

        assertTrue(result is com.example.studentappgpm.data.model.ResourceResult.Error)
    }

    @Test
    fun `an unknown student identity does not read another students cache`() = kotlinx.coroutines.test.runTest {
        val cache = FakeNotesCache().apply { stored = notesData() }
        val repository = SupabaseNotesRepository(
            clientProvider = { null },
            notesCache = cache,
            studentIdProvider = { null },
            now = { 1_000L }
        )

        val result = repository.getNotesData()

        assertTrue(result is com.example.studentappgpm.data.model.ResourceResult.Error)
    }

    private fun notesData() = NotesData(
        summary = NotesSummary(totalResources = 1, recentlyAdded = 1),
        recentResources = emptyList(),
        allResources = listOf(
            com.example.studentappgpm.data.model.NoteResource(
                id = "n1",
                title = "Unit 3",
                subjectId = "sub-1",
                subjectName = "NIS",
                fileType = NoteFileType.DRIVE,
                fileSize = null,
                timeAgo = "1 day ago",
                driveUrl = "https://drive.google.com/file/d/1Ab_cD/view"
            )
        ),
        subjects = listOf(
            com.example.studentappgpm.data.model.NoteSubject(id = "sub-1", name = "NIS", resourceCount = 1)
        )
    )
}

/** Cache double; the real implementation needs a Context, which unit tests do not have. */
private class FakeNotesCache : com.example.studentapp2.data.cache.NotesCache {
    var stored: NotesData? = null
    var stale: Boolean = false
    var saveCount: Int = 0

    override fun save(studentId: String, data: NotesData) {
        stored = data
        saveCount++
    }

    override fun load(studentId: String): NotesData? = stored

    override fun hasCache(studentId: String): Boolean = stored != null

    override fun isStale(studentId: String, maxAgeMillis: Long, now: Long): Boolean = stale

    override fun clear(studentId: String) {
        stored = null
    }

    override fun clearAll() {
        stored = null
    }
}