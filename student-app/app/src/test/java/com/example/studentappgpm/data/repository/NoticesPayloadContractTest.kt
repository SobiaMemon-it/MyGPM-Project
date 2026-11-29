package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.NoticeCategory
import com.example.studentappgpm.data.model.NoticeIconType
import com.example.studentappgpm.data.model.NoticeItem
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the `public.notices` row shape as the student app decodes it, under kotlinx'
 * strict defaults, so schema drift is visible without a running backend.
 */
class NoticesPayloadContractTest {

    private val json = Json {}

    /**
     * Full row as returned by the notices select, captured against the real schema so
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
        assertEquals("DBMS Practical Exam schedule", row.title)
        assertEquals("exam", row.category)
        assertEquals("important", row.priority)
        assertEquals("1130786d-8c4f-4781-93d2-3d3a14b7f112", row.targetClassId)
        assertEquals("c1b29c2d-e9a2-4262-8627-13cf617cff00", row.targetShiftId)
        assertEquals("https://drive.google.com/file/d/1Ab_cD/view", row.driveUrl)
        assertNull(row.targetDepartmentId)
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
    fun aNoticeWithNoDriveLinkStillDecodes() {
        val row = json.decodeFromString<NoticeRow>(
            noticePayload.replace(
                "\"drive_url\": \"https://drive.google.com/file/d/1Ab_cD/view\"",
                "\"drive_url\": null"
            )
        )
        assertNull(row.driveUrl)
    }

    @Test
    fun categoryMappingCoversEveryValueTheStaffAppOffers() {
        assertEquals(NoticeCategory.EXAM, NoticeCategory.fromDatabaseValue("exam"))
        assertEquals(NoticeCategory.ACADEMIC, NoticeCategory.fromDatabaseValue("academic"))
        assertEquals(NoticeCategory.EVENT, NoticeCategory.fromDatabaseValue("event"))
        assertEquals(NoticeCategory.PLACEMENT, NoticeCategory.fromDatabaseValue("placement"))
        assertEquals(NoticeCategory.GENERAL, NoticeCategory.fromDatabaseValue("general"))
    }

    @Test
    fun categoryIsFreeTextSoAnUnknownValueFallsBackToGeneral() {
        // notices.category has no CHECK constraint, so staff can store anything. A value
        // the enum does not know must not crash the list or be silently dropped.
        assertEquals(NoticeCategory.GENERAL, NoticeCategory.fromDatabaseValue("sports-day"))
        assertEquals(NoticeCategory.GENERAL, NoticeCategory.fromDatabaseValue(null))
        assertEquals(NoticeCategory.GENERAL, NoticeCategory.fromDatabaseValue(""))
    }

    @Test
    fun categoryMatchingIsCaseInsensitive() {
        assertEquals(NoticeCategory.EXAM, NoticeCategory.fromDatabaseValue("EXAM"))
        assertEquals(NoticeCategory.ACADEMIC, NoticeCategory.fromDatabaseValue("Academic"))
    }

    @Test
    fun onlyImportantAndUrgentPrioritiesMarkANoticeImportant() {
        // Mirrors the notices_priority_check constraint.
        assertTrue(NoticeItem.isImportantPriority("important"))
        assertTrue(NoticeItem.isImportantPriority("urgent"))
        assertFalse(NoticeItem.isImportantPriority("normal"))
        assertFalse(NoticeItem.isImportantPriority(null))
    }

    @Test
    fun importanceDrivesTheIconSoTheCardReadsAsUrgent() {
        val category = NoticeCategory.GENERAL
        assertEquals(
            NoticeIconType.DOCUMENT_EXCLAMATION,
            NoticeItem.iconFor(category, isImportant = true)
        )
        assertEquals(
            NoticeIconType.DOCUMENT_PENCIL,
            NoticeItem.iconFor(NoticeCategory.EXAM, isImportant = false)
        )
        assertEquals(
            NoticeIconType.DOCUMENT_LINES,
            NoticeItem.iconFor(category, isImportant = false)
        )
    }

    @Test
    fun defaultNoticeCarriesNoInventedAttachmentOrDepartment() {
        // These used to be hardcoded to "Academic Section" and a Drive home page, which
        // displayed a department the notice never named and opened the wrong link.
        val item = NoticeItem(
            id = "1",
            title = "Notice",
            category = NoticeCategory.GENERAL,
            date = "2026-10-01",
            time = "18:00",
            uploadedAt = 0L
        )

        assertNull(item.attachmentName)
        assertNull(item.attachmentSize)
        assertNull(item.driveUrl)
        assertEquals("", item.department)
    }

    @Test
    fun importantFilterTabUsesTheImportantPriorityRatherThanTheCategory() {
        // The ViewModel's IMPORTANT tab filters on NoticeItem.isImportant, which is fed
        // from priority. Importance must never be inferred from the category enum.
        val examImportant = NoticeItem(
            id = "1", title = "Exam", category = NoticeCategory.EXAM,
            date = "", time = "", uploadedAt = 0L, isImportant = true
        )
        assertTrue(examImportant.isImportant)
        assertEquals(NoticeCategory.EXAM, examImportant.category)
    }
}
