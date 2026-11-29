package com.example.studentappgpm.data.mock

import com.example.studentappgpm.data.model.AssignmentItem
import com.example.studentappgpm.data.model.AssignmentSubjectIcon
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.AssignmentsRepository
import kotlinx.coroutines.delay

/**
 * Mock implementation of AssignmentsRepository for frontend development.
 * Aligned with 3rd Year Information Technology curriculum (Semester 5).
 */
class MockAssignmentsRepository : AssignmentsRepository {

    // ── Temporary Mock Assignments Data ──────────────────────────────────

    private val mockAssignments = listOf(
        AssignmentItem(
            id = "assign_001",
            subjectName = "Mobile Application Development",
            description = "Design and implement Jetpack Compose Student Portal Navigation & State Management.",
            assignmentName = "Assignment 3",
            dueDate = "28 Sep 2026",
            subjectIcon = AssignmentSubjectIcon.CODE
        ),
        AssignmentItem(
            id = "assign_002",
            subjectName = "Cloud Computing",
            description = "Setup EC2 instance on AWS Educate and configure Docker containerized Nginx web server.",
            assignmentName = "Assignment 2",
            dueDate = "30 Sep 2026",
            subjectIcon = AssignmentSubjectIcon.CLOUD
        ),
        AssignmentItem(
            id = "assign_003",
            subjectName = "Software Testing & QA",
            description = "Design black box boundary value test cases and test suites for login authentication module.",
            assignmentName = "Assignment 4",
            dueDate = "02 Oct 2026",
            subjectIcon = AssignmentSubjectIcon.COMPUTER
        ),
        AssignmentItem(
            id = "assign_004",
            subjectName = "Network & Information Security",
            description = "Implement RSA Key Generation & Encryption/Decryption algorithm with step-by-step mathematical proof.",
            assignmentName = "Assignment 2",
            dueDate = "05 Oct 2026",
            subjectIcon = AssignmentSubjectIcon.SECURITY
        ),
        AssignmentItem(
            id = "assign_005",
            subjectName = "Major Project",
            description = "Submit Project Synopsis in prescribed IEEE format along with proposed architecture diagram and tech stack.",
            assignmentName = "Phase 1 Submission",
            dueDate = "10 Oct 2026",
            subjectIcon = AssignmentSubjectIcon.NETWORK
        )
    )

    override suspend fun getAssignments(): ResourceResult<List<AssignmentItem>> {
        delay(300)
        return ResourceResult.Success(mockAssignments)
    }

    override suspend fun searchAssignments(query: String): ResourceResult<List<AssignmentItem>> {
        delay(150)
        if (query.isBlank()) return ResourceResult.Success(mockAssignments)
        val filtered = mockAssignments.filter {
            it.subjectName.contains(query, ignoreCase = true) ||
            it.assignmentName.contains(query, ignoreCase = true) ||
            it.description.contains(query, ignoreCase = true)
        }
        return ResourceResult.Success(filtered)
    }

    override suspend fun getAssignmentById(id: String): ResourceResult<AssignmentItem?> {
        delay(100)
        return ResourceResult.Success(mockAssignments.find { it.id == id })
    }
}
