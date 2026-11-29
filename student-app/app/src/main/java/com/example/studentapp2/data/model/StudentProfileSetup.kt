package com.example.studentapp2.data.model

import java.util.UUID

data class StudentProfileSetup(
    val email: String,
    val enrollmentNumber: String,
    val academicOptions: List<AcademicOption>
)

data class AcademicOption(
    val departmentId: UUID,
    val departmentCode: String,
    val departmentName: String,
    val semester: Int,
    val academicYear: String,
    val shiftId: UUID,
    val shiftName: String
)

data class StudentProfileInput(
    val fullName: String,
    val departmentId: UUID,
    val semester: Int,
    val academicYear: String,
    val shiftId: UUID
)
