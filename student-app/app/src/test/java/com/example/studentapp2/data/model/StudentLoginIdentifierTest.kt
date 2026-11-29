package com.example.studentapp2.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentLoginIdentifierTest {
    @Test
    fun `enrollment number becomes internal login email`() {
        assertEquals(
            "ss24if002@gpm.ac.in",
            StudentLoginIdentifier.normalize(" SS24IF2 ").getOrThrow()
        )
    }

    @Test
    fun `invalid enrollment number is rejected`() {
        val result = StudentLoginIdentifier.normalize("student@gmail.com")
        assertTrue(result.isFailure)
        assertEquals("Enter a valid enrollment number, for example SS24IF002", result.exceptionOrNull()?.message)
    }
}
