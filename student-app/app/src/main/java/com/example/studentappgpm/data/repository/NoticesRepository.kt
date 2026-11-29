package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.NoticeCategory
import com.example.studentappgpm.data.model.NoticeItem
import com.example.studentappgpm.data.model.ResourceResult

/**
 * Repository interface for Notices screen data.
 *
 * Current implementation uses MockNoticesRepository with temporary mock data.
 * In future milestones, this interface will be implemented by a real
 * repository calling MyGPM API Contract v3.0 endpoints:
 * - GET /notices
 */
interface NoticesRepository {
    /** Fetch all available notices for the authenticated student. */
    suspend fun getNotices(): ResourceResult<List<NoticeItem>>

    /** Fetch the most recently uploaded Important notice. */
    suspend fun getImportantNotice(): ResourceResult<NoticeItem?>

    /** Search/filter notices by query string and optional category. */
    suspend fun searchNotices(query: String, category: NoticeCategory? = null): ResourceResult<List<NoticeItem>>

    /** Fetch single notice details by ID. */
    suspend fun getNoticeById(id: String): ResourceResult<NoticeItem?>
}
