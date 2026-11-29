package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.AttendanceData
import com.example.studentappgpm.data.model.AttendanceDateRecord
import com.example.studentappgpm.data.model.AttendanceHistoryItem
import com.example.studentappgpm.data.model.AttendanceMarkResult
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.SubjectAttendance

/**
 * Repository interface for Attendance screen data.
 */
interface AttendanceRepository {
    /** Fetch all attendance data (subjects, dates, history, summary), checking local cache first unless forceRefresh is true. */
    suspend fun getAttendanceData(forceRefresh: Boolean = false): ResourceResult<AttendanceData>

    /** Get date-wise attendance records for a specific subject. */
    suspend fun getDateRecordsForSubject(subjectId: String): ResourceResult<List<AttendanceDateRecord>>

    /**
     * Attempt to join an attendance session and mark attendance with verified GPS coordinates.
     */
    suspend fun markAttendance(
        sessionCode: String,
        latitude: Double? = null,
        longitude: Double? = null,
        accuracyMeters: Double? = null
    ): ResourceResult<AttendanceMarkResult>
}
