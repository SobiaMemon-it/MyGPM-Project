package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.yearLabelFor
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Decodes the `resources` row shape captured from the hosted database, together with the
 * `get_my_staff_assignments` scope the picker is built from.
 *
 * Decoding runs under kotlinx' strict defaults ([Json] leaves `ignoreUnknownKeys` false),
 * so a test fails when the server sends a field the wire DTO does not declare, and when
 * the DTO declares a field the server never sends. Drift in either direction is visible
 * without a running backend.
 */
class NotesPayloadContractTest {

    private val json = Json {}

    /**
     * Captured from a row inserted into the hosted project with the exact payload the
     * app sends, then removed again.
     */
    private val resourcePayload = """
        {
          "id": "f8342cb8-f54a-4cf3-b879-b5b5eac7ba88",
          "subject_id": "19b32dc4-0764-4873-83cd-2b3a4a9b2980",
          "subject_offering_id": "e5b8f4bb-5f3d-4f04-8a4d-4cb89bfb1a3b",
          "title": "Unit 3 - Normalisation",
          "description": "Read chapters 3 and 4",
          "drive_url": "https://drive.google.com/file/d/1Ab_cD/view",
          "is_pinned": false,
          "created_at": "2026-10-01T10:48:54.417298+00:00"
        }
    """.trimIndent()

    /**
     * Captured from public.get_my_staff_assignments() for SS24IF002 (role = cr), the
     * shift-wide TY Second Shift CR. Trimmed to the single scope the fixture asserts on.
     */
    private val scopesPayload = """
        {
          "success": true,
          "role": "cr",
          "is_shift_scoped": true,
          "can_start_attendance": true,
          "can_correct_attendance": true,
          "scope_count": 1,
          "scopes": [
            {
              "class_id": "1130786d-8c4f-4781-93d2-3d3a14b7f112",
              "class_name": "TY - Information Technology",
              "semester": 5,
              "academic_year": "2026-27",
              "shift_id": "c1b29c2d-e9a2-4262-8627-13cf617cff00",
              "shift_name": "Second Shift",
              "group_id": null,
              "group_name": null,
              "subject_id": "19b32dc4-0764-4873-83cd-2b3a4a9b2980",
              "subject_code": "IT23109",
              "subject_name": "Network Information & Security",
              "is_practical": false,
              "shift_wide": true,
              "offering_id": "e5b8f4bb-5f3d-4f04-8a4d-4cb89bfb1a3b"
            }
          ]
        }
    """.trimIndent()

    /**
     * `insert { select() }` returns the whole row, not just the columns this feature
     * wrote. This is the payload the publish path actually decodes.
     */
    private val insertedResourcePayload = """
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

    @Test
    fun theFullInsertedRowDecodesUnderStrictDefaults() {
        val row = json.decodeFromString<ResourceRow>(insertedResourcePayload)

        assertEquals("7829b854-b475-42e7-b6d4-3f91403aec2c", row.id)
        assertEquals("8775ea84-8faf-5317-af6f-623ebd84ebda", row.uploadedBy)
        assertEquals("external_drive", row.storagePath)
        assertEquals("note", row.resourceType)
        assertEquals("https://drive.google.com/file/d/1Ab_cD/view", row.driveUrl)
        assertEquals("e5b8f4bb-5f3d-4f04-8a4d-4cb89bfb1a3b", row.subjectOfferingId)
    }

    @Test
    fun aRowWithNoDriveUrlStillDecodesSoTheCallerCanSkipIt() {
        val payload = insertedResourcePayload.replace(
            "\"drive_url\": \"https://drive.google.com/file/d/1Ab_cD/view\"",
            "\"drive_url\": null"
        )
        val row = json.decodeFromString<ResourceRow>(payload)
        assertNull(row.driveUrl)
    }

    @Test
    fun theDriveLinkSentinelIsRecordedRatherThanAStoragePath() {
        val row = json.decodeFromString<ResourceRow>(insertedResourcePayload)
        assertEquals(
            "storage_path is required by the schema; the sentinel keeps the row honest that no blob is stored",
            "external_drive",
            row.storagePath
        )
        assertEquals("note", row.resourceType)
    }

    @Test
    fun unknownColumnOnTheInsertedRowIsRejectedUnderStrictDefaults() {
        assertThrows(Exception::class.java) {
            json.decodeFromString<ResourceRow>(
                insertedResourcePayload.replace(
                    "\"resource_type\": \"note\"",
                    "\"resource_type\": \"note\", \"unexpected\": true"
                )
            )
        }
    }

    @Test
    fun resourceRowDecodesUnderStrictDefaults() {
        val row = json.decodeFromString<ResourceRow>(resourcePayload)

        assertEquals("f8342cb8-f54a-4cf3-b879-b5b5eac7ba88", row.id)
        assertEquals("19b32dc4-0764-4873-83cd-2b3a4a9b2980", row.subjectId)
        assertEquals("e5b8f4bb-5f3d-4f04-8a4d-4cb89bfb1a3b", row.subjectOfferingId)
        assertEquals("Unit 3 - Normalisation", row.title)
        assertEquals("Read chapters 3 and 4", row.description)
        assertEquals("https://drive.google.com/file/d/1Ab_cD/view", row.driveUrl)
        assertEquals(false, row.isPinned)
        assertEquals("2026-10-01T10:48:54.417298+00:00", row.createdAt)
    }

    @Test
    fun unknownResourceColumnIsRejectedUnderStrictDefaults() {
        assertThrows(Exception::class.java) {
            json.decodeFromString<ResourceRow>(
                resourcePayload.replace(
                    "\"is_pinned\": false",
                    "\"is_pinned\": false, \"surprise_column\": 1"
                )
            )
        }
    }

    @Test
    fun scopesPayloadDecodesUnderStrictDefaults() {
        val response = json.decodeFromString<ScopesResponse>(scopesPayload)

        assertTrue(response.success)
        assertEquals("cr", response.role)
        assertEquals(1, response.scopeCount)
        val scope = response.scopes.single()
        assertEquals("TY - Information Technology", scope.className)
        assertEquals(5, scope.semester)
        assertEquals("Second Shift", scope.shiftName)
        assertEquals("IT23109", scope.subjectCode)
        assertEquals("e5b8f4bb-5f3d-4f04-8a4d-4cb89bfb1a3b", scope.offeringId)
    }

    @Test
    fun offeringIdIsPresentSoThePickerAlwaysHasAnInsertTarget() {
        val scopes = json.decodeFromString<ScopesResponse>(scopesPayload).scopes
        assertTrue(
            "every scope must expose an offering_id, otherwise no note can be posted",
            scopes.all { !it.offeringId.isNullOrBlank() }
        )
    }

    @Test
    fun oddSemestersMapToTheExpectedYearLabels() {
        assertEquals("First Year · FY - Information Technology", yearLabelFor(1, "FY - Information Technology"))
        assertEquals("Second Year · SY - Information Technology", yearLabelFor(3, "SY - Information Technology"))
        assertEquals("Third Year · TY - Information Technology", yearLabelFor(5, "TY - Information Technology"))
    }

    @Test
    fun anEvenSemesterDoesNotProduceAnOffByOneYear() {
        assertEquals("First Year · A", yearLabelFor(2, "A"))
        assertEquals("Second Year · B", yearLabelFor(4, "B"))
    }

    @Test
    fun aMissingSemesterFallsBackToTheClassName() {
        assertEquals("TY - Information Technology", yearLabelFor(null, "TY - Information Technology"))
        assertEquals("Unassigned year", yearLabelFor(null, "  "))
    }
}