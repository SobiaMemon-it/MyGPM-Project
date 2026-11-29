package com.example.studentappgpm.data.mock

import com.example.studentappgpm.data.model.ClassEntity
import com.example.studentappgpm.data.model.Department
import com.example.studentappgpm.data.model.Profile
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.Shift
import com.example.studentappgpm.data.model.Student
import com.example.studentappgpm.data.repository.StudentRepository
import kotlinx.coroutines.delay

/**
 * Mock Student Repository providing simulated GPM student details and academic master data.
 *
 * Provides only the data relevant to the current frontend scope:
 * - Department: Information Technology
 * - Classes: First Year, Second Year, Third Year (IT)
 * - Shifts: First Shift, Second Shift
 *
 * This mock implementation will be replaced by a real backend
 * implementation (GET /students/me, GET /departments, GET /classes)
 * via the StudentRepository interface.
 */
class MockStudentRepository(
    private val mockAuthRepo: MockAuthRepository
) : StudentRepository {

    private val departments = listOf(
        Department(id = "dept_it_01", code = "IT", name = "Information Technology", createdAt = "2024-01-01T00:00:00Z")
    )

    private val classes = listOf(
        ClassEntity(id = "cls_fyit", departmentId = "dept_it_01", name = "First Year", semester = 1, academicYear = "2024-2025", createdAt = "2024-06-01T00:00:00Z"),
        ClassEntity(id = "cls_syit", departmentId = "dept_it_01", name = "Second Year", semester = 3, academicYear = "2024-2025", createdAt = "2024-06-01T00:00:00Z"),
        ClassEntity(id = "cls_tyit", departmentId = "dept_it_01", name = "Third Year", semester = 5, academicYear = "2024-2025", createdAt = "2024-06-01T00:00:00Z")
    )

    private val shifts = listOf(
        Shift(id = "shift_1", classId = "cls_tyit", name = "First Shift", createdAt = "2024-06-01T00:00:00Z"),
        Shift(id = "shift_2", classId = "cls_tyit", name = "Second Shift", createdAt = "2024-06-01T00:00:00Z")
    )

    private var currentStudent: Student = Student(
        id = "std_it_2024_01",
        profileId = "usr_gpm_it_101",
        classId = "cls_tyit",
        shiftId = "shift_1",
        rollNumber = "FS24IF005",
        status = "active"
    )

    override suspend fun getOwnProfile(): ResourceResult<Profile> {
        delay(300)
        val session = mockAuthRepo.getCurrentSession()
        return if (session != null) {
            ResourceResult.Success(session.userProfile)
        } else {
            ResourceResult.Success(
                Profile(
                    id = "usr_gpm_it_101",
                    role = "student",
                    fullName = "Aarav Sharma",
                    enrollmentNumber = "FS24IF005",
                    departmentId = "dept_it_01",
                    createdAt = "2024-07-15T09:00:00Z",
                    updatedAt = "2024-07-15T09:00:00Z"
                )
            )
        }
    }

    override suspend fun getStudentDetails(profileId: String): ResourceResult<Student> {
        delay(300)
        return ResourceResult.Success(currentStudent)
    }

    override suspend fun getDepartments(): ResourceResult<List<Department>> {
        return ResourceResult.Success(departments)
    }

    override suspend fun getClasses(departmentId: String?): ResourceResult<List<ClassEntity>> {
        val filtered = if (departmentId != null) {
            classes.filter { it.departmentId == departmentId }
        } else {
            classes
        }
        return ResourceResult.Success(filtered)
    }

    override suspend fun getShifts(classId: String?): ResourceResult<List<Shift>> {
        return ResourceResult.Success(shifts)
    }

    override suspend fun saveStudentDetails(
        name: String,
        enrollmentNo: String,
        departmentId: String,
        year: String,
        term: String,
        shiftId: String
    ): ResourceResult<Boolean> {
        delay(400)
        currentStudent = currentStudent.copy(
            shiftId = shiftId,
            rollNumber = enrollmentNo
        )
        return ResourceResult.Success(true)
    }
}
