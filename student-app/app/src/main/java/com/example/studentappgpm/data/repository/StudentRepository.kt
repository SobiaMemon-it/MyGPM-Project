package com.example.studentappgpm.data.repository

import com.example.studentappgpm.data.model.ClassEntity
import com.example.studentappgpm.data.model.Department
import com.example.studentappgpm.data.model.Profile
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.model.Shift
import com.example.studentappgpm.data.model.Student

/**
 * Student and academic metadata repository interface.
 * Abstracts /students/me, /departments, /classes, and shift retrieval.
 */
interface StudentRepository {
    suspend fun getOwnProfile(): ResourceResult<Profile>
    suspend fun getStudentDetails(profileId: String): ResourceResult<Student>
    suspend fun getDepartments(): ResourceResult<List<Department>>
    suspend fun getClasses(departmentId: String? = null): ResourceResult<List<ClassEntity>>
    suspend fun getShifts(classId: String? = null): ResourceResult<List<Shift>>
    suspend fun saveStudentDetails(
        name: String,
        enrollmentNo: String,
        departmentId: String,
        year: String,
        term: String,
        shiftId: String
    ): ResourceResult<Boolean>
}
