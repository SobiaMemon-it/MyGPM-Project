package com.example.studentappgpm.data.mock

import com.example.studentappgpm.data.model.CurriculumData
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.SemesterInfo
import com.example.studentappgpm.data.model.SubjectInfo
import com.example.studentappgpm.data.repository.CurriculumRepository
import kotlinx.coroutines.delay

/**
 * Mock implementation of CurriculumRepository for frontend development.
 *
 * ALL DATA IN THIS FILE IS TEMPORARY MOCK DATA.
 * It must be replaced with real API data when the backend is connected.
 *
 * Future replacement:
 *   MockCurriculumRepository → RealCurriculumRepository
 *   Mock data → GET /curriculum from MyGPM API Contract v3.0
 *
 * When the backend curriculum changes, the student screen should
 * display the updated data automatically via GET /curriculum.
 *
 * Do NOT permanently hard-code these six semesters.
 * Do NOT require manually editing Kotlin code when curriculum data changes.
 */
class MockCurriculumRepository : CurriculumRepository {

    // ── Temporary Mock Curriculum Data ───────────────────────────────────

    private val mockCurriculum = CurriculumData(
        programName = "Diploma in Information Technology",
        branch = "Information Technology",
        branchCode = "IT",
        totalSemesters = 6,
        semesters = listOf(
            SemesterInfo(
                semesterNumber = 1,
                title = "Semester 1",
                totalSubjects = 6,
                totalCredits = 24,
                subjects = listOf(
                    SubjectInfo("s1_01", "Programming in C"),
                    SubjectInfo("s1_02", "Discrete Mathematics"),
                    SubjectInfo("s1_03", "Digital Electronics"),
                    SubjectInfo("s1_04", "Computer Fundamentals"),
                    SubjectInfo("s1_05", "Communication Skills"),
                    SubjectInfo("s1_06", "Engineering Mathematics")
                )
            ),
            SemesterInfo(
                semesterNumber = 2,
                title = "Semester 2",
                totalSubjects = 6,
                totalCredits = 24,
                subjects = listOf(
                    SubjectInfo("s2_01", "Data Structures"),
                    SubjectInfo("s2_02", "Object Oriented Programming"),
                    SubjectInfo("s2_03", "Computer Organization"),
                    SubjectInfo("s2_04", "Database Fundamentals"),
                    SubjectInfo("s2_05", "Web Fundamentals"),
                    SubjectInfo("s2_06", "Applied Mathematics")
                )
            ),
            SemesterInfo(
                semesterNumber = 3,
                title = "Semester 3",
                totalSubjects = 6,
                totalCredits = 24,
                subjects = listOf(
                    SubjectInfo("s3_01", "Database Management Systems"),
                    SubjectInfo("s3_02", "Operating Systems"),
                    SubjectInfo("s3_03", "Computer Networks"),
                    SubjectInfo("s3_04", "Python Programming"),
                    SubjectInfo("s3_05", "Software Testing"),
                    SubjectInfo("s3_06", "Network Information Security")
                )
            ),
            SemesterInfo(
                semesterNumber = 4,
                title = "Semester 4",
                totalSubjects = 6,
                totalCredits = 24,
                subjects = listOf(
                    SubjectInfo("s4_01", "Web Technology"),
                    SubjectInfo("s4_02", "Software Engineering"),
                    SubjectInfo("s4_03", "Java Programming"),
                    SubjectInfo("s4_04", "Computer Graphics"),
                    SubjectInfo("s4_05", "Advanced Database Systems"),
                    SubjectInfo("s4_06", "Project Development")
                )
            ),
            SemesterInfo(
                semesterNumber = 5,
                title = "Semester 5",
                totalSubjects = 6,
                totalCredits = 24,
                subjects = listOf(
                    SubjectInfo("s5_01", "Cloud Computing"),
                    SubjectInfo("s5_02", "Information Security"),
                    SubjectInfo("s5_03", "Artificial Intelligence"),
                    SubjectInfo("s5_04", "Mobile Computing"),
                    SubjectInfo("s5_05", "Advanced Networking"),
                    SubjectInfo("s5_06", "Software Project Management")
                )
            ),
            SemesterInfo(
                semesterNumber = 6,
                title = "Semester 6",
                totalSubjects = 6,
                totalCredits = 24,
                subjects = listOf(
                    SubjectInfo("s6_01", "Mobile Application Development"),
                    SubjectInfo("s6_02", "Internet of Things"),
                    SubjectInfo("s6_03", "Project Work"),
                    SubjectInfo("s6_04", "Advanced Web Development"),
                    SubjectInfo("s6_05", "Emerging Technologies"),
                    SubjectInfo("s6_06", "Professional Practice")
                )
            )
        )
    )

    // ── Repository Methods ───────────────────────────────────────────────

    override suspend fun getCurriculum(): ResourceResult<CurriculumData> {
        delay(200) // Simulate brief network fetch
        return ResourceResult.Success(mockCurriculum)
    }

    override suspend fun getSemesterDetails(semesterNumber: Int): ResourceResult<SemesterInfo?> {
        delay(150)
        val semester = mockCurriculum.semesters.find { it.semesterNumber == semesterNumber }
        return ResourceResult.Success(semester)
    }

    override suspend fun searchSubjects(query: String): ResourceResult<CurriculumData> {
        delay(150)
        val lowerQuery = query.lowercase().trim()
        if (lowerQuery.isEmpty()) {
            return ResourceResult.Success(mockCurriculum)
        }
        val filteredSemesters = mockCurriculum.semesters.map { semester ->
            val filteredSubjects = semester.subjects.filter { subject ->
                subject.name.lowercase().contains(lowerQuery) ||
                    subject.code.lowercase().contains(lowerQuery)
            }
            semester.copy(
                subjects = filteredSubjects,
                totalSubjects = filteredSubjects.size
            )
        }.filter { it.subjects.isNotEmpty() }

        return ResourceResult.Success(
            mockCurriculum.copy(semesters = filteredSemesters)
        )
    }
}
