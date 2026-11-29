package com.example.studentappgpm.data.model

/**
 * Represents an academic class/cohort at Government Polytechnic Mumbai.
 * Matches API Contract v3.0 Database Schema: classes table
 * Fields: id, department_id, name, semester, academic_year, created_at
 */
data class ClassEntity(
    val id: String,
    val departmentId: String,
    val name: String,
    val semester: Int,
    val academicYear: String,
    val createdAt: String
)
