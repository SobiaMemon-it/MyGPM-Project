package com.example.studentappgpm

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.studentapp2.data.repository.StudentRepositoryFactory
import io.github.jan.supabase.auth.handleDeeplinks
import com.example.studentappgpm.data.mock.MockAuthRepository
import com.example.studentappgpm.data.mock.MockStudentRepository
import com.example.studentappgpm.ui.navigation.AppNavigation
import com.example.studentappgpm.ui.screens.details.StudentDetailsScreen
import com.example.studentappgpm.ui.screens.details.StudentDetailsViewModel
import com.example.studentappgpm.ui.screens.login.LoginScreen
import com.example.studentappgpm.ui.screens.login.LoginViewModel
import com.example.studentappgpm.ui.theme.StudentAppGPMTheme
import com.example.studentappgpm.util.CrashReporter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Installed first so a crash during the rest of startup is still captured.
        CrashReporter.install(applicationContext)
        CrashReporter.flush(applicationContext, lifecycleScope)

        intent?.let(::handleAuthCallback)
        setContent {
            StudentAppGPMTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation()
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuthCallback(intent)
    }

    private fun handleAuthCallback(intent: Intent) {
        StudentRepositoryFactory.createClientOrNull()?.handleDeeplinks(intent)
    }
}

// ==========================================
// Compose Previews for Android Studio
// ==========================================

@Preview(name = "1. Student Login Screen", showBackground = true, showSystemUi = true)
@Composable
fun PreviewLoginScreen() {
    StudentAppGPMTheme {
        val viewModel = LoginViewModel(StudentRepositoryFactory.create())
        LoginScreen(
            viewModel = viewModel,
            onAuthenticated = {},
            onProfileSetupRequired = {}
        )
    }
}

@Preview(name = "5. Home / Dashboard Screen", showBackground = true, showSystemUi = true)
@Composable
fun PreviewDashboardScreen() {
    StudentAppGPMTheme {
        val mockRepo = com.example.studentappgpm.data.mock.MockDashboardRepository()
        val viewModel = com.example.studentappgpm.ui.screens.dashboard.DashboardViewModel(mockRepo)
        com.example.studentappgpm.ui.screens.dashboard.DashboardScreen(viewModel = viewModel)
    }
}

@Preview(name = "7. College Hub Screen", showBackground = true, showSystemUi = true)
@Composable
fun PreviewCollegeHubScreen() {
    StudentAppGPMTheme {
        val mockCollegeHubRepo = com.example.studentappgpm.data.mock.MockCollegeHubRepository()
        val mockDashboardRepo = com.example.studentappgpm.data.mock.MockDashboardRepository()
        val viewModel = com.example.studentappgpm.ui.screens.collegehub.CollegeHubViewModel(
            mockCollegeHubRepo, mockDashboardRepo
        )
        com.example.studentappgpm.ui.screens.collegehub.CollegeHubScreen(viewModel = viewModel)
    }
}

@Preview(name = "8. Attendance Screen", showBackground = true, showSystemUi = true)
@Composable
fun PreviewAttendanceScreen() {
    StudentAppGPMTheme {
        val mockRepo = com.example.studentappgpm.data.mock.MockAttendanceRepository()
        val viewModel = com.example.studentappgpm.ui.screens.attendance.AttendanceViewModel(mockRepo)
        com.example.studentappgpm.ui.screens.attendance.AttendanceScreen(viewModel = viewModel)
    }
}

@Preview(name = "9. Profile Screen", showBackground = true, showSystemUi = true)
@Composable
fun PreviewProfileScreen() {
    StudentAppGPMTheme {
        val viewModel = com.example.studentappgpm.ui.screens.profile.ProfileViewModel(
            com.example.studentapp2.data.cache.StudentContextCache(androidx.compose.ui.platform.LocalContext.current),
            StudentRepositoryFactory.create()
        )
        com.example.studentappgpm.ui.screens.profile.ProfileScreen(
            viewModel = viewModel,
            onNavigateToHome = {},
            onNavigateToAttendance = {},
            onNavigateToNotes = {},
            onNavigateToNotices = {},
            onNavigateToAssignments = {},
            onNavigateToCollegeHub = {},
            onNavigateToCurriculum = {},
            onNavigateToProfile = {},
            onNavigateToHelpSupport = {},
            onNavigateToAboutMyGpm = {},
            onLogout = {}
        )
    }
}

