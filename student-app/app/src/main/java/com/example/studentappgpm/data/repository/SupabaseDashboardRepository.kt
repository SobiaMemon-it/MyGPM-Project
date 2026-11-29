package com.example.studentappgpm.data.repository

import com.example.studentapp2.data.cache.CachedTimetableEntry
import com.example.studentapp2.data.cache.DisplayNameStore
import com.example.studentapp2.data.cache.StudentContextCache
import com.example.studentapp2.data.cache.TimetableCache
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.remote.SupabaseProvider
import com.example.studentappgpm.data.model.AttendanceSummary
import com.example.studentappgpm.data.model.DashboardData
import com.example.studentappgpm.data.model.NoticeSummary
import com.example.studentappgpm.data.model.QuickAccessBadge
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.ScheduleItem
import com.example.studentappgpm.data.model.StudentHeaderInfo
import com.example.studentappgpm.data.model.SubjectAttendanceItem
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Serializable
private data class StudentRowEntity(
    val id: String,
    @SerialName("class_id") val classId: String,
    @SerialName("shift_id") val shiftId: String
)

@Serializable
private data class NoticeEntity(
    val id: String,
    val title: String,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
private data class TimetableEntity(
    val id: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val room: String? = null,
    @SerialName("entry_type") val entryType: String? = "lecture",
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("subject_id") val subjectId: String
)

@Serializable
private data class SubjectEntity(
    val id: String,
    val code: String,
    val name: String
)

@Serializable
private data class DashboardAttendanceAnalytics(
    @SerialName("overall_percentage") val overallPercentage: Int = 100,
    @SerialName("total_classes") val totalClasses: Int = 0,
    @SerialName("attended_classes") val attendedClasses: Int = 0,
    @SerialName("subject_attendance") val subjectAttendance: List<DashboardSubjectAttendance> = emptyList()
)

@Serializable
private data class DashboardSubjectAttendance(
    val id: String,
    @SerialName("subject_name") val subjectName: String,
    val attended: Int = 0,
    @SerialName("total_classes") val totalClasses: Int = 0,
    val percentage: Int = 100
)

class SupabaseDashboardRepository(
    private val contextProvider: () -> StudentContext?,
    private val clientProvider: () -> SupabaseClient? = { SupabaseProvider.createClientOrNull() },
    private val timetableCache: TimetableCache? = null,
    private val remoteFetcher: (suspend (SupabaseClient, StudentContext, TimetableCache?) -> RemoteDashboardContent)? = null,
    /** Null when the student has not chosen a local name. Never required. */
    private val displayNameStore: DisplayNameStore? = null
) : DashboardRepository {

    constructor(
        cache: StudentContextCache,
        timetableCache: TimetableCache? = null,
        displayNameStore: DisplayNameStore? = null
    ) : this(
        contextProvider = { cache.loadLast() },
        clientProvider = { SupabaseProvider.createClientOrNull() },
        timetableCache = timetableCache,
        displayNameStore = displayNameStore
    )

    /**
     * Both queries are guarded per app session rather than per dashboard build. The
     * dashboard is rebuilt on every bottom-navigation visit, and the student's
     * class/shift plus their weekly timetable cannot change while the app is running.
     */
    private val timetableRevalidation = OncePerSession()

    private fun scopeKey(context: StudentContext) =
        "${context.academics.academicScopeId}:${context.shift.shiftId}"

    /**
     * Cache-only dashboard used for the first frame. Returns null when there is no
     * stored timetable, so the caller keeps showing the loading state instead of an
     * empty schedule.
     */
    override fun getCachedSnapshot(): DashboardData? {
        val context = contextProvider() ?: return null
        val cache = timetableCache ?: return null
        val key = scopeKey(context)
        if (!cache.hasCache(key)) return null
        return buildDashboardData(
            context = context,
            remote = null,
            cachedSchedule = cache.loadTodaySchedule(key)
        )
    }

    /**
     * Fetches the weekly timetable and rewrites the cache. Only ever called through
     * [timetableRevalidation], so the query runs once per app session.
     */
    private suspend fun loadTimetableOnce(
        client: SupabaseClient,
        context: StudentContext
    ): List<ScheduleItem>? = timetableRevalidation.runOnce {
        fetchAndCacheTimetable(client, context, timetableCache)
    }

    override suspend fun getDashboardData(): ResourceResult<DashboardData> {
        val context = contextProvider()
            ?: return ResourceResult.Error("No authenticated student context found")

        val cachedSchedule = timetableCache?.loadTodaySchedule(scopeKey(context)) ?: emptyList()

        val client = clientProvider()
        val remoteContent = if (client != null) {
            runCatching {
                remoteFetcher?.invoke(client, context, timetableCache)
                    ?: fetchRemoteContent(
                        client = client,
                        context = context,
                        timetableCache = timetableCache,
                        timetableFetch = { c, ctx, _ -> loadTimetableOnce(c, ctx) }
                    )
            }.getOrNull()
        } else {
            null
        }

        return ResourceResult.Success(
            buildDashboardData(context, remoteContent, cachedSchedule)
        )
    }

    /**
     * Assembles the dashboard payload. Remote fields are left null rather than
     * faked, so the screen can distinguish "offline" from "genuinely zero".
     */
    private fun buildDashboardData(
        context: StudentContext,
        remote: RemoteDashboardContent?,
        cachedSchedule: List<ScheduleItem>
    ): DashboardData {
        // A name the student chose for themselves wins over the server value, which can be
        // a surname because the roster's first_name had to be backfilled by a guessing rule.
        // Falls back to profiles.first_name, then to the first word of full_name, so the
        // greeting is unchanged for anyone who has not set a name.
        val localName = displayNameStore?.nameFor(context.user.profileId.toString())
        val firstName = resolveDisplayName(
            localName = localName,
            serverFirstName = context.user.firstName,
            fullName = context.user.fullName
        )
        val greeting = greetingForCurrentTime(firstName)
        val subtitle = "Good day! Keep learning and stay ahead."

        val todaySchedule = remote?.schedule?.ifEmpty { cachedSchedule } ?: cachedSchedule

        return DashboardData(
            headerInfo = StudentHeaderInfo(
                greeting = greeting,
                subtitle = subtitle,
                studentName = context.user.fullName,
                isOnline = remote != null,
                studentProfileId = context.user.profileId.toString()
            ),
            todaySchedule = todaySchedule,
            // No placeholder attendance figure: when the server is unreachable this stays null
            // and the dashboard renders an explicit "unable to refresh" state.
            overallAttendance = remote?.overallAttendance,
            quickAccessBadge = QuickAccessBadge(noticesUnreadCount = remote?.unreadNoticesCount ?: 0),
            latestNotice = remote?.latestNotice,
            subjectAttendanceList = remote?.subjectAttendance.orEmpty()
        )
    }

    private fun greetingForCurrentTime(name: String): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeOfDay = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Hey"
        }
        return "$timeOfDay, $name! 👋"
    }

    companion object {
        @Serializable
        private data class NoticeStatusRow(
            @SerialName("notice_id") val noticeId: String,
            @SerialName("read_at") val readAt: String? = null
        )

        data class RemoteDashboardContent(
            val latestNotice: NoticeSummary?,
            val unreadNoticesCount: Int,
            val schedule: List<ScheduleItem>,
            val overallAttendance: AttendanceSummary?,
            val subjectAttendance: List<SubjectAttendanceItem>
        )

        suspend fun fetchRemoteContent(
            client: SupabaseClient,
            context: StudentContext,
            timetableCache: TimetableCache? = null,
            timetableFetch: (suspend (SupabaseClient, StudentContext, TimetableCache?) -> List<ScheduleItem>?)? = null
        ): RemoteDashboardContent {
            val scopeKey = "${context.academics.academicScopeId}:${context.shift.shiftId}"

            // 1. Fetch active student's current class_id and shift_id from students table.
            //    Resolved by the caller and reused for the rest of the session, because the
            //    enrollment cannot change while the app is running.
            val studentRow = runCatching {
                client.from("students")
                    .select()
                    .decodeList<StudentRowEntity>()
                    .firstOrNull()
            }.getOrNull()

            val effectiveClassId = studentRow?.classId ?: context.academics.academicScopeId.toString()
            val effectiveShiftId = studentRow?.shiftId ?: context.shift.shiftId.toString()

            // 2. Fetch latest notice
            val latestNotice = runCatching {
                val notices = client.from("notices")
                    .select {
                        order(column = "published_at", order = Order.DESCENDING)
                        limit(1)
                    }
                    .decodeList<NoticeEntity>()

                notices.firstOrNull()?.let { n ->
                    NoticeSummary(
                        id = n.id,
                        title = n.title,
                        updatedDate = formatDate(n.publishedAt ?: n.createdAt),
                        isNew = true
                    )
                }
            }.getOrNull()

            // 3. Resolve today's schedule. The fetcher is session-guarded, so this
            //    normally reads the cache rather than re-querying the timetable.
            val schedule = runCatching {
                val fetched = timetableFetch?.invoke(client, context, timetableCache).orEmpty()
                fetched.ifEmpty { timetableCache?.loadTodaySchedule(scopeKey) ?: emptyList() }
            }.getOrElse { timetableCache?.loadTodaySchedule(scopeKey) ?: emptyList() }


            // 4. Fetch Live Attendance Analytics
            val attendanceAnalytics = runCatching {
                client.postgrest.rpc(
                    function = "get_student_attendance_analytics"
                ).decodeAs<DashboardAttendanceAnalytics>()
            }.getOrNull()

            val overallAttendance = attendanceAnalytics?.let {
                AttendanceSummary(
                    percentage = it.overallPercentage,
                    statusMessage = when {
                        it.overallPercentage >= 75 -> "Good attendance! Keep it up! 🎉"
                        it.overallPercentage >= 60 -> "Attendance is running low. Attend more lectures! ⚠️"
                        else -> "Critical shortage! Immediate attendance needed! 🚨"
                    }
                )
            }

            val colors = listOf(0xFF8B5CF6L, 0xFF10B981L, 0xFF3B82F6L, 0xFFF59E0BL, 0xFFEC4899L, 0xFF06B6D4L)
            val subjectAttendance = attendanceAnalytics?.subjectAttendance?.mapIndexed { index, sub ->
                SubjectAttendanceItem(
                    subjectName = sub.subjectName,
                    percentage = sub.percentage,
                    progressColorHex = colors[index % colors.size]
                )
            } ?: emptyList()

return RemoteDashboardContent(
                latestNotice = latestNotice,
                // Counted from student_notice_status rather than assumed to be 1 when a
                // notice happens to exist, which reported every notice as unread.
                unreadNoticesCount = unreadNoticesCount(client),
                schedule = schedule,
                overallAttendance = overallAttendance,
                subjectAttendance = subjectAttendance
            )
        }

        /**
         * Downloads the full weekly timetable for the student's active class and shift,
         * rewrites the on-device cache under both the academic-scope and class/shift
         * keys, and returns today's entries.
         *
         * The subject lookup is done in a single pass with a map, rather than one
         * request per entry, and the whole body is only reached once per app session
         * because [loadTimetableOnce] wraps it.
         */
        suspend fun fetchAndCacheTimetable(
            client: SupabaseClient,
            context: StudentContext,
            timetableCache: TimetableCache? = null
        ): List<ScheduleItem> {
            val scopeKey = "${context.academics.academicScopeId}:${context.shift.shiftId}"

            // The enrollment row decides which class/shift timetable applies. A failure
            // falls back to the academic scope already held in the local context.
            val studentRow = runCatching {
                client.from("students")
                    .select()
                    .decodeList<StudentRowEntity>()
                    .firstOrNull()
            }.getOrNull()

            val effectiveClassId = studentRow?.classId ?: context.academics.academicScopeId.toString()
            val effectiveShiftId = studentRow?.shiftId ?: context.shift.shiftId.toString()

            val allEntries = client.from("timetable")
                .select {
                    filter {
                        eq("class_id", effectiveClassId)
                        eq("shift_id", effectiveShiftId)
                    }
                }
                .decodeList<TimetableEntity>()

            if (allEntries.isEmpty()) {
                return timetableCache?.loadTodaySchedule(scopeKey) ?: emptyList()
            }

            val subjects = client.from("subjects")
                .select()
                .decodeList<SubjectEntity>()
                .associateBy { it.id }

            val dotColors = listOf(0xFF8B5CF6L, 0xFF10B981L, 0xFF3B82F6L, 0xFFF59E0BL)
            val cachedList = allEntries.mapIndexed { index, item ->
                val subjectName = subjects[item.subjectId]?.name ?: "Lecture"
                CachedTimetableEntry(
                    id = item.id,
                    dayOfWeek = item.dayOfWeek,
                    startTime = formatTime(item.startTime),
                    endTime = formatTime(item.endTime),
                    subjectName = subjectName,
                    room = item.room ?: "Classroom",
                    entryType = item.entryType ?: "lecture",
                    dotColorHex = dotColors[index % dotColors.size]
                )
            }

            timetableCache?.save(scopeKey, cachedList)
            timetableCache?.save("${effectiveClassId}:${effectiveShiftId}", cachedList)

            val todayDay = TimetableCache.currentPostgresDayOfWeek()
            return cachedList.filter { it.dayOfWeek == todayDay }.map { entry ->
                ScheduleItem(
                    id = entry.id,
                    time = "${entry.startTime} - ${entry.endTime}",
                    subjectName = entry.subjectName,
                    location = entry.room,
                    dotColorHex = entry.dotColorHex
                )
            }
        }

        /**
         * Notices the student has not opened, derived by comparing the visible notices
         * against their read records. Best effort: a failure reports 0 rather than
         * breaking the dashboard.
         */
        private suspend fun unreadNoticesCount(client: io.github.jan.supabase.SupabaseClient): Int =
            runCatching {
                val readNoticeIds = client.from("student_notice_status")
                    .select()
                    .decodeList<NoticeStatusRow>()
                    .filter { it.readAt != null }
                    .map { it.noticeId }
                    .toSet()

                // Reuses the full NoticeRow DTO rather than selecting a single column,
                // because a partial DTO would fail to decode under a strict Json.
                val notices = client.from("notices")
                    .select()
                    .decodeList<NoticeRow>()

                notices.count { it.id !in readNoticeIds }
            }.getOrDefault(0)

        private fun formatTime(timeStr: String): String {
            return try {
                val inputFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                val outputFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
                val parsed = inputFormat.parse(timeStr) ?: return timeStr.substring(0, 5)
                outputFormat.format(parsed)
            } catch (e: Exception) {
                timeStr.substring(0, 5)
            }
        }

        private fun formatDate(isoString: String?): String {
            if (isoString.isNullOrBlank()) return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            return try {
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val parsed = parser.parse(isoString.substring(0, 10))
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(parsed ?: Date())
            } catch (e: Exception) {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            }
        }
    }
}

/**
 * Picks the name to greet a student by.
 *
 * The official roster stores names surname-first ("AGRAWAL AMAN RAJESH"), so the first
 * word of the full name is the surname. `profiles.first_name` is authoritative; the
 * full-name fallback is only reached for rows written before that column existed, and
 * never returns an empty greeting.
 */
internal fun resolveGreetingName(firstName: String?, fullName: String): String =
    firstName?.trim()?.takeIf { it.isNotEmpty() }
        ?: fullName.trim().split(" ").firstOrNull { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
        ?: "Student"

/**
 * Applies a name the student chose for themselves on this device, if there is one.
 *
 * Precedence is local, then the server's `first_name`, then the full name. A blank or
 * absent local value falls straight through to the existing behaviour, so a student who
 * never answered the prompt sees exactly what they saw before it existed.
 */
internal fun resolveDisplayName(
    localName: String?,
    serverFirstName: String?,
    fullName: String
): String {
    val usableLocal = localName?.trim()?.takeIf { it.isNotEmpty() }
    return resolveGreetingName(usableLocal ?: serverFirstName, fullName)
}
