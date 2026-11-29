package com.example.studentapp2.data.cache

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class TimetableCacheTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `serialize and deserialize cached timetable entries`() {
        val entries = listOf(
            CachedTimetableEntry(
                id = "entry-1",
                dayOfWeek = 1,
                startTime = "08:00 AM",
                endTime = "10:00 AM",
                subjectName = "Cloud Computing",
                room = "Room 210",
                entryType = "lecture",
                dotColorHex = 0xFF8B5CF6L
            ),
            CachedTimetableEntry(
                id = "entry-2",
                dayOfWeek = 1,
                startTime = "10:00 AM",
                endTime = "11:00 AM",
                subjectName = "Mobile Application Development",
                room = "CET Lab",
                entryType = "practical",
                dotColorHex = 0xFF10B981L
            )
        )

        val encoded = json.encodeToString(entries)
        assertNotNull(encoded)

        val decoded = json.decodeFromString<List<CachedTimetableEntry>>(encoded)
        assertEquals(2, decoded.size)
        assertEquals("entry-1", decoded[0].id)
        assertEquals("Cloud Computing", decoded[0].subjectName)
        assertEquals("Room 210", decoded[0].room)
        assertEquals("CET Lab", decoded[1].room)
        assertEquals("practical", decoded[1].entryType)
    }

    @Test
    fun `filter cached timetable entries by day of week`() {
        val entries = listOf(
            CachedTimetableEntry(
                id = "mon-1",
                dayOfWeek = 1,
                startTime = "08:00 AM",
                endTime = "10:00 AM",
                subjectName = "Cloud Computing",
                room = "Room 210"
            ),
            CachedTimetableEntry(
                id = "thu-1",
                dayOfWeek = 4,
                startTime = "08:00 AM",
                endTime = "10:00 AM",
                subjectName = "Network and Information Security",
                room = "Room 210"
            )
        )

        val mondayItems = entries.filter { it.dayOfWeek == 1 }
        val thursdayItems = entries.filter { it.dayOfWeek == 4 }

        assertEquals(1, mondayItems.size)
        assertEquals("Cloud Computing", mondayItems[0].subjectName)

        assertEquals(1, thursdayItems.size)
        assertEquals("Network and Information Security", thursdayItems[0].subjectName)
    }
}
