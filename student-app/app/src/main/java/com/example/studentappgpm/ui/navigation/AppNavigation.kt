package com.example.studentappgpm.ui.navigation

import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.studentapp2.data.cache.AttendanceCache
import com.example.studentapp2.data.cache.DisplayNameStore
import com.example.studentapp2.data.cache.SharedPrefsNotesCache
import com.example.studentapp2.data.cache.StudentContextCache
import com.example.studentapp2.data.cache.TimetableCache
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.StudentProfileSetup
import com.example.studentapp2.data.repository.StudentRepositoryFactory
import com.example.studentappgpm.data.repository.SupabaseDashboardRepository
import com.example.studentappgpm.data.repository.SupabaseNotesRepository
import com.example.studentappgpm.data.mock.MockAttendanceRepository
import com.example.studentappgpm.data.mock.MockCollegeHubRepository
import com.example.studentappgpm.data.mock.MockDashboardRepository
import com.example.studentappgpm.data.repository.SupabaseNoticesRepository
import com.example.studentappgpm.data.mock.MockAssignmentsRepository
import com.example.studentappgpm.data.mock.MockCurriculumRepository
import com.example.studentappgpm.ui.components.GpmNavigationDrawerSheet
import com.example.studentappgpm.ui.screens.about.AboutMyGpmScreen
import com.example.studentappgpm.ui.screens.attendance.AttendanceScreen
import com.example.studentappgpm.ui.screens.attendance.AttendanceViewModel
import com.example.studentappgpm.ui.screens.assignments.AssignmentsScreen
import com.example.studentappgpm.ui.screens.assignments.AssignmentsViewModel
import com.example.studentappgpm.ui.screens.collegehub.CollegeHubScreen
import com.example.studentappgpm.ui.screens.collegehub.CollegeHubViewModel
import com.example.studentappgpm.ui.screens.curriculum.CurriculumScreen
import com.example.studentappgpm.ui.screens.curriculum.CurriculumViewModel
import com.example.studentappgpm.ui.screens.dashboard.DashboardScreen
import com.example.studentappgpm.ui.screens.dashboard.DashboardViewModel
import com.example.studentappgpm.ui.screens.notes.NotesScreen
import com.example.studentappgpm.ui.screens.notes.NotesViewModel
import com.example.studentappgpm.ui.screens.notices.NoticesScreen
import com.example.studentappgpm.ui.screens.notices.NoticesViewModel
import com.example.studentappgpm.ui.screens.details.StudentDetailsScreen
import com.example.studentappgpm.ui.screens.details.StudentDetailsViewModel
import com.example.studentappgpm.ui.screens.login.LoginScreen
import com.example.studentappgpm.ui.screens.login.LoginViewModel
import com.example.studentappgpm.ui.screens.placeholder.PlaceholderDestinationScreen
import com.example.studentappgpm.ui.screens.placeholder.SimpleBlankScreen
import com.example.studentappgpm.ui.screens.profile.ProfileScreen
import com.example.studentappgpm.ui.screens.profile.ProfileViewModel
import kotlinx.coroutines.launch

/**
 * Main navigation controller managing screen transitions:
 * Splash -> Login -> StudentDetails -> Dashboard
 * and secondary feature destinations (Attendance, Notes, Notices, Assignments, College Hub, Curriculum, Profile).
 *
 * NOTE: There is strictly NO Timetable screen/route per specifications.
 */
@Composable
fun AppNavigation(
    modifier: Modifier = Modifier
) {
    var pendingProfileSetup by remember { mutableStateOf<StudentProfileSetup?>(null) }
    val context = LocalContext.current
    val studentContextCache = remember(context) { StudentContextCache(context) }

    // Mock repositories remain only for feature screens that do not yet have a Supabase contract.
    val sessionRepository = remember { StudentRepositoryFactory.create() }
    val timetableCache = remember(context) { TimetableCache(context) }
    // Device-local only. Keyed by profile id inside, so signing in as a different
    // student on a shared lab phone cannot inherit the previous student's name.
    val displayNameStore = remember(context) { DisplayNameStore(context) }
    val dashboardRepository = remember(studentContextCache, timetableCache, displayNameStore) {
        SupabaseDashboardRepository(studentContextCache, timetableCache, displayNameStore)
    }
    val notesCache = remember(context) { SharedPrefsNotesCache(context) }
    val notesRepository = remember(notesCache) {
        SupabaseNotesRepository(
            notesCache = notesCache,
            // Resolved per read so a sign-in as a different student cannot read the
            // previous student's mirror.
            studentIdProvider = { studentContextCache.loadLast()?.user?.authUserId?.toString() }
        )
    }
    val noticesRepository = remember { SupabaseNoticesRepository() }
    val assignmentsRepository = remember { MockAssignmentsRepository() }
    val attendanceCache = remember(context) { AttendanceCache(context) }
    val attendanceRepository = remember(studentContextCache, attendanceCache) {
        com.example.studentappgpm.data.repository.SupabaseAttendanceRepository(studentContextCache, attendanceCache)
    }
    val collegeHubRepository = remember { MockCollegeHubRepository() }
    val curriculumRepository = remember { MockCurriculumRepository() }

    // Screen ViewModels
    val loginViewModel = remember { LoginViewModel(sessionRepository) }
    val studentDetailsViewModel = pendingProfileSetup?.let { setup ->
        remember(setup) { StudentDetailsViewModel(sessionRepository, setup) }
    }
    val dashboardViewModel = remember {
        DashboardViewModel(
            dashboardRepository = dashboardRepository,
            notesRepository = notesRepository,
            noticesRepository = noticesRepository,
            assignmentsRepository = assignmentsRepository,
            curriculumRepository = curriculumRepository,
            collegeHubRepository = collegeHubRepository
        )
    }
    val notesViewModel = remember { NotesViewModel(notesRepository) }
    val noticesViewModel = remember { NoticesViewModel(noticesRepository) }
    val assignmentsViewModel = remember { AssignmentsViewModel(assignmentsRepository) }
    val attendanceViewModel = remember { AttendanceViewModel(attendanceRepository) }
    val collegeHubViewModel = remember { CollegeHubViewModel(collegeHubRepository, dashboardRepository) }
    val curriculumViewModel = remember { CurriculumViewModel(curriculumRepository) }
    val profileViewModel = remember { ProfileViewModel(studentContextCache, sessionRepository) }

    // Student profile info for shared drawer
    val profileUiState by profileViewModel.uiState.collectAsState()
    val profileBitmap: ImageBitmap? = remember(profileUiState.profilePictureUri) {
        profileUiState.profilePictureUri?.let { uri ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }.asImageBitmap()
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri).asImageBitmap()
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    // Shared drawer state & coroutine scope
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    // Navigation backstack.
    //
    // The first screen is decided synchronously from the cached session so a returning
    // student goes straight to the dashboard. There is no splash route to wait on: the
    // system owns the launch screen from API 31, and restoreSession corrects the landing
    // screen if the cache turned out to be stale (see the LaunchedEffect below).
    val backStack = remember {
        mutableStateListOf<Screen>(
            if (studentContextCache.loadLast() != null) Screen.Dashboard else Screen.Login
        )
    }
    val currentScreen = backStack.lastOrNull() ?: Screen.Login

    fun navigateTo(screen: Screen, clearBackstack: Boolean = false) {
        if (clearBackstack) {
            backStack.clear()
        }
        backStack.add(screen)
    }

    fun popBack(): Boolean {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
            return true
        }
        return false
    }

    fun backToDashboard() {
        val dashboardIndex = backStack.indexOfLast { it is Screen.Dashboard }
        if (dashboardIndex >= 0) {
            while (backStack.size > dashboardIndex + 1) {
                backStack.removeAt(backStack.size - 1)
            }
        } else {
            navigateTo(Screen.Dashboard, clearBackstack = true)
        }
    }

    fun navigateToMainScreen(target: Screen) {
        if (target == currentScreen) return
        if (target is Screen.Dashboard) {
            backToDashboard()
        } else {
            val targetIndex = backStack.indexOfLast { it::class == target::class }
            if (targetIndex >= 0) {
                while (backStack.size > targetIndex + 1) {
                    backStack.removeAt(backStack.size - 1)
                }
            } else {
                navigateTo(target)
            }
        }
    }

    // Restoring the session is asynchronous, so the first screen can only be guessed from
    // the cache up front. These callbacks correct that guess.
    //
    // They must navigate as well as populate state. The previous Compose splash performed
    // this navigation in its onFinished callback, which only fired after the splash had
    // held for over a second; removing the splash without moving it here would strand a
    // returning student on the login screen even though their session had just been
    // restored underneath them.
    LaunchedEffect(loginViewModel) {
        loginViewModel.restoreSession(
            onAuthenticated = { studentContext ->
                studentContextCache.save(studentContext)
                profileViewModel.updateFromContext(studentContext)
                dashboardViewModel.loadDashboardData()
                if (currentScreen !is Screen.Dashboard) {
                    navigateTo(destinationAfterAuthenticatedLogin(), clearBackstack = true)
                }
            },
            onProfileSetupRequired = { setup ->
                pendingProfileSetup = setup
                if (currentScreen !is Screen.StudentDetails) {
                    navigateTo(Screen.StudentDetails, clearBackstack = true)
                }
            }
        )
    }

    val currentRoute = when (currentScreen) {
        is Screen.Dashboard -> "dashboard"
        is Screen.Attendance -> "attendance"
        is Screen.Notes -> "notes"
        is Screen.Notices -> "notices"
        is Screen.Assignments -> "assignments"
        is Screen.CollegeHub -> "college_hub"
        is Screen.Curriculum -> "curriculum"
        is Screen.Profile -> "profile"
        else -> currentScreen.route
    }

    val isMainDestination = currentScreen in listOf(
        Screen.Dashboard,
        Screen.Attendance,
        Screen.Notes,
        Screen.Notices,
        Screen.Assignments,
        Screen.CollegeHub,
        Screen.Curriculum,
        Screen.Profile
    )

    // Handle system back press
    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && backStack.size > 1) {
        popBack()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isMainDestination,
        drawerContent = {
            GpmNavigationDrawerSheet(
                currentRoute = currentRoute,
                studentName = profileUiState.name,
                enrollmentNo = profileUiState.enrollmentNo,
                departmentYear = "${profileUiState.department} • ${profileUiState.year}",
                profileBitmap = profileBitmap,
                onNavigateToHome = { navigateToMainScreen(Screen.Dashboard) },
                onNavigateToAttendance = { navigateToMainScreen(Screen.Attendance) },
                onNavigateToNotes = { navigateToMainScreen(Screen.Notes) },
                onNavigateToNotices = { navigateToMainScreen(Screen.Notices) },
                onNavigateToAssignments = { navigateToMainScreen(Screen.Assignments) },
                onNavigateToCollegeHub = { navigateToMainScreen(Screen.CollegeHub) },
                onNavigateToCurriculum = { navigateToMainScreen(Screen.Curriculum) },
                onNavigateToProfile = { navigateToMainScreen(Screen.Profile) },
                onCloseDrawer = { coroutineScope.launch { drawerState.close() } }
            )
        }
    ) {
        AnimatedContent(
            targetState = currentScreen,
            label = "ScreenTransition",
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding(),
            transitionSpec = {
                fadeIn(animationSpec = tween(350)).togetherWith(fadeOut(animationSpec = tween(350)))
            }
        ) { screen ->
            when (screen) {
                is Screen.Login -> {
                    LoginScreen(
                        viewModel = loginViewModel,
                        onAuthenticated = { studentContext ->
                            studentContextCache.save(studentContext)
                            profileViewModel.updateFromContext(studentContext)
                            dashboardViewModel.loadDashboardData()
                            navigateTo(destinationAfterAuthenticatedLogin(), clearBackstack = true)
                        },
                        onProfileSetupRequired = { setup ->
                            pendingProfileSetup = setup
                            navigateTo(Screen.StudentDetails, clearBackstack = true)
                        }
                    )
                }
                is Screen.StudentDetails -> {
                    studentDetailsViewModel?.let { viewModel ->
                        StudentDetailsScreen(
                            viewModel = viewModel,
                            onProfileCompleted = { studentContext ->
                                studentContextCache.save(studentContext)
                                profileViewModel.updateFromContext(studentContext)
                                dashboardViewModel.loadDashboardData()
                            },
                            onNavigateToDashboard = {
                                navigateTo(Screen.Dashboard)
                            }
                        )
                    }
                }
is Screen.Dashboard -> {
                    DashboardScreen(
                        viewModel = dashboardViewModel,
                        onNavigateToAttendance = {
                            navigateToMainScreen(Screen.Attendance)
                        },
                        onNavigateToNotes = {
                            navigateToMainScreen(Screen.Notes)
                        },
                        onNavigateToNotices = {
                            navigateToMainScreen(Screen.Notices)
                        },
                        onNavigateToAssignments = {
                            navigateToMainScreen(Screen.Assignments)
                        },
                        onNavigateToCollegeHub = {
                            navigateToMainScreen(Screen.CollegeHub)
                        },
                        onNavigateToSchedule = {
                            collegeHubViewModel.showTimetable()
                            navigateToMainScreen(Screen.CollegeHub)
                        },
                        onNavigateToCurriculum = {
                            navigateToMainScreen(Screen.Curriculum)
                        },
                        onNavigateToProfile = {
                            navigateToMainScreen(Screen.Profile)
                        },
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
                is Screen.Attendance -> {
                    AttendanceScreen(
                        viewModel = attendanceViewModel,
                        onNavigateToHome = { navigateToMainScreen(Screen.Dashboard) },
                        onNavigateToNotes = { navigateToMainScreen(Screen.Notes) },
                        onNavigateToNotices = { navigateToMainScreen(Screen.Notices) },
                        onNavigateToAssignments = { navigateToMainScreen(Screen.Assignments) },
                        onNavigateToCollegeHub = { navigateToMainScreen(Screen.CollegeHub) },
                        onNavigateToCurriculum = { navigateToMainScreen(Screen.Curriculum) },
                        onNavigateToProfile = { navigateToMainScreen(Screen.Profile) },
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
                is Screen.Notes -> {
                    NotesScreen(
                        viewModel = notesViewModel,
                        departmentYear = if (profileUiState.department.isNotBlank()) "${profileUiState.department} • ${profileUiState.year}" else "Information Technology • 3rd Year",
                        onNavigateToHome = {
                            navigateToMainScreen(Screen.Dashboard)
                        },
                        onNavigateToAttendance = {
                            navigateToMainScreen(Screen.Attendance)
                        },
                        onNavigateToNotices = {
                            navigateToMainScreen(Screen.Notices)
                        },
                        onNavigateToAssignments = {
                            navigateToMainScreen(Screen.Assignments)
                        },
                        onNavigateToCollegeHub = {
                            navigateToMainScreen(Screen.CollegeHub)
                        },
                        onNavigateToCurriculum = {
                            navigateToMainScreen(Screen.Curriculum)
                        },
                        onNavigateToProfile = {
                            navigateToMainScreen(Screen.Profile)
                        },
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
                is Screen.Notices -> {
                    NoticesScreen(
                        viewModel = noticesViewModel,
                        onNavigateToHome = { navigateToMainScreen(Screen.Dashboard) },
                        onNavigateToAttendance = { navigateToMainScreen(Screen.Attendance) },
                        onNavigateToNotes = { navigateToMainScreen(Screen.Notes) },
                        onNavigateToNotices = { /* Already on Notices */ },
                        onNavigateToAssignments = { navigateToMainScreen(Screen.Assignments) },
                        onNavigateToCollegeHub = { navigateToMainScreen(Screen.CollegeHub) },
                        onNavigateToCurriculum = { navigateToMainScreen(Screen.Curriculum) },
                        onNavigateToProfile = { navigateToMainScreen(Screen.Profile) },
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
                is Screen.Assignments -> {
                    AssignmentsScreen(
                        viewModel = assignmentsViewModel,
                        onNavigateToHome = { navigateToMainScreen(Screen.Dashboard) },
                        onNavigateToAttendance = { navigateToMainScreen(Screen.Attendance) },
                        onNavigateToNotes = { navigateToMainScreen(Screen.Notes) },
                        onNavigateToNotices = { navigateToMainScreen(Screen.Notices) },
                        onNavigateToAssignments = { /* Already on Assignments */ },
                        onNavigateToCollegeHub = { navigateToMainScreen(Screen.CollegeHub) },
                        onNavigateToCurriculum = { navigateToMainScreen(Screen.Curriculum) },
                        onNavigateToProfile = { navigateToMainScreen(Screen.Profile) },
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
                is Screen.CollegeHub -> {
                    CollegeHubScreen(
                        viewModel = collegeHubViewModel,
                        onNavigateToHome = { navigateToMainScreen(Screen.Dashboard) },
                        onNavigateToAttendance = { navigateToMainScreen(Screen.Attendance) },
                        onNavigateToNotes = { navigateToMainScreen(Screen.Notes) },
                        onNavigateToNotices = { navigateToMainScreen(Screen.Notices) },
                        onNavigateToAssignments = { navigateToMainScreen(Screen.Assignments) },
                        onNavigateToCurriculum = { navigateToMainScreen(Screen.Curriculum) },
                        onNavigateToProfile = { navigateToMainScreen(Screen.Profile) },
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
                is Screen.Curriculum -> {
                    CurriculumScreen(
                        viewModel = curriculumViewModel,
                        onNavigateToHome = { navigateToMainScreen(Screen.Dashboard) },
                        onNavigateToAttendance = { navigateToMainScreen(Screen.Attendance) },
                        onNavigateToNotes = { navigateToMainScreen(Screen.Notes) },
                        onNavigateToNotices = { navigateToMainScreen(Screen.Notices) },
                        onNavigateToAssignments = { navigateToMainScreen(Screen.Assignments) },
                        onNavigateToCollegeHub = { navigateToMainScreen(Screen.CollegeHub) },
                        onNavigateToCurriculum = { /* Already on Curriculum */ },
                        onNavigateToProfile = { navigateToMainScreen(Screen.Profile) },
                        onNavigateToSemesterDetail = { semesterNumber ->
                            navigateTo(Screen.SemesterDetail(semesterNumber))
                        },
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
                is Screen.Profile -> {
                    ProfileScreen(
                        viewModel = profileViewModel,
                        onNavigateToHome = { navigateToMainScreen(Screen.Dashboard) },
                        onNavigateToAttendance = { navigateToMainScreen(Screen.Attendance) },
                        onNavigateToNotes = { navigateToMainScreen(Screen.Notes) },
                        onNavigateToNotices = { navigateToMainScreen(Screen.Notices) },
                        onNavigateToAssignments = { navigateToMainScreen(Screen.Assignments) },
                        onNavigateToCollegeHub = { navigateToMainScreen(Screen.CollegeHub) },
                        onNavigateToCurriculum = { navigateToMainScreen(Screen.Curriculum) },
                        onNavigateToProfile = { /* Already on Profile */ },
                        onNavigateToHelpSupport = { navigateTo(Screen.HelpSupport) },
                        onNavigateToAboutMyGpm = { navigateTo(Screen.AboutMyGpm) },
                        onLogout = {
                            navigateTo(Screen.Login, clearBackstack = true)
                        },
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
                is Screen.HelpSupport -> {
                    SimpleBlankScreen(
                        title = "Help & Support",
                        onBack = { popBack() }
                    )
                }
                is Screen.AboutMyGpm -> {
                    AboutMyGpmScreen(onBack = { popBack() })
                }
                is Screen.SemesterDetail -> {
                    PlaceholderDestinationScreen(
                        title = "Semester ${screen.semesterNumber} Details",
                        icon = "📚",
                        onBackToDashboard = { popBack() }
                    )
                }
            }
        }
    }
}

