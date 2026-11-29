package com.example.mygpmadmin.ui.theme.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.mygpmadmin.data.model.AttendanceMarkStatus
import com.example.mygpmadmin.data.model.AttendanceScope
import com.example.mygpmadmin.data.model.RosterStudent
import com.example.mygpmadmin.data.model.ScopeGroup
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold
import com.example.mygpmadmin.ui.theme.navigation.AdminRoutes
import com.example.mygpmadmin.ui.theme.screens.attendance.AttendanceStep
import com.example.mygpmadmin.ui.theme.screens.attendance.AttendanceViewModel
import com.example.mygpmadmin.ui.theme.screens.attendance.MAX_ACCURACY_METERS
import com.example.mygpmadmin.ui.theme.screens.attendance.mergeRosterWithLive
import com.example.mygpmadmin.util.LocationHelper

private val Navy = Color(0xFF0D2345)
private val Purple = Color(0xFF6C4CE8)
private val Mint = Color(0xFF27B98A)
private val Coral = Color(0xFFF05B68)
private val CardWhite = Color.White

@Composable
fun AttendanceScreen(
    navController: NavController,
    role: String,
    fullName: String,
    viewModel: AttendanceViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // Run through the ViewModel either way: it reports a friendly message
        // when permission was refused instead of failing silently.
        viewModel.createSession()
    }

    fun requestCreate() {
        val granted = LocationHelper.hasLocationPermission(context)
        if (granted) {
            viewModel.createSession()
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadScopes()
    }

    GpmAdminScaffold(
        navController,
        role,
        fullName,
        "Attendance",
        "attendance"
    ) {
        when (state.step) {
            AttendanceStep.LOADING -> LoadingContent(state.error, viewModel)
            AttendanceStep.PICKER -> PickerContent(state, viewModel, ::requestCreate)
            AttendanceStep.CODE -> CodeContent(state, viewModel)
            AttendanceStep.LIVE -> LiveContent(state, viewModel, navController)
        }
    }
}

// ---------------------------------------------------------------------------
// Loading / error
// ---------------------------------------------------------------------------

@Composable
private fun LoadingContent(error: String?, viewModel: AttendanceViewModel) {
    if (error != null) {
        ErrorCard(message = error, onRetry = { viewModel.retryLoadScopes() })
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = Purple)
        Spacer(Modifier.height(16.dp))
        Text("Loading your attendance scopes...", color = Navy.copy(alpha = 0.6f))
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: (() -> Unit)? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE9EB))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ErrorOutline, null, tint = Coral)
                Spacer(Modifier.width(8.dp))
                Text("Something went wrong", color = Coral, style = MaterialTheme.typography.titleMedium)
            }
            Text(message, color = Navy, style = MaterialTheme.typography.bodyMedium)
            if (onRetry != null) {
                OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(14.dp)) {
                    Text("Try again")
                }
            }
        }
    }
}

@Composable
private fun InfoCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE8FF))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null, tint = Purple)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Session still open",
                    color = Purple,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(message, color = Navy, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ---------------------------------------------------------------------------
// Step 1 - scope picker
// ---------------------------------------------------------------------------

@Composable
private fun PickerContent(
    state: com.example.mygpmadmin.ui.theme.screens.attendance.AttendanceUiState,
    viewModel: AttendanceViewModel,
    onRequestCreate: () -> Unit
) {
    Text("Attendance", color = Navy, style = MaterialTheme.typography.headlineSmall)
    Text(
        "Pick a subject you are authorized to run attendance for.",
        color = Navy.copy(alpha = 0.6f)
    )

    if (state.isShiftScoped) {
        Spacer(Modifier.height(6.dp))
        Text(
            "Your CR access covers every subject in your shift.",
            color = Purple,
            style = MaterialTheme.typography.bodySmall
        )
    }

    state.error?.let {
        Spacer(Modifier.height(12.dp))
        ErrorCard(message = it, onRetry = null)
    }

    Spacer(Modifier.height(14.dp))

    if (state.groups.isEmpty() && !state.isLoading) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("No subjects available", color = Navy, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Your profile has no attendance scope for this year and shift. Contact the administrator.",
                    color = Navy.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        return
    }

    state.groups.forEach { group ->
        ScopeGroupCard(
            group = group,
            selected = state.selectedScope,
            onSelect = { viewModel.selectScope(it) }
        )
        Spacer(Modifier.height(12.dp))
    }

    val scope = state.selectedScope
    Button(
        onClick = onRequestCreate,
        enabled = scope != null && state.canStartAttendance && !state.isBusy,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Coral)
    ) {
        if (state.isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Icon(Icons.Default.LocationOn, null)
            Spacer(Modifier.width(8.dp))
            Text(if (scope == null) "Select a subject" else "Create session")
        }
    }

    // Spelled out rather than left as a bare spinner, because getting a fix precise
    // enough can take the best part of thirty seconds and the member needs to know the
    // app is working rather than stuck.
    state.gpsWait?.let { wait ->
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4E0))
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Coral,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Getting a precise GPS fix…",
                        color = Navy,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Spacer(Modifier.height(6.dp))
                val current = wait.accuracyMeters
                Text(
                    if (current != null) {
                        "Best so far ${"%.0f".format(current)}m — we need " +
                            "${MAX_ACCURACY_METERS.toInt()}m or better."
                    } else {
                        "Searching for satellites. We need ${MAX_ACCURACY_METERS.toInt()}m or better."
                    },
                    color = Navy.copy(alpha = .70f),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Attempt ${wait.attempt} · up to ${wait.secondsRemaining}s of trying left",
                    color = Navy.copy(alpha = .55f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (!state.canStartAttendance) {
        Spacer(Modifier.height(6.dp))
        Text(
            "Starting attendance requires an assigned class and subject.",
            color = Coral,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ScopeGroupCard(
    group: ScopeGroup,
    selected: AttendanceScope?,
    onSelect: (AttendanceScope) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "${group.className}  \u00B7  ${group.shiftName}",
                color = Navy,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))

            group.scopes.forEach { scope ->
                val isSelected = selected?.subjectId == scope.subjectId &&
                    selected.classId == scope.classId &&
                    selected.shiftId == scope.shiftId

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) Color(0xFFEDE8FF) else Color(0xFFF7F8FC))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isSelected) Icons.Default.CheckCircle else Icons.Default.Groups,
                        null,
                        tint = if (isSelected) Purple else Navy.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            scope.displayLabel,
                            color = Navy,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (scope.isPractical) {
                            Text(
                                "Practical",
                                color = Mint,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onSelect(scope) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isSelected) "Selected" else "Select")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Step 2 - session code, timer not running yet
// ---------------------------------------------------------------------------

@Composable
private fun CodeContent(
    state: com.example.mygpmadmin.ui.theme.screens.attendance.AttendanceUiState,
    viewModel: AttendanceViewModel
) {
    val session = state.createdSession ?: return
    val scope = state.selectedScope

    Text("Session ready", color = Navy, style = MaterialTheme.typography.headlineSmall)
    Text(
        "Share this code with your students.",
        color = Navy.copy(alpha = 0.6f)
    )

    Spacer(Modifier.height(16.dp))

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE8FF))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("JOIN CODE", color = Purple, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                session.sessionCode,
                color = Navy,
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 8.sp
            )
            if (scope != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    scope.displayLabel,
                    color = Navy.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Students have not joined yet. The 30 second window opens when you start the timer.",
                color = Navy.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
    }

    state.error?.let {
        Spacer(Modifier.height(12.dp))
        ErrorCard(message = it)
    }

    Spacer(Modifier.height(18.dp))

    Button(
        onClick = { viewModel.startTimer() },
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Mint)
    ) {
        if (state.isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Icon(Icons.Default.PlayArrow, null)
            Spacer(Modifier.width(8.dp))
            Text("START TIMER")
        }
    }

    Spacer(Modifier.height(10.dp))

    OutlinedButton(
        onClick = { viewModel.discardCreatedSession() },
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(Icons.Default.ArrowBack, null)
        Spacer(Modifier.width(8.dp))
        Text("Back to subjects")
    }
}

// ---------------------------------------------------------------------------
// Step 3 - live session, polled every 2s
// ---------------------------------------------------------------------------

@Composable
private fun LiveContent(
    state: com.example.mygpmadmin.ui.theme.screens.attendance.AttendanceUiState,
    viewModel: AttendanceViewModel,
    navController: NavController
) {
    val live = state.live
    val rows = mergeRosterWithLive(state.roster, live?.attendees.orEmpty())

    Text("Session live", color = Navy, style = MaterialTheme.typography.headlineSmall)

    Spacer(Modifier.height(12.dp))

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFDDF7EF))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                (live?.status?.name ?: state.startedSession?.status?.name ?: "ACTIVE")
                    .uppercase(),
                color = Navy,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "${live?.timerSecondsLeft ?: state.startedSession?.durationSeconds ?: 0}s",
                color = Navy,
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold
            )
            Text("remaining for students to join", color = Navy.copy(alpha = 0.6f))
            if (live != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "${live.presentCount} present  \u00B7  " +
                        "${(live.totalStudents - live.presentCount).coerceAtLeast(0)} not marked" +
                        "  \u00B7  ${live.totalStudents} total",
                    color = Navy,
                    style = MaterialTheme.typography.titleSmall
                )
                if (live.overrideWindowOpen) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Corrections open for ${live.overrideSecondsLeft}s",
                        color = Purple,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    state.info?.let {
        Spacer(Modifier.height(12.dp))
        InfoCard(message = it)
    }

    state.error?.let {
        Spacer(Modifier.height(12.dp))
        ErrorCard(message = it)
    }

    Spacer(Modifier.height(16.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Groups, null, tint = Purple, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Class roster", color = Navy, style = MaterialTheme.typography.titleMedium)
    }
    Spacer(Modifier.height(8.dp))

    if (rows.isEmpty()) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("Waiting for the roster...", color = Navy.copy(alpha = 0.6f))
            }
        }
    } else {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite)
        ) {
            Column(Modifier.padding(8.dp)) {
                rows.forEach { student ->
                    RosterRow(student)
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    OutlinedButton(
        onClick = { navController.navigate(AdminRoutes.CORRECTIONS) },
        enabled = !state.isBusy && (live?.overrideWindowOpen ?: true),
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(Icons.Default.Edit, null, tint = Purple)
        Spacer(Modifier.width(8.dp))
        Text(
            if (live?.overrideWindowOpen == false) "Corrections closed" else "Corrections",
            color = Purple
        )
    }

    Spacer(Modifier.height(10.dp))

    OutlinedButton(
        onClick = { viewModel.endSession() },
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(Icons.Default.Stop, null, tint = Coral)
        Spacer(Modifier.width(8.dp))
        Text("End session", color = Coral)
    }
}

@Composable
private fun RosterRow(student: RosterStudent) {
    val marked = student.isPresent
    val pending = !marked && student.markedAt == null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Groups,
            null,
            tint = if (marked) Mint else Navy.copy(alpha = 0.3f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                student.rollNumber?.let { "$it. ${student.fullName ?: ""}" }
                    ?: (student.fullName ?: student.studentId),
                color = Navy,
                style = MaterialTheme.typography.bodyMedium
            )
            student.enrollmentNumber?.let {
                Text(it, color = Navy.copy(alpha = 0.5f), style = MaterialTheme.typography.labelSmall)
            }
        }
        Text(
            when {
                marked -> "PRESENT"
                !pending -> "ABSENT"
                else -> "PENDING"
            },
            color = when {
                marked -> Mint
                !pending -> Coral
                else -> Purple
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
