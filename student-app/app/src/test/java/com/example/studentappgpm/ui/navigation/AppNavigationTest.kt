package com.example.studentappgpm.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppNavigationTest {
    @Test
    fun authenticatedLoginOpensDashboardInsteadOfProfileSetupFlow() {
        assertEquals(Screen.Dashboard, destinationAfterAuthenticatedLogin())
    }
}
