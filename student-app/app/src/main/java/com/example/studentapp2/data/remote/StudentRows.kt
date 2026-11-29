package com.example.studentapp2.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ProfileRow(
    val id: String,
    val role: String,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("first_name") val firstName: String? = null,
    @SerialName("enrollment_number") val enrollmentNumber: String? = null,
    @SerialName("department_id") val departmentId: String? = null
)

@Serializable
internal data class StudentRow(
    val id: String,
    @SerialName("profile_id") val profileId: String,
    @SerialName("class_id") val classId: String,
    @SerialName("shift_id") val shiftId: String,
    @SerialName("roll_number") val rollNumber: String? = null,
    val status: String
)

@Serializable
internal data class DepartmentRow(
    val id: String,
    val code: String,
    val name: String
)

@Serializable
internal data class ClassRow(
    val id: String,
    @SerialName("department_id") val departmentId: String,
    val semester: Int,
    @SerialName("academic_year") val academicYear: String
)

@Serializable
internal data class ShiftRow(
    val id: String,
    @SerialName("class_id") val classId: String,
    val name: String
)

@Serializable
internal data class AcademicOptionRow(
    @SerialName("department_id") val departmentId: String,
    @SerialName("department_code") val departmentCode: String,
    @SerialName("department_name") val departmentName: String,
    val semester: Int,
    @SerialName("academic_year") val academicYear: String,
    @SerialName("shift_id") val shiftId: String,
    @SerialName("shift_name") val shiftName: String
)
