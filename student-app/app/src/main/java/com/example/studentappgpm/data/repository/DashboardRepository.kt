package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.DashboardData
import com.example.studentappgpm.data.model.ResourceResult

/**
 * Repository interface for Home / Dashboard screen data.
 *
 * Current implementation uses MockDashboardRepository.
 * In future milestones, this interface will be implemented by a real
 * repository calling MyGPM API Contract v3.0 endpoints:
 * - GET /students/me
 * - GET /timetable
 * - GET /attendance/analytics
 * - GET /notices
 * - GET /notifications
 */
interface DashboardRepository {
    suspend fun getDashboardData(): ResourceResult<DashboardData>

    /**
     * Cache-only snapshot for the very first frame, returned without touching the
     * network. Lets the timetable paint instantly from the on-device cache while a
     * single revalidation runs in the background.
     *
     * Implementations without a cache return null, and callers fall back to showing
     * the loading state until [getDashboardData] completes.
     */
    fun getCachedSnapshot(): DashboardData? = null
}
