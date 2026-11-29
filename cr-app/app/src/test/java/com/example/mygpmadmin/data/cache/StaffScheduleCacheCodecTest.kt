package com.example.mygpmadmin.data.cache

import com.example.mygpmadmin.data.model.StaffScheduleEntry
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The cache encodes through its own serializable wire type, because the domain model is
 * not @Serializable. Encoding it directly threw at runtime and was swallowed, so the
 * cache silently stayed empty and every repeat visit fell through to a network call.
 */
class StaffScheduleCacheCodecTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun entry(
        id: String,
        day: Int = 1,
        start: String = "10:00",
        subject: String = "Cloud Computing"
    ) = StaffScheduleEntry(
        id = id,
        dayOfWeek = day,
        startTime = start,
        endTime = "12:00",
        subjectName = subject,
        room = "Room 210",
        className = "TY - Information Technology",
        shiftName = "Second Shift",
        isPractical = true
    )

    @Test
    fun `entries survive a save and load round trip through the wire type`() {
        val entries = listOf(
            entry("a", start = "10:00", subject = "Cloud Computing"),
            entry("b", start = "13:30", subject = "MOOC Course")
        )

        val payload = json.encodeToString(entries.map { it.toCached() })
        assertNotNull(payload)

        val decoded = json.decodeFromString<List<CachedScheduleEntry>>(payload).map { it.toEntry() }

        assertEquals(entries, decoded)
    }

    @Test
    fun `every field survives, including the practical flag and room`() {
        val original = entry("only", day = 6)

        val payload = json.encodeToString(listOf(original.toCached()))
        val decoded = json.decodeFromString<List<CachedScheduleEntry>>(payload).map { it.toEntry() }

        assertEquals(original.id, decoded[0].id)
        assertEquals(original.dayOfWeek, decoded[0].dayOfWeek)
        assertEquals(original.startTime, decoded[0].startTime)
        assertEquals(original.endTime, decoded[0].endTime)
        assertEquals(original.subjectName, decoded[0].subjectName)
        assertEquals(original.room, decoded[0].room)
        assertEquals(original.className, decoded[0].className)
        assertEquals(original.shiftName, decoded[0].shiftName)
        assertEquals(original.isPractical, decoded[0].isPractical)
    }

    @Test
    fun `an empty day round trips as empty rather than as missing`() {
        // An empty list is a real answer ("nothing booked") and must not be confused
        // with an absent cache entry.
        val payload = json.encodeToString(emptyList<CachedScheduleEntry>())

        assertEquals(emptyList<StaffScheduleEntry>(), json.decodeFromString<List<CachedScheduleEntry>>(payload).map { it.toEntry() })
    }
}