package com.example.studentappgpm.data.repository

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the `public.resources` row shape this app decodes.
 *
 * Decoding runs under kotlinx' strict defaults, so a test fails when the server sends a
 * column the DTO does not declare, and when the DTO declares a column the server does not
 * send. Drift in either direction surfaces without a running backend.
 *
 * The payload is the full row captured from the hosted project, including the columns
 * this feature never reads, because `select()` returns all of them.
 */
class NotesPayloadContractTest {

    private val json = Json {}

    private val fullResourcePayload = """
        {
          "id": "7829b854-b475-42e7-b6d4-3f91403aec2c",
          "subject_id": "19b32dc4-0764-4873-83cd-2b3a4a9b2980",
          "uploaded_by": "8775ea84-8faf-5317-af6f-623ebd84ebda",
          "subject_offering_id": "e5b8f4bb-5f3d-4f04-8a4d-4cb89bfb1a3b",
          "title": "NIS Unit 3 - Cryptography Notes",
          "storage_path": "external_drive",
          "resource_type": "note",
          "description": "RSA and AES, read before the lab",
          "drive_url": "https://drive.google.com/file/d/1Ab_cD/view",
          "is_pinned": false,
          "published_at": null,
          "archived_at": null,
          "updated_at": "2026-10-01T16:12:30.724407+00:00",
          "created_at": "2026-10-01T16:12:30.724407+00:00"
        }
    """.trimIndent()

    private val subjectPayload = """
        { "id": "19b32dc4-0764-4873-83cd-2b3a4a9b2980", "name": "Network Information & Security" }
    """.trimIndent()

    @Test
    fun fullResourceRowDecodesUnderStrictDefaults() {
        val row = json.decodeFromString<ResourceRow>(fullResourcePayload)

        assertEquals("7829b854-b475-42e7-b6d4-3f91403aec2c", row.id)
        assertEquals("19b32dc4-0764-4873-83cd-2b3a4a9b2980", row.subjectId)
        assertEquals("8775ea84-8faf-5317-af6f-623ebd84ebda", row.uploadedBy)
        assertEquals("NIS Unit 3 - Cryptography Notes", row.title)
        assertEquals("external_drive", row.storagePath)
        assertEquals("note", row.resourceType)
        assertEquals("RSA and AES, read before the lab", row.description)
        assertEquals("https://drive.google.com/file/d/1Ab_cD/view", row.driveUrl)
        assertEquals(false, row.isPinned)
        assertNull(row.archivedAt)
        assertEquals("2026-10-01T16:12:30.724407+00:00", row.createdAt)
    }

    @Test
    fun unknownResourceColumnIsRejectedUnderStrictDefaults() {
        assertThrows(Exception::class.java) {
            json.decodeFromString<ResourceRow>(
                fullResourcePayload.replace(
                    "\"is_pinned\": false",
                    "\"is_pinned\": false, \"surprise_column\": 1"
                )
            )
        }
    }

    @Test
    fun subjectRowDecodesUnderStrictDefaults() {
        val subject = json.decodeFromString<SubjectRow>(subjectPayload)
        assertEquals("19b32dc4-0764-4873-83cd-2b3a4a9b2980", subject.id)
        assertEquals("Network Information & Security", subject.name)
    }

    @Test
    fun thePostgrestTimestampFormatIsParsed() {
        // 2026-10-01T16:12:30.724407Z
        assertEquals(1790871150724L, parseIsoMillis("2026-10-01T16:12:30.724407+00:00"))
    }

    @Test
    fun timestampParsingToleratesTheFormatsPostgRESTEmits() {
        // Compared on whole-second inputs: a fractional input legitimately differs by
        // its sub-second part, so mixing the two would assert a false equality.
        val expected = parseIsoMillis("2026-10-01T16:12:30+00:00")
        assertTrue(expected != null)
        assertEquals(expected, parseIsoMillis("2026-10-01T16:12:30Z"))
        assertEquals(expected, parseIsoMillis("2026-10-01 16:12:30"))
        assertEquals(expected!! + 724L, parseIsoMillis("2026-10-01T16:12:30.724"))
        assertEquals(expected + 724L, parseIsoMillis("2026-10-01T16:12:30.724407"))
    }

    @Test
    fun anUnparseableTimestampBecomesNullRatherThanAGuess() {
        assertNull(parseIsoMillis(null))
        assertNull(parseIsoMillis(""))
        assertNull(parseIsoMillis("   "))
        assertNull(parseIsoMillis("not-a-date"))
    }
}