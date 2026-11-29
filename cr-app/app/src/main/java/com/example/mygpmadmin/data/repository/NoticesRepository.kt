package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.data.model.NoticeDraft
import com.example.mygpmadmin.data.model.NoticeYearGroup
import com.example.mygpmadmin.data.model.PostedNotice

/** Maps a `target_class_id` + `target_shift_id` pair to the labels shown on a card. */
typealias NoticeScopeLabels = Map<Pair<String, String>, Pair<String, String>>

sealed interface NoticesResult<out T> {
    data class Success<T>(val value: T) : NoticesResult<T>
    data class Failure(val message: String) : NoticesResult<Nothing>
}

/**
 * Notices are text plus an optional Google Drive link. The database never holds a
 * document, matching the same approach as notes.
 */
interface NoticesRepository {
    /** Year and shift pickers, restricted to what this staff member may publish to. */
    suspend fun loadPublishTargets(): NoticesResult<List<NoticeYearGroup>>

    /** Notices this staff member published. Reads are already limited by row level security. */
    suspend fun loadNotices(labels: NoticeScopeLabels = emptyMap()): NoticesResult<List<PostedNotice>>

    suspend fun publishNotice(draft: NoticeDraft): NoticesResult<PostedNotice>
}

object NoticesRepositoryFactory {
    fun create(): NoticesRepository = SupabaseNoticesRepository()
}