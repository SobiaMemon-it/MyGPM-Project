package com.example.studentappgpm.data.repository

import com.example.studentapp2.data.cache.AttendanceCache
import com.example.studentapp2.data.cache.StudentContextCache
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.remote.SupabaseProvider
import com.example.studentappgpm.data.model.AttendanceData
import com.example.studentappgpm.data.model.AttendanceDateRecord
import com.example.studentappgpm.data.model.AttendanceHistoryItem
import com.example.studentappgpm.data.model.AttendanceMarkResult
import com.example.studentappgpm.data.model.AttendanceStatus
import com.example.studentappgpm.data.model.AttendanceSummaryData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.SubjectAttendance
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class SubjectAttendanceEntity(
    val id: String,
    @SerialName("subject_name") val subjectName: String,
    val attended: Int = 0,
    @SerialName("total_classes") val totalClasses: Int = 0,
    val percentage: Int = 100
)

@Serializable
private data class DateRecordEntity(
    val day: Int,
    val month: Int,
    val year: Int,
    val status: String
)

@Serializable
private data class HistoryEntity(
    val id: String,
    @SerialName("subject_name") val subjectName: String,
    val date: String,
    val time: String,
    val status: String,
    val room: String? = null
)

@Serializable
private data class AttendanceAnalyticsResponse(
    @SerialName("overall_percentage") val overallPercentage: Int = 100,
    @SerialName("total_classes") val totalClasses: Int = 0,
    @SerialName("attended_classes") val attendedClasses: Int = 0,
    @SerialName("subject_attendance") val subjectAttendance: List<SubjectAttendanceEntity> = emptyList(),
    @SerialName("history") val history: List<HistoryEntity> = emptyList(),
    @SerialName("date_records") val dateRecords: Map<String, List<DateRecordEntity>> = emptyMap()
)

@Serializable
private data class JoinAttendanceParams(
    @SerialName("p_session_code") val sessionCode: String,
    @SerialName("p_latitude") val latitude: Double? = null,
    @SerialName("p_longitude") val longitude: Double? = null,
    @SerialName("p_accuracy_meters") val accuracyMeters: Double? = null
)

@Serializable
private data class JoinAttendanceResponse(
    val success: Boolean,
    val code: String? = null,
    val message: String? = null,
    @SerialName("subject_name") val subjectName: String? = null,
    @SerialName("distance_meters") val distanceMeters: Double? = null,
    @SerialName("allowed_radius") val allowedRadius: Double? = null,
    @SerialName("marked_at") val markedAt: String? = null
)

class SupabaseAttendanceRepository(
    private val contextProvider: () -> StudentContext?,
    private val clientProvider: () -> SupabaseClient? = { SupabaseProvider.createClientOrNull() },
    private val attendanceCacheProvider: () -> AttendanceCache? = { null }
) : AttendanceRepository {

    constructor(contextCache: StudentContextCache, attendanceCache: AttendanceCache? = null) : this(
        contextProvider = { contextCache.loadLast() },
        clientProvider = { SupabaseProvider.createClientOrNull() },
        attendanceCacheProvider = { attendanceCache }
    )

    private val subjectColors = listOf(
        0xFF10B981L, // Emerald
        0xFF3B82F6L, // Blue
        0xFF8B5CF6L, // Purple
        0xFFF59E0BL, // Amber
        0xFFEC4899L, // Pink
        0xFF06B6D4L  // Cyan
    )

    override suspend fun getAttendanceData(forceRefresh: Boolean): ResourceResult<AttendanceData> {
        val studentId = contextProvider()?.studentId?.toString()
        val cache = attendanceCacheProvider()

        // 1. Return instantly from local cache if available and not explicitly force-refreshing
        if (!forceRefresh && studentId != null && cache != null) {
            val cachedData = cache.load(studentId)
            if (cachedData != null) {
                return ResourceResult.Success(cachedData)
            }
        }

        // 2. Fetch fresh snapshot from Supabase RPC
        return try {
            val client = clientProvider()
                ?: return ResourceResult.Error("Supabase client is not available")

            val response = client.postgrest.rpc(
                function = "get_student_attendance_analytics"
            ).decodeAs<AttendanceAnalyticsResponse>()

            val subjectList = response.subjectAttendance.mapIndexed { index, sub ->
                SubjectAttendance(
                    id = sub.id,
                    subjectName = sub.subjectName,
                    attended = sub.attended,
                    totalClasses = sub.totalClasses,
                    percentage = sub.percentage,
                    progressColorHex = subjectColors[index % subjectColors.size],
                    iconType = when {
                        sub.subjectName.contains("cloud", ignoreCase = true) -> "network"
                        sub.subjectName.contains("mobile", ignoreCase = true) || sub.subjectName.contains("android", ignoreCase = true) -> "code"
                        sub.subjectName.contains("test", ignoreCase = true) -> "web"
                        else -> "computer"
                    }
                )
            }

            val dateRecordsMap = response.dateRecords.mapValues { (_, records) ->
                records.map { rec ->
                    AttendanceDateRecord(
                        day = rec.day,
                        month = rec.month,
                        year = rec.year,
                        status = if (rec.status.equals("present", ignoreCase = true)) {
                            AttendanceStatus.PRESENT
                        } else {
                            AttendanceStatus.ABSENT
                        }
                    )
                }
            }

            val historyList = response.history.map { h ->
                AttendanceHistoryItem(
                    id = h.id,
                    date = h.date,
                    time = h.time,
                    subjectName = h.subjectName,
                    status = if (h.status.equals("present", ignoreCase = true)) {
                        AttendanceStatus.PRESENT
                    } else {
                        AttendanceStatus.ABSENT
                    },
                    iconType = when {
                        h.subjectName.contains("cloud", ignoreCase = true) -> "network"
                        h.subjectName.contains("mobile", ignoreCase = true) -> "code"
                        else -> "computer"
                    }
                )
            }

            val summaryData = AttendanceSummaryData(
                totalClasses = response.totalClasses,
                presentCount = response.attendedClasses,
                absentCount = (response.totalClasses - response.attendedClasses).coerceAtLeast(0),
                overallPercentage = response.overallPercentage
            )

            val attendanceData = AttendanceData(
                subjectAttendanceList = subjectList,
                dateRecords = dateRecordsMap,
                historyItems = historyList,
                summary = summaryData
            )

            // Save fresh snapshot into local storage cache
            if (studentId != null && cache != null) {
                cache.save(studentId, attendanceData)
            }

            ResourceResult.Success(attendanceData)
        } catch (e: Exception) {
            ResourceResult.Error(e.message ?: "Failed to fetch attendance data")
        }
    }

    override suspend fun getDateRecordsForSubject(subjectId: String): ResourceResult<List<AttendanceDateRecord>> {
        return when (val result = getAttendanceData(forceRefresh = false)) {
            is ResourceResult.Success -> {
                val records = result.data.dateRecords[subjectId] ?: emptyList()
                ResourceResult.Success(records)
            }
            is ResourceResult.Error -> ResourceResult.Error(result.message)
            is ResourceResult.Loading -> ResourceResult.Loading
        }
    }

    override suspend fun markAttendance(
        sessionCode: String,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Double?
    ): ResourceResult<AttendanceMarkResult> {
        return try {
            val client = clientProvider()
                ?: return ResourceResult.Error("Supabase client is not available")

            val response = client.postgrest.rpc(
                function = "join_attendance_session",
                parameters = JoinAttendanceParams(
                    sessionCode = sessionCode.trim().uppercase(),
                    latitude = latitude,
                    longitude = longitude,
                    accuracyMeters = accuracyMeters
                )
            ).decodeAs<JoinAttendanceResponse>()

            if (response.success) {
                // Invalidate local cache and fetch fresh update from database immediately
                getAttendanceData(forceRefresh = true)

                ResourceResult.Success(
                    AttendanceMarkResult(
                        isSuccess = true,
                        code = response.code ?: "MARKED_PRESENT",
                        message = response.message ?: "Attendance marked successfully!",
                        subjectName = response.subjectName,
                        distanceMeters = response.distanceMeters
                    )
                )
            } else {
                ResourceResult.Error(response.message ?: "Failed to mark attendance")
            }
        } catch (e: Exception) {
            ResourceResult.Error(e.message ?: "Attendance marking failed")
        }
    }
}
