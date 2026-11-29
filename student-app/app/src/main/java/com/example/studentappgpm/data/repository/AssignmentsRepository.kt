package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.AssignmentItem
import com.example.studentappgpm.data.model.ResourceResult

/**
 * Repository interface for Assignments screen data.
 *
 * Current implementation uses MockAssignmentsRepository with temporary mock data.
 * In future milestones, this interface will be implemented by a real
 * repository calling MyGPM API Contract v3.0 endpoints:
 * - GET /assignments
 *
 * NOTE: POST /assignments and PUT /assignments/{id} are for authorized users
 * (teachers/admins) and are NOT part of the student Assignments screen.
 */
interface AssignmentsRepository {
    /** Fetch all assignments available to the authenticated student. */
    suspend fun getAssignments(): ResourceResult<List<AssignmentItem>>

    /** Search/filter assignments by query string (subject, name, description). */
    suspend fun searchAssignments(query: String): ResourceResult<List<AssignmentItem>>

    /** Fetch a single assignment by ID. */
    suspend fun getAssignmentById(id: String): ResourceResult<AssignmentItem?>
}
