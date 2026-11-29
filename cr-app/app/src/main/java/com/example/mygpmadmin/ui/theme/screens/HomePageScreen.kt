package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.mygpmadmin.data.model.ScheduleDayFilter
import com.example.mygpmadmin.data.model.StaffScheduleEntry
import com.example.mygpmadmin.data.cache.StaffScheduleCache
import com.example.mygpmadmin.data.repository.StaffScheduleRepositoryFactory
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold

private val Purple = Color(0xFF6C4CE8)
private val Blue = Color(0xFF1976D2)
private val Mint = Color(0xFF27B98A)
private val Navy = Color(0xFF0D2345)

@Composable
fun HomePageScreen(
    navController: NavController,
    fullName: String,
    onLogout: (() -> Unit)? = null,
    /** Supplied by the caller, which owns the application context. */
    scheduleCache: StaffScheduleCache? = null,
    viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
        factory = remember(scheduleCache) {
            HomeViewModelFactory(StaffScheduleRepositoryFactory.create(scheduleCache))
        }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Reloaded on entry so the timetable is not left stale from a previous visit, and so
    // a load that ran before sign-in is retried once a session exists.
    LaunchedEffect(Unit) { viewModel.onScreenEntered() }

    GpmAdminScaffold(navController, "staff", fullName, "Home", "home", onLogout) {
    val name = fullName.ifBlank { "Staff" }

    // The salutation and the name used to be two fixed lines, so the small-hours case
    // rendered "Hey," followed by "Hey, AGRAWAL AMAN RAJESH". When there is no real
    // salutation to lead with, the greeting folds into the name line instead.
    if (state.greeting != NEUTRAL_GREETING) {
        Text(
            "${state.greeting},",
            color = Navy.copy(alpha = .60f),
            style = MaterialTheme.typography.bodyLarge
        )
    }
    Text(
        if (state.greeting == NEUTRAL_GREETING) "$NEUTRAL_GREETING, $name" else name,
        color = Navy,
        style = MaterialTheme.typography.headlineLarge
    )
    Text("Your assigned workspace for today.", color = Navy.copy(alpha = .60f))

        ScheduleCard(state, viewModel)

        Text("Quick access", color = Navy, style = MaterialTheme.typography.titleLarge)
        Quick("Start Attendance", "Create a 30-second session", Icons.Default.EventAvailable, Mint) { navController.navigate("attendance") }
        Quick("Curriculum", "Manage your assigned subjects", Icons.Default.School, Purple) { navController.navigate("curriculum") }
        Quick("Upload Material", "Notes, assignments and curriculum", Icons.Default.UploadFile, Blue) { navController.navigate("notes") }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ScheduleCard(state: HomeUiState, viewModel: HomeViewModel) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Purple)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Schedule", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = state.selectedDay.label,
                        color = Color.White.copy(alpha = .78f)
                    )
                }
                if (state.isLoadingSchedule) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                }
            }

            DayChips(state.selectedDay, viewModel::onDaySelected)

            when {
                state.scheduleError != null -> ScheduleMessage(
                    "Could not load your schedule.",
                    state.scheduleError,
                    onRetry = viewModel::retry
                )
                state.isLoadingSchedule && state.entries.isEmpty() -> ScheduleMessage("Loading your lectures…")
                state.entries.isEmpty() -> ScheduleMessage(
                    "Nothing scheduled",
                    "You have no lectures on ${state.selectedDay.longLabel}."
                )
                else -> state.entries.forEach { ScheduleRow(it) }
            }
        }
    }
}

@Composable
private fun DayChips(selected: ScheduleDayFilter, onSelect: (ScheduleDayFilter) -> Unit) {
    // Eight chips at the old 9dp padding and labelMedium overflowed the card, which
    // silently clipped "Sat" and "Sun" with nothing to indicate they were still there.
    // Tightened to fit a 360dp screen, and made horizontally scrollable so an unusually
    // narrow screen or a longer translation stays reachable instead of being cut off.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ScheduleDayFilter.entries.forEach { filter ->
            val isSelected = filter == selected
            Text(
                text = filter.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) Purple else Color.White.copy(alpha = .85f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) Color.White else Color.White.copy(alpha = .18f))
                    .clickable { onSelect(filter) }
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun ScheduleMessage(title: String, detail: String? = null, onRetry: (() -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(Color.White.copy(alpha = .16f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
        if (detail != null) {
            Text(detail, color = Color.White.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
        }
        if (onRetry != null) {
            TextButton(
                onClick = onRetry,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("Try again", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ScheduleRow(entry: StaffScheduleEntry) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(Color.White.copy(alpha = .16f))
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            // Wide enough for "12:30 PM" now that the times are 12-hour, which is
            // wider than the "09:30" this column was originally sized around.
            modifier = Modifier.width(70.dp)
        ) {
            Text(
                entry.startTime,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false
            )
            Text(
                entry.endTime,
                color = Color.White.copy(alpha = .68f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.subjectName, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            // Only shown when the repository actually knows the class, so no placeholder
            // text appears for a staff member the query returned no scope name for.
            val subtitle = listOfNotNull(
                entry.room.takeIf { it.isNotBlank() },
                entry.className.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (entry.isPractical) {
            Text(
                "Lab",
                color = Color.White.copy(alpha = .9f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = .2f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun Quick(title: String, desc: String, icon: ImageVector, accent: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(15.dp)
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = .13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accent)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Navy, style = MaterialTheme.typography.titleMedium)
            Text(desc, color = Color(0xFF7A8494), style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF7A8494))
    }
}
