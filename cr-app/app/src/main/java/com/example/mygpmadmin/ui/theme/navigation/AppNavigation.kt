package com.example.mygpmadmin.ui.theme.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.example.mygpmadmin.data.cache.StaffScheduleCache
import com.example.mygpmadmin.data.repository.AttendanceRepositoryFactory
import com.example.mygpmadmin.data.repository.AuthRepositoryFactory
import com.example.mygpmadmin.data.repository.NotesRepositoryFactory
import com.example.mygpmadmin.data.repository.NoticesRepositoryFactory
import com.example.mygpmadmin.data.repository.StaffRole
import com.example.mygpmadmin.ui.theme.screens.attendance.AttendanceViewModel
import com.example.mygpmadmin.ui.theme.screens.attendance.AttendanceViewModelFactory
import com.example.mygpmadmin.ui.theme.screens.login.LoginViewModel
import com.example.mygpmadmin.ui.theme.screens.login.LoginViewModelFactory
import com.example.mygpmadmin.ui.theme.screens.login.SessionViewModel
import com.example.mygpmadmin.ui.theme.screens.notes.NotesViewModel
import com.example.mygpmadmin.ui.theme.screens.notes.NotesViewModelFactory
import com.example.mygpmadmin.ui.theme.screens.notices.NoticesViewModel
import com.example.mygpmadmin.ui.theme.screens.notices.NoticesViewModelFactory
import com.example.mygpmadmin.util.AndroidLocationSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mygpmadmin.ui.theme.screens.*
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets


object AdminRoutes {

    const val SPLASH = "splash"
    const val LOGIN = "login"

    const val STAFF = "staff_dashboard"

    const val ATTENDANCE = "attendance"
    const val NOTES = "notes"
    const val ASSIGNMENTS = "assignments"
    const val NOTICES = "notices"

    const val CURRICULUM = "curriculum"
    const val CURRICULUM_SUBJECT = "curriculum_subject/{code}"

    const val PROFILE = "profile"

    const val CR_PERMISSIONS = "cr_permissions"
    const val MY_PERMISSIONS = "my_permissions"

    const val STUDENTS = "students"

    const val CORRECTIONS = "attendance_corrections"

    const val ASSIGNMENT_DETAIL = "assignment_detail/{title}"
}


@Composable
fun AppNavigation() {

    val navController = rememberNavController()
    val authRepository = remember { AuthRepositoryFactory.create() }
    val viewModelFactory = remember { LoginViewModelFactory(authRepository) }
    val loginViewModel: LoginViewModel = viewModel(factory = viewModelFactory)
    val sessionViewModel: SessionViewModel = viewModel(factory = viewModelFactory)

    // applicationContext so the ViewModel never pins an Activity.
    val appContext = LocalContext.current.applicationContext
    val attendanceViewModel: AttendanceViewModel = viewModel(
        factory = remember {
            AttendanceViewModelFactory(
                AttendanceRepositoryFactory.create(),
                AndroidLocationSource(appContext)
            )
        }
    )

    val notesViewModel: NotesViewModel = viewModel(
        factory = remember { NotesViewModelFactory(NotesRepositoryFactory.create()) }
    )

    val noticesViewModel: NoticesViewModel = viewModel(
        factory = remember { NoticesViewModelFactory(NoticesRepositoryFactory.create()) }
    )

    var role by rememberSaveable {
        mutableStateOf("cr")
    }

    var fullName by rememberSaveable {
        mutableStateOf("")
    }

    var email by rememberSaveable {
        mutableStateOf("")
    }

    fun setSession(
        loggedRole: String,
        loggedName: String,
        loggedEmail: String
    ) {
        role = loggedRole
        fullName = loggedName
        email = loggedEmail
    }

    /**
     * `rememberSaveable` does not survive Android recreating the process, but the nav back
     * stack does. That left the shell rendering a blank name until the next fresh login.
     */
    val sessionState by sessionViewModel.uiState.collectAsState()

    // After process recreation the restored back stack skips the splash destination, so
    // nothing would otherwise ask the ViewModel who is signed in.
    LaunchedEffect(Unit) {
        if (fullName.isBlank() && sessionState.session == null) {
            sessionViewModel.restore { session ->
                if (session != null) {
                    setSession(session.role.databaseValue, session.fullName, session.email)
                }
            }
        }
    }

    LaunchedEffect(sessionState.session?.profileId) {
        val session = sessionState.session ?: return@LaunchedEffect
        if (fullName.isBlank() || email.isBlank()) {
            setSession(session.role.databaseValue, session.fullName, session.email)
        }
    }

    fun logout() {
        sessionViewModel.signOut {
            role = "cr"
            fullName = ""
            email = ""
            // The timetable is cached on device, so it has to go when the member does.
            // Otherwise whoever signs in next would briefly see the previous member's
            // lectures on a shared or lab device.
            StaffScheduleCache(appContext).clear()
            navController.navigate(AdminRoutes.LOGIN) { popUpTo(0) }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AdminRoutes.SPLASH
    ) {

        // ---------------------------------------------------------
        // SPLASH
        // ---------------------------------------------------------

        composable(AdminRoutes.SPLASH) {
            SplashScreen {
                sessionViewModel.restore { session ->
                    if (session != null) {
                        setSession(
                            session.role.databaseValue,
                            session.fullName,
                            session.email
                        )
                    }
                    navController.navigate(session?.homeRoute ?: AdminRoutes.LOGIN) {
                        popUpTo(AdminRoutes.SPLASH) { inclusive = true }
                    }
                }
            }
        }


        // ---------------------------------------------------------
        // LOGIN
        // ---------------------------------------------------------

        composable(AdminRoutes.LOGIN) {
            LoginScreen(
                viewModel = loginViewModel,
                onAuthenticated = { session ->
                    setSession(
                        session.role.databaseValue,
                        session.fullName,
                        session.email
                    )
                    sessionViewModel.onSignedIn(session)
                    navController.navigate(session.homeRoute) {
                        popUpTo(AdminRoutes.LOGIN) { inclusive = true }
                    }
                }
            )
        }


        // ---------------------------------------------------------
        // TEACHER PROFILE
        // ---------------------------------------------------------

        composable(
            "teacher_profile/{username}",
            arguments = listOf(
                navArgument("username") {
                    type = NavType.StringType
                }
            )
        ) { entry ->

            TeacherProfileScreen(
                navController,
                entry.arguments?.getString("username") ?: ""
            )
        }


        // ---------------------------------------------------------
        // CR PROFILE
        // ---------------------------------------------------------

        composable("cr_profile") {

            CRProfileScreen(navController)
        }


        // ---------------------------------------------------------
        // SUCCESS
        // ---------------------------------------------------------

        composable(
            "success/{role}",
            arguments = listOf(
                navArgument("role") {
                    type = NavType.StringType
                }
            )
        ) { entry ->

            SuccessScreen(
                navController,
                entry.arguments?.getString("role") ?: "cr"
            )
        }


        // ---------------------------------------------------------
        // STAFF HOME
        // ---------------------------------------------------------

        composable(AdminRoutes.STAFF) {
            HomePageScreen(
                navController,
                fullName,
                onLogout = ::logout,
                // One cache for the whole nav graph, so the timetable is read from disk
                // rather than refetched each time this screen is composed.
                scheduleCache = remember { StaffScheduleCache(appContext) }
            )
        }


        // ---------------------------------------------------------
        // ATTENDANCE
        // ---------------------------------------------------------

        composable(AdminRoutes.ATTENDANCE) {

            AttendanceScreen(
                navController,
                role,
                fullName,
                attendanceViewModel
            )
        }


        // ---------------------------------------------------------
        // NOTES
        // ---------------------------------------------------------

        composable(AdminRoutes.NOTES) {

            ResourceNotesScreen(
                navController,
                role,
                notesViewModel
            )
        }


        // ---------------------------------------------------------
        // ASSIGNMENTS
        // ---------------------------------------------------------

        composable(AdminRoutes.ASSIGNMENTS) {

            AssignmentsScreen(
                navController,
                role
            )
        }


        // ---------------------------------------------------------
        // ASSIGNMENT DETAIL
        // ---------------------------------------------------------

        composable(
            AdminRoutes.ASSIGNMENT_DETAIL,
            arguments = listOf(
                navArgument("title") {
                    type = NavType.StringType
                }
            )
        ) { entry ->

            val title = URLDecoder.decode(
                entry.arguments?.getString("title") ?: "Assignment",
                StandardCharsets.UTF_8.toString()
            )

            AssignmentDetailScreen(
                navController,
                role,
                title
            )
        }


        // ---------------------------------------------------------
        // NOTICES
        // ---------------------------------------------------------

        composable(AdminRoutes.NOTICES) {
            NoticesScreen(
                navController = navController,
                role = role,
                noticesViewModel = noticesViewModel
            )
        }


        // ---------------------------------------------------------
        // CURRICULUM
        // ---------------------------------------------------------

        composable(AdminRoutes.CURRICULUM) {

            CurriculumScreen(
                navController,
                role,
                fullName
            )
        }


        // ---------------------------------------------------------
        // CURRICULUM SUBJECT
        // ---------------------------------------------------------

        composable(
            AdminRoutes.CURRICULUM_SUBJECT,
            arguments = listOf(
                navArgument("code") {
                    type = NavType.StringType
                }
            )
        ) { entry ->

            CurriculumSubjectScreen(
                navController,
                role,
                fullName,
                URLDecoder.decode(
                    entry.arguments?.getString("code") ?: "Subject",
                    StandardCharsets.UTF_8.toString()
                )
            )
        }


        // ---------------------------------------------------------
        // PROFILE
        // ---------------------------------------------------------

        composable(AdminRoutes.PROFILE) {

            ProfileScreen(
                navController,
                role,
                fullName,
                email
            )
        }


        // ---------------------------------------------------------
        // HELP & SUPPORT
        // ---------------------------------------------------------

        composable("profile_help") {

            BlankProfilePage(
                navController = navController,
                title = "Help & Support",
                subtitle = "Help and support information will be available here."
            )
        }


        // ---------------------------------------------------------
        // ABOUT MYGPM
        // ---------------------------------------------------------

        composable("about_mygpm") {

            BlankProfilePage(
                navController = navController,
                title = "About MyGPM",
                subtitle = "Information about the MyGPM application will be available here."
            )
        }


        // ---------------------------------------------------------
        // CR PERMISSIONS
        // ---------------------------------------------------------

        composable(AdminRoutes.CR_PERMISSIONS) {
            navController.navigate(AdminRoutes.PROFILE) {
                popUpTo(AdminRoutes.CR_PERMISSIONS) { inclusive = true }
            }
        }


        // ---------------------------------------------------------
        // MY CR PERMISSIONS
        // ---------------------------------------------------------

        composable(AdminRoutes.MY_PERMISSIONS) {
            navController.navigate(AdminRoutes.PROFILE) {
                popUpTo(AdminRoutes.MY_PERMISSIONS) { inclusive = true }
            }
        }


        // ---------------------------------------------------------
        // STUDENTS
        // ---------------------------------------------------------

        composable(AdminRoutes.STUDENTS) {

            StudentsScreen(
                navController,
                role
            )
        }


        // ---------------------------------------------------------
        // ATTENDANCE CORRECTIONS
        // ---------------------------------------------------------

        composable(AdminRoutes.CORRECTIONS) {

            AttendanceCorrectionsScreen(
                navController,
                role,
                fullName,
                attendanceViewModel
            )
        }
    }
}


// ================================================================
// BLANK PROFILE PAGE
// ================================================================

@Composable
fun BlankProfilePage(
    navController: NavController,
    title: String,
    subtitle: String
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {

        IconButton(
            onClick = {
                navController.popBackStack()
            }
        ) {

            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back"
            )
        }

        Spacer(
            modifier = Modifier.padding(top = 32.dp)
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(
                modifier = Modifier.padding(top = 10.dp)
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}


// ================================================================
// ROUTE ENCODER
// ================================================================

fun encodeRoutePart(value: String): String {

    return URLEncoder.encode(
        value,
        StandardCharsets.UTF_8.toString()
    )
}