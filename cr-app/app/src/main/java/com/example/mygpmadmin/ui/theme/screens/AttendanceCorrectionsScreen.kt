package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.data.model.RosterStudent
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold
import com.example.mygpmadmin.ui.theme.screens.attendance.AttendanceViewModel
import com.example.mygpmadmin.ui.theme.screens.attendance.mergeRosterWithLive

private val Navy = Color(0xFF0D2345)
private val Purple = Color(0xFF6C4CE8)
private val Mint = Color(0xFF27B98A)
private val Coral = Color(0xFFF05B68)

/**
 * Phase 3: the 10-minute manual correction window.
 *
 * The window opens when the join timer starts (server sets `override_deadline`
 * to timer_start + 10 min) and the session stays `active` for that entire span,
 * so corrections run alongside the live session rather than after it.
 *
 * Every student is fetched once through `get_session_student_roster`, which is
 * the only call that reports the whole class; the 2-second poll supplies the
 * countdown and the freshest per-student status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceCorrectionsScreen(
    navController: NavController,
    role: String,
    fullName: String,
    viewModel: AttendanceViewModel
) {
    val state by viewModel.uiState.collectAsState()
    var pickerOpen by remember { mutableStateOf(false) }

    val session = state.startedSession ?: state.createdSession
    val live = state.live
    val merged = mergeRosterWithLive(state.roster, live?.attendees.orEmpty())
    val present = merged.filter { it.isPresent }
    val available = merged.filter { !it.isPresent }
    val windowOpen = live?.overrideWindowOpen ?: true

    // Closes the sheet once a correction pass has marked everyone it could, so the user
    // is not left staring at an empty list. Tracked through `hadStudents` so opening the
    // sheet when nobody is left to add still shows the "already marked" message instead
    // of snapping shut immediately.
    var passHadStudents by remember { mutableStateOf(false) }
    LaunchedEffect(pickerOpen, available.size) {
        if (pickerOpen && available.isNotEmpty()) {
            passHadStudents = true
        } else if (pickerOpen && passHadStudents && available.isEmpty()) {
            pickerOpen = false
            passHadStudents = false
        }
    }

    GpmAdminScaffold(navController, role, fullName, "Attendance Corrections", "attendance") {

        if (session == null) {
            EmptyCorrectionsContent()
            return@GpmAdminScaffold
        }

        state.notice?.let { notice ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFDDF7EF))
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = Mint, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(notice, Modifier.weight(1f), color = Navy, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { viewModel.clearNotice() }) { Text("Dismiss") }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        state.error?.let { message ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE9EB))
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ErrorOutline, null, tint = Coral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(message, Modifier.weight(1f), color = Navy, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { viewModel.clearError() }) { Text("Dismiss") }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (merged.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Purple, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Loading class roster...", color = Navy.copy(alpha = 0.6f))
            }
            return@GpmAdminScaffold
        }

        // --- window countdown ---------------------------------------------
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (windowOpen) Color(0xFFEDE8FF) else Color(0xFFF0F1F5)
            )
        ) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (windowOpen) "CORRECTION WINDOW OPEN" else "CORRECTION WINDOW CLOSED",
                    color = if (windowOpen) Purple else Navy.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (windowOpen) formatSeconds(live?.overrideSecondsLeft ?: 0) else "0s",
                    color = Navy,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (windowOpen) "remaining to add or fix students" else "the window has closed",
                    color = Navy.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "${present.size} present  \u00B7  ${available.size} not marked  \u00B7  " +
                        "${merged.size} total",
                    color = Navy,
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- add student ---------------------------------------------------
        Button(
            onClick = { pickerOpen = true },
            enabled = windowOpen && available.isNotEmpty() && !state.isBusy,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple)
        ) {
            if (state.isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        !windowOpen -> "Window closed"
                        available.isEmpty() -> "Everyone is marked"
                        else -> "Add student"
                    }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- present list --------------------------------------------------
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, null, tint = Mint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "Marked present (${present.size})",
                color = Navy,
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(Modifier.height(8.dp))

        if (present.isEmpty()) {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "Nobody is marked present yet.",
                        color = Navy.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(8.dp)) {
                    present.forEach { student -> PresentRow(student) }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.ArrowBack, null)
            Spacer(Modifier.width(8.dp))
            Text("Back to session")
        }
    }

    if (pickerOpen) {
        AddStudentSheet(
            students = available,
            busy = state.isBusy,
            onDismiss = { pickerOpen = false },
            onPick = { student ->
                // The sheet deliberately stays open. It used to close on the first pick,
                // so correcting three students meant reopening the list three times. The
                // marked student leaves `available` as soon as the next poll lands, so the
                // list shrinks on its own and closing is left to the user's swipe.
                viewModel.overrideStudent(student.studentId, isPresent = true)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddStudentSheet(
    students: List<RosterStudent>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPick: (RosterStudent) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = sheetState,
        containerColor = Color.White,
        // Makes the swipe-down gesture discoverable. Swiping the sheet down already
        // dismissed it, but nothing on screen said so.
        dragHandle = { BottomSheetDefaults.DragHandle(color = Navy.copy(alpha = 0.3f)) }
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(
                "Add a student",
                color = Navy,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                if (students.isEmpty()) {
                    "Everyone in this class is already marked."
                } else {
                    "Tap to mark present. The list stays open so you can add several, " +
                        "and you can swipe down or tap Done when you are finished."
                },
                color = Navy.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
        }

        if (students.isEmpty()) {
            Text(
                "Every student in this class is already marked.",
                Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                color = Navy.copy(alpha = 0.6f)
            )
        } else {
            // Scrollable, and bounded, so a class larger than the sheet still scrolls
            // instead of having its lower rows clipped out of reach. Safe to nest here
            // because a ModalBottomSheet hosts its content in its own window, separate
            // from the scaffold's vertical scroll behind it.
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(students, key = { it.studentId }) { student ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF7F8FC))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Person, null, tint = Navy.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                student.rollNumber?.let { "$it. ${student.fullName ?: ""}" }
                                    ?: (student.fullName ?: student.studentId),
                                color = Navy,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            student.enrollmentNumber?.let {
                                Text(
                                    it,
                                    color = Navy.copy(alpha = 0.5f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        TextButton(onClick = { onPick(student) }, enabled = !busy) {
                            Text("Mark present", color = Purple)
                        }
                    }
                }
            }
        }

        // Explicit close alongside the swipe, so the gesture is not the only way out.
        Button(
            onClick = onDismiss,
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple)
        ) {
            Text(if (students.isEmpty()) "Close" else "Done")
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun PresentRow(student: RosterStudent) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.CheckCircle, null, tint = Mint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                student.rollNumber?.let { "$it. ${student.fullName ?: ""}" }
                    ?: (student.fullName ?: student.studentId),
                color = Navy,
                style = MaterialTheme.typography.bodyMedium
            )
            student.overrideReason?.let {
                Text(
                    "Added by CR \u00B7 $it",
                    color = Purple,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        Text(
            "PRESENT",
            color = Mint,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyCorrectionsContent() {
    Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Person, null, tint = Navy.copy(alpha = 0.3f), modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(12.dp))
        Text("No session to correct", color = Navy, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Start an attendance session first. Corrections stay open for 10 minutes.",
            color = Navy.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 40.dp)
        )
    }
}

internal fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return if (minutes > 0) "${minutes}m ${seconds.toString().padStart(2, '0')}s" else "${seconds}s"
}
