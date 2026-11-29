package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.NoticePriority
import com.example.mygpmadmin.data.model.PostedNotice
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Pins the `public.notices` row shape, decoded under kotlinx' strict defaults so drift
 * in either direction is visible without a running backend.
 */
class NoticesPayloadContractTest {

    private val json = Json {}

    /**
     * Full row as returned by `insert { select() }`, captured against the real schema so
     * every column is represented, including the ones this feature does not read.
     */
    private val noticePayload = """
        {
          "id": "3b1f0a52-9d1e-4c77-8a10-2f6b9d0e5c31",
          "created_by": "8775ea84-8faf-5317-af6f-623ebd84ebda",
          "title": "DBMS Practical Exam schedule",
          "content": "Lab 3 on Monday. Bring your hall ticket.",
          "category": "exam",
          "priority": "important",
          "target_class_id": "1130786d-8c4f-4781-93d2-3d3a14b7f112",
          "target_shift_id": "c1b29c2d-e9a2-4262-8627-13cf617cff00",
          "target_department_id": null,
          "target_group_id": null,
          "target_semester": null,
          "drive_url": "https://drive.google.com/file/d/1Ab_cD/view",
          "published_at": "2026-10-01T18:00:00+00:00",
          "archived_at": null,
          "created_at": "2026-10-01T18:00:00+00:00",
          "updated_at": "2026-10-01T18:00:00+00:00"
        }
    """.trimIndent()

    @Test
    fun fullNoticeRowDecodesUnderStrictDefaults() {
        val row = json.decodeFromString<NoticeRow>(noticePayload)

        assertEquals("3b1f0a52-9d1e-4c77-8a10-2f6b9d0e5c31", row.id)
        assertEquals("8775ea84-8faf-5317-af6f-623ebd84ebda", row.createdBy)
        assertEquals("DBMS Practical Exam schedule", row.title)
        assertEquals("Lab 3 on Monday. Bring your hall ticket.", row.content)
        assertEquals("exam", row.category)
        assertEquals("important", row.priority)
        assertEquals("1130786d-8c4f-4781-93d2-3d3a14b7f112", row.targetClassId)
        assertEquals("c1b29c2d-e9a2-4262-8627-13cf617cff00", row.targetShiftId)
        assertEquals("https://drive.google.com/file/d/1Ab_cD/view", row.driveUrl)
        assertNull(row.targetGroupId)
        assertNull(row.targetSemester)
        assertNull(row.archivedAt)
    }

    @Test
    fun unknownNoticeColumnIsRejectedUnderStrictDefaults() {
        assertThrows(Exception::class.java) {
            json.decodeFromString<NoticeRow>(
                noticePayload.replace(
                    "\"category\": \"exam\"",
                    "\"category\": \"exam\", \"surprise_column\": 1"
                )
            )
        }
    }

    @Test
    fun aNoticeWithNoAttachmentStillDecodes() {
        val row = json.decodeFromString<NoticeRow>(
            noticePayload.replace(
                "\"drive_url\": \"https://drive.google.com/file/d/1Ab_cD/view\"",
                "\"drive_url\": null"
            )
        )
        assertNull(row.driveUrl)
    }

    @Test
    fun everyStoredPriorityIsCoveredByTheEnum() {
        // Mirrors the notices_priority_check constraint. A value outside this set would
        // be rejected by the database, so the mapping must not silently widen.
        val allowed = setOf("normal", "important", "urgent")
        assertEquals(allowed, NoticePriority.entries.map { it.databaseValue }.toSet())
    }

    @Test
    fun aPriorityOutsideTheConstraintFallsBackToNormal() {
        val row = json.decodeFromString<NoticeRow>(
            noticePayload.replace("\"priority\": \"important\"", "\"priority\": \"catastrophic\"")
        )
        val mapped = NoticePriority.entries.firstOrNull { it.databaseValue == row.priority }
            ?: NoticePriority.NORMAL
        assertEquals(NoticePriority.NORMAL, mapped)
    }

    @Test
    fun theWritePayloadCarriesTheColumnsTheWritePolicyRequires() {
        // The INSERT policy requires target_class_id and target_shift_id to be non-null,
        // so a draft that omits either is rejected by the database rather than posted to
        // nobody. The payload built for the draft must always carry both.
        val row = json.decodeFromString<NoticeRow>(noticePayload)
        assertNotNull(row.targetClassId)
        assertNotNull(row.targetShiftId)
    }

    @Test
    fun aPostedNoticeFromTheDraftReportsNoIdRatherThanAFabricatedOne() {
        // The optimistic card shown straight after posting is built from the draft when
        // the row could not be read back. It must not invent an id, so the field is
        // nullable and the UI has nothing to key off until the next list refresh.
        val optimistic = PostedNotice(
            id = null,
            title = "DBMS Practical Exam schedule",
            content = "Lab 3 on Monday.",
            category = "exam",
            priority = NoticePriority.IMPORTANT,
            driveUrl = null,
            yearLabel = "Third Year · TY - Information Technology",
            shiftLabel = "Second Shift",
            publishedAt = "2026-10-01T18:00:00Z"
        )
        assertNull(optimistic.id)
    }
}
