package com.example.studentappgpm.data.model

/**
 * Domain & UI models for the MyGPM Assignments screen.
 *
 * Structured for easy future mapping to MyGPM API Contract v3.0:
 * - GET /assignments → AssignmentItem
 *
 * Current implementation uses mock data only.
 * All mock data is TEMPORARY and must be replaced with real API data
 * when the backend is connected.
 */

/**
 * Subject icon visual type for the assignment card's pastel icon container.
 * Each type maps to a distinct canvas-drawn icon and a pastel background color.
 */
enum class AssignmentSubjectIcon {
    CODE,       // Code brackets </> for Python Programming (purple)
    NETWORK,    // Network/nodes icon for Computer Networks (green)
    COMPUTER,   // Monitor/desktop icon for Operating Systems (pink/red)
    CLOUD,      // Cloud icon for Cloud Computing (blue)
    SECURITY    // Shield/checkmark icon for Network Information Security (yellow/gold)
}

/**
 * Model representing an individual assignment item.
 * Maps conceptually to a future GET /assignments response item.
 *
 * NOTE: There is intentionally NO status field (completed/pending/overdue).
 * The real TR/assignment system does not provide such categorization
 * for the student screen.
 */
data class AssignmentItem(
    val id: String,
    val subjectName: String,
    val description: String,
    val assignmentName: String,
    val dueDate: String,
    val subjectIcon: AssignmentSubjectIcon = AssignmentSubjectIcon.CODE,
    val driveUrl: String? = "https://drive.google.com"
)
