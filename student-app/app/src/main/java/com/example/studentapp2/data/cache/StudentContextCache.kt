package com.example.studentapp2.data.cache

import android.content.Context
import com.example.studentapp2.data.model.AcademicContext
import com.example.studentapp2.data.model.AuthenticatedUser
import com.example.studentapp2.data.model.DepartmentContext
import com.example.studentapp2.data.model.ShiftContext
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.UserRole
import java.io.StringReader
import java.io.StringWriter
import java.util.Properties
import java.util.UUID

/** Non-secret, user-scoped cache for fast context restoration. */
class StudentContextCache(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun save(context: StudentContext) {
        preferences.edit()
            .putString(key(context.user.authUserId), StudentContextCacheCodec.encode(context))
            .putString(LAST_USER_ID, context.user.authUserId.toString())
            .apply()
    }

    fun load(userId: UUID): StudentContext? =
        preferences.getString(key(userId), null)?.let(StudentContextCacheCodec::decode)

    fun loadLast(): StudentContext? = preferences.getString(LAST_USER_ID, null)
        ?.let { rawUserId -> runCatching { UUID.fromString(rawUserId) }.getOrNull() }
        ?.let(::load)

    fun clear(userId: UUID) {
        preferences.edit().remove(key(userId)).apply()
    }

    fun clearAll() = preferences.edit().clear().apply()

    private fun key(userId: UUID) = "context:$userId"

    private companion object {
        const val PREFERENCES = "student_context_cache"
        const val LAST_USER_ID = "last_user_id"
    }
}

object StudentContextCacheCodec {
    fun encode(context: StudentContext): String = Properties().apply {
        setProperty("authUserId", context.user.authUserId.toString())
        setProperty("profileId", context.user.profileId.toString())
        setProperty("role", context.user.role.databaseValue)
        setProperty("fullName", context.user.fullName)
        // Optional, so a payload written before this field existed still decodes. The
        // greeting falls back to the surname when it is absent, which is the older
        // behaviour rather than a failure.
        context.user.firstName?.let { setProperty("firstName", it) }
        setProperty("enrollmentNumber", context.user.enrollmentNumber)
        setProperty("departmentId", context.user.department.departmentId.toString())
        setProperty("departmentCode", context.user.department.departmentCode)
        setProperty("departmentName", context.user.department.departmentName)
        setProperty("studentId", context.studentId.toString())
        setProperty("status", context.status)
        setProperty("academicScopeId", context.academics.academicScopeId.toString())
        setProperty("semester", context.academics.semester.toString())
        setProperty("academicYear", context.academics.academicYear)
        setProperty("shiftId", context.shift.shiftId.toString())
        setProperty("shiftName", context.shift.shiftName)
    }.let { properties -> StringWriter().use { writer -> properties.store(writer, null); writer.toString() } }

    fun decode(payload: String): StudentContext? = runCatching {
        val properties = Properties().apply { load(StringReader(payload)) }
        StudentContext(
            user = AuthenticatedUser(
                authUserId = UUID.fromString(properties.required("authUserId")),
                profileId = UUID.fromString(properties.required("profileId")),
                role = UserRole.fromDatabase(properties.required("role")) ?: error("Unknown role"),
                fullName = properties.required("fullName"),
                firstName = properties.getProperty("firstName"),
                enrollmentNumber = properties.required("enrollmentNumber"),
                department = DepartmentContext(
                    UUID.fromString(properties.required("departmentId")),
                    properties.required("departmentCode"),
                    properties.required("departmentName")
                )
            ),
            studentId = UUID.fromString(properties.required("studentId")),
            status = properties.required("status"),
            academics = AcademicContext(
                UUID.fromString(properties.required("academicScopeId")),
                properties.required("semester").toInt(),
                properties.required("academicYear")
            ),
            shift = ShiftContext(
                UUID.fromString(properties.required("shiftId")),
                properties.required("shiftName")
            )
        )
    }.getOrNull()

    private fun Properties.required(name: String) = getProperty(name) ?: error("Missing $name")
}