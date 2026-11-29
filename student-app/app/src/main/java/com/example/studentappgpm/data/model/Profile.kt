package com.example.studentappgpm.data.model

/**
 * Represents a user profile in MyGPM.
 * Matches API Contract v3.0 Database Schema: profiles table
 * Fields: id, role, full_name, enrollment_number, department_id, created_at, updated_at
 */
data class Profile(
    val id: String,
    val role: String, // "student" | "teacher" | "cr"
    val fullName: String,
    val enrollmentNumber: String,
    val departmentId: String,
    val createdAt: String,
    val updatedAt: String
)
