package com.example.studentapp2.data.model

import java.util.UUID

enum class UserRole(val databaseValue: String) {
    STUDENT("student"),
    CR("cr"),
    TEACHER("teacher"),
    ADMIN("admin");

    companion object {
        fun fromDatabase(value: String): UserRole? = entries.firstOrNull {
            it.databaseValue == value
        }
    }
}

data class DepartmentContext(
    val departmentId: UUID,
    val departmentCode: String,
    val departmentName: String
)

data class AuthenticatedUser(
    val authUserId: UUID,
    val profileId: UUID,
    val role: UserRole,
    val fullName: String,
    /**
     * Given name, used for greetings.
     *
     * The official roster stores names surname-first, so taking the first word of
     * [fullName] greeted students by their surname. Defaults to null so contexts
     * cached by an earlier build still decode.
     */
    val firstName: String? = null,
    val enrollmentNumber: String,
    val department: DepartmentContext
)

data class AcademicContext(
    val academicScopeId: UUID,
    val semester: Int,
    val academicYear: String
)

data class ShiftContext(
    val shiftId: UUID,
    val shiftName: String
)

data class StudentContext(
    val user: AuthenticatedUser,
    val studentId: UUID,
    val status: String,
    val academics: AcademicContext,
    val shift: ShiftContext
)
