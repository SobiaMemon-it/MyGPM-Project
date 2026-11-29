package com.example.studentappgpm.data.model

/**
 * Represents an academic shift at Government Polytechnic Mumbai.
 * Matches API Contract v3.0 Database Schema: shifts table
 * Fields: id, class_id, name, created_at
 */
data class Shift(
    val id: String,
    val classId: String,
    val name: String,
    val createdAt: String
)
