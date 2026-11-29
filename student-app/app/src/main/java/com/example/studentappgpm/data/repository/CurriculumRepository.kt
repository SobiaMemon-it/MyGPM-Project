package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.CurriculumData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.SemesterInfo

/**
 * Repository interface for Curriculum screen data.
 *
 * Current implementation uses MockCurriculumRepository with temporary mock data.
 * In future milestones, this interface will be implemented by a real
 * repository calling MyGPM API Contract v3.0 endpoints:
 * - GET  /curriculum           → view curriculum/progress
 * - PUT  /curriculum/progress  → update curriculum progress
 *
 * NOTE: Do NOT invent endpoints or fields beyond the approved contract.
 */
interface CurriculumRepository {
    /** Fetch the complete curriculum for the authenticated student's programme. */
    suspend fun getCurriculum(): ResourceResult<CurriculumData>

    /** Fetch a specific semester's details by semester number. */
    suspend fun getSemesterDetails(semesterNumber: Int): ResourceResult<SemesterInfo?>

    /** Search/filter subjects across all semesters by query string. */
    suspend fun searchSubjects(query: String): ResourceResult<CurriculumData>
}
