package com.example.studentappgpm.data.model

/**
 * Represents student academic details in MyGPM.
 * Matches API Contract v3.0 Database Schema: students table
 * Fields: id, profile_id, class_id, shift_id, roll_number, status
 */
data class Student(
    val id: String,
    val profileId: String,
    val classId: String,
    val shiftId: String,
    val rollNumber: String,
    val status: String // "active" | "inactive"
)
