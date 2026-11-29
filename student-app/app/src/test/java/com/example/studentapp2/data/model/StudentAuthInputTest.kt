package com.example.studentapp2.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentAuthInputTest {
    @Test
    fun enrollmentIsNormalizedWithoutCreatingAnEmail() {
        assertEquals(
            "SS24IF002",
            StudentEnrollmentNumber.normalize("  ss24if02  ").getOrThrow()
        )
    }

    @Test
    fun blankEnrollmentIsRejected() {
        val error = StudentEnrollmentNumber.normalize("   ").exceptionOrNull()

        assertTrue(error is InvalidEnrollmentNumberException)
        assertEquals("Enter your enrollment number", error?.message)
    }

    @Test
    fun malformedEnrollmentIsRejected() {
        val error = StudentEnrollmentNumber.normalize("student@gmail.com").exceptionOrNull()

        assertTrue(error is InvalidEnrollmentNumberException)
    }

    @Test
    fun emailIsTrimmedAndNormalized() {
        assertEquals(
            "student@gmail.com",
            StudentEmail.normalize("  Student@Gmail.com ").getOrThrow()
        )
    }

    @Test
    fun blankEmailIsRejected() {
        assertTrue(StudentEmail.normalize(" ").exceptionOrNull() is InvalidEmailException)
    }

    @Test
    fun malformedEmailIsRejected() {
        assertTrue(StudentEmail.normalize("student-at-gmail").exceptionOrNull() is InvalidEmailException)
    }
}
