package com.example.mygpmadmin.ui.theme.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.mygpmadmin.data.model.Note
import com.example.mygpmadmin.data.model.NoteTarget
import com.example.mygpmadmin.data.model.NoteYearOption
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffoldLazy
import com.example.mygpmadmin.ui.theme.screens.notes.NotesUiState
import com.example.mygpmadmin.ui.theme.screens.notes.NotesViewModel

private val Navy = Color(0xFF0D2345)
private val Blue = Color(0xFF1976D2)
private val Purple = Color(0xFF6C4CE8)
private val Mint = Color(0xFF27B98A)
private val Muted = Color(0xFF7A8494)
private val Coral = Color(0xFFF05B68)

/**
 * Notes are Drive links, never uploads. The database stores only the heading, the
 * target scope and the URL, so document bytes never touch the project.
 */
@Composable
fun ResourceNotesScreen(
    navController: NavController,
    role: String,
    notesViewModel: NotesViewModel
) {
    val state by notesViewModel.uiState.collectAsState()

    GpmAdminScaffoldLazy(
        navController = navController,
        role = role,
        "Staff",
        "Notes",
        "notes"
    ) {
        // Lazy rather than a forEach, so only the notes near the viewport are composed
        // and adding one does not rebuild every card above it.
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 10.dp)
        ) {
            item(key = "header", contentType = "header") { NotesHeader(state) }

            state.error?.let { error ->
                item(key = "error", contentType = "error") {
                    ErrorCard(error) { notesViewModel.refresh() }
                }
            }

            when {
                state.isLoading -> item(key = "loading", contentType = "status") { LoadingCard() }
                state.notes.isEmpty() -> item(key = "empty", contentType = "status") { EmptyNotesCard() }
                else -> items(
                    items = state.notes,
                    key = { it.id },
                    contentType = { "note" }
                ) { note -> NoteCard(note) }
            }

            item(key = "add", contentType = "action") {
                Button(
                    onClick = notesViewModel::openForm,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Note")
                }
            }
        }
    }

    if (state.isFormOpen) {
        AddNoteSheet(state = state, viewModel = notesViewModel)
    }

    state.notice?.let { message ->
        LaunchedEffect(message) {
            kotlinx.coroutines.delay(2200)
            notesViewModel.consumeNotice()
        }
    }
}

@Composable
private fun NotesHeader(state: NotesUiState) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text("Shared notes", color = Navy, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text(
            text = when {
                state.isLoading -> "Loading your notes…"
                state.notes.isEmpty() -> "Post a heading and a Drive link to share a document."
                state.notes.size == 1 -> "1 note shared with your students"
                else -> "${state.notes.size} notes shared with your students"
            },
            color = Muted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun LoadingCard() {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Text(
            "Loading notes…",
            Modifier.padding(20.dp),
            color = Muted,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun EmptyNotesCard() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.MenuBook, null, tint = Purple.copy(alpha = .55f), modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(10.dp))
        Text("No notes yet", color = Navy, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "Use Add Note to share a Google Drive document with a year, shift and subject.",
            color = Muted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Coral.copy(alpha = .10f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(message, color = Coral, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRetry) { Text("Try again", color = Coral) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteCard(note: Note) {
    val context = LocalContext.current

    fun openDrive() {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(note.driveUrl)))
        }
    }

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Blue.copy(alpha = .13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MenuBook, null, tint = Blue, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(note.title, color = Navy, style = MaterialTheme.typography.titleSmall)
                    if (!note.createdAt.isBlank()) {
                        Text(
                            note.createdAt.take(10),
                            color = Muted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (note.isPinned) {
                    Icon(Icons.Default.Star, "Pinned", tint = Mint, modifier = Modifier.size(17.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            // FlowRow so chips wrap onto the next line instead of squeezing
            // a long label (e.g. subject) into a narrow vertical strip.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (note.yearLabel.isNotBlank()) ScopeChip(note.yearLabel, Purple)
                if (note.shiftLabel.isNotBlank()) ScopeChip(note.shiftLabel, Mint)
                if (note.subjectLabel.isNotBlank()) ScopeChip(note.subjectLabel, Blue)
            }

            if (!note.description.isNullOrBlank()) {
                Spacer(Modifier.height(9.dp))
                Text(note.description, color = Muted, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { openDrive() },
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text("Open in Google Drive")
            }
        }
    }
}

@Composable
private fun ScopeChip(label: String, accent: Color) {
    Text(
        label,
        color = accent,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .widthIn(max = 240.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = .11f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddNoteSheet(
    state: NotesUiState,
    viewModel: NotesViewModel
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = viewModel::dismissForm,
        sheetState = sheetState,
        containerColor = Color(0xFFF7F8FC)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Text("Post a note", color = Navy, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Share a document that already lives on Google Drive.",
                color = Muted,
                style = MaterialTheme.typography.bodySmall
            )

            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Heading") },
                placeholder = { Text("e.g. Unit 3 – Normalisation") },
                singleLine = true,
                isError = state.titleError != null,
                supportingText = state.titleError?.let { { Text(it) } },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text("Note for students (optional)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.driveUrl,
                onValueChange = viewModel::onDriveUrlChange,
                label = { Text("Google Drive link") },
                placeholder = { Text("https://drive.google.com/…") },
                singleLine = true,
                isError = state.linkError != null,
                supportingText = {
                    Text(state.linkError ?: "Set the file to 'Anyone with the link can view'.")
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            YearDropdown(state.years, state.selectedYearId, viewModel::onYearSelected)
            ShiftDropdown(state, viewModel::onShiftSelected)
            SubjectDropdown(state.subjects, state.selectedOfferingId, viewModel::onSubjectSelected)

            state.scopeError?.let {
                Text(it, color = Coral, style = MaterialTheme.typography.bodySmall)
            }

            state.error?.let {
                Text(it, color = Coral, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = viewModel::postNote,
                enabled = state.canPost,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Navy,
                    disabledContainerColor = Navy.copy(alpha = .35f)
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                if (state.isPosting) {
                    CircularProgressIndicator(
                        Modifier.size(17.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Post note")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YearDropdown(
    years: List<NoteYearOption>,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = years.firstOrNull { it.classId == selectedId }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected?.label.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Year") },
            placeholder = { Text("Select year") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            years.forEach { year ->
                DropdownMenuItem(
                    text = { Text(year.label) },
                    onClick = {
                        onSelect(year.classId)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShiftDropdown(
    state: NotesUiState,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = state.shifts.firstOrNull { it.shiftId == state.selectedShiftId }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected?.label.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Shift") },
            placeholder = { Text("Select shift") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            enabled = state.shifts.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.shifts.forEach { shift ->
                DropdownMenuItem(
                    text = { Text(shift.label) },
                    onClick = {
                        onSelect(shift.shiftId)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectDropdown(
    subjects: List<NoteTarget>,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = subjects.firstOrNull { it.offeringId == selectedId }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected?.subjectLabel.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Subject") },
            placeholder = { Text("Select subject") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            enabled = subjects.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            subjects.forEach { target ->
                DropdownMenuItem(
                    text = { Text(target.subjectLabel) },
                    onClick = {
                        onSelect(target.offeringId)
                        expanded = false
                    }
                )
            }
        }
    }
}