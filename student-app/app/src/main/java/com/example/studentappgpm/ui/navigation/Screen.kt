package com.example.studentappgpm.ui.navigation

/**
 * Sealed destination representing the app screens.
 *
 * There is no splash destination. The launch screen is owned by the system from API 31
 * (see res/values-v31/themes.xml) and the first in-app screen is chosen from the cached
 * session, so there is nothing for a Compose splash route to do.
 *
 * Flow: Login -> Student Details -> Dashboard
 */
sealed class Screen(val route: String) {
    object Login : Screen("login")
    object StudentDetails : Screen("student_details")

    /** Primary Home / Dashboard Screen */
    object Dashboard : Screen("dashboard")

    /** Secondary feature screens (minimal placeholders for navigation) */
    object Attendance : Screen("attendance")
    object Notes : Screen("notes")
    object Notices : Screen("notices")
    object Assignments : Screen("assignments")
    object CollegeHub : Screen("college_hub")
    object Curriculum : Screen("curriculum")
    object Profile : Screen("profile")

    /** Profile sub-destinations (Help & Support, About MyGPM) */
    object HelpSupport : Screen("help_support")
    object AboutMyGpm : Screen("about_my_gpm")

    /** Semester Details destination (navigated from Curriculum semester cards) */
    data class SemesterDetail(val semesterNumber: Int) : Screen("semester_detail_$semesterNumber")
}

internal fun destinationAfterAuthenticatedLogin(): Screen = Screen.Dashboard

