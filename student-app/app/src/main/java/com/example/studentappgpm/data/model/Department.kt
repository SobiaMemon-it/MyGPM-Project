package com.example.studentappgpm.data.model

/**
 * Represents an academic department at Government Polytechnic Mumbai.
 * Matches API Contract v3.0 Database Schema: departments table
 * Fields: id, code, name, created_at
 */
data class Department(
    val id: String,
    val code: String,
    val name: String,
    val createdAt: String
)
