package com.example.studentappgpm.data.model

/**
 * Domain & UI models for the MyGPM Curriculum screen.
 *
 * Structured for easy future mapping to MyGPM API Contract v3.0:
 * - GET /curriculum  → CurriculumData / SemesterInfo / SubjectInfo
 * - PUT /curriculum/progress → progress updates (not implemented yet)
 *
 * Current implementation uses mock data only.
 * ALL data classes here are TEMPORARY until real API integration.
 *
 * IMPORTANT:
 * - Do NOT invent fields beyond the approved API contract.
 * - Do NOT add progress fields unless supported by PUT /curriculum/progress.
 * - When backend is connected, map GET /curriculum response to these models.
 */

/**
 * Top-level curriculum information for a diploma programme.
 */
data class CurriculumData(
    val programName: String,
    val branch: String,
    val branchCode: String,
    val totalSemesters: Int,
    val semesters: List<SemesterInfo>
)

/**
 * Individual semester within the curriculum.
 */
data class SemesterInfo(
    val semesterNumber: Int,
    val title: String,
    val totalSubjects: Int,
    val totalCredits: Int,
    val subjects: List<SubjectInfo>
)

/**
 * Individual subject within a semester.
 */
data class SubjectInfo(
    val id: String,
    val name: String,
    val code: String = "",
    val credits: Int = 4
)

/**
 * Pastel color theme for each semester card's number container.
 * Each semester gets a distinct, soft pastel background.
 */
enum class SemesterPastelTheme {
    LAVENDER,   // Sem 1 – soft purple/lavender
    GREEN,      // Sem 2 – soft green
    MINT,       // Sem 3 – soft mint/teal
    PINK,       // Sem 4 – soft pink/rose
    PEACH,      // Sem 5 – soft orange/peach
    CORAL       // Sem 6 – soft red/coral
}
