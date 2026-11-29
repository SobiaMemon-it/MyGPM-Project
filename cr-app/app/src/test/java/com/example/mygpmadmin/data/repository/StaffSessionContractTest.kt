package com.example.mygpmadmin.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class StaffSessionContractTest {
    @Test
    fun teacherProfileRoutesToUnifiedStaffDashboard() {
        val session = StaffSession(
            profileId = "profile-1",
            email = "teacher@gpm.ac.in",
            fullName = "Faculty User",
            role = StaffRole.TEACHER
        )

        assertEquals("staff_dashboard", session.homeRoute)
    }

    @Test
    fun crProfileRoutesToUnifiedStaffDashboard() {
        val session = StaffSession(
            profileId = "profile-2",
            email = "cr@gpm.ac.in",
            fullName = "Class Representative",
            role = StaffRole.CR,
            enrollmentNumber = "SS24IF002"
        )

        assertEquals("staff_dashboard", session.homeRoute)
    }

    @Test
    fun unsupportedRolesAreRejectedByRoleParser() {
        assertEquals(null, StaffRole.fromDatabaseValue("student"))
        assertEquals(null, StaffRole.fromDatabaseValue("admin"))
    }
}
