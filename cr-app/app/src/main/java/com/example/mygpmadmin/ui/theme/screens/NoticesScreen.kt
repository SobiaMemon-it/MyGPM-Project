package com.example.mygpmadmin.ui.theme.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.OpenInNew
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
import com.example.mygpmadmin.data.model.NoticeCategoryOption
import com.example.mygpmadmin.data.model.NoticePriority
import com.example.mygpmadmin.data.model.PostedNotice
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffoldLazy
import com.example.mygpmadmin.ui.theme.screens.notices.NoticesUiState
import com.example.mygpmadmin.ui.theme.screens.notices.NoticesViewModel

private val Navy = Color(0xFF0D2345)
private val Blue = Color(0xFF1976D2)
private val Purple = Color(0xFF6C4CE8)
private val Mint = Color(0xFF27B98A)
private val Muted = Color(0xFF7A8494)
private val Coral = Color(0xFFF05B68)

/**
 * Notices are addressed to a year and a shift, with optional text and an optional Google
 * Drive link. The database never stores a document.
 */
@Composable
fun NoticesScreen(
    navController: NavController,
    role: String,
    noticesViewModel: NoticesViewModel
) {
    val state by noticesViewModel.uiState.collectAsState()

    // The ViewModel is created with the nav graph, so its first load can run before the
    // staff member has signed in. Retrying on entry clears that failure, and is a no-op
    // once a load has succeeded.
    LaunchedEffect(Unit) {
        noticesViewModel.retryIfFailed()
    }

    GpmAdminScaffoldLazy(
        navController = navController,
        role = role,
        "Staff",
        "Notices",
        "notices"
    ) {
        // Lazy rather than a forEach: the notice list is unbounded, and building every
        // card up front made this screen recompose the whole list on each frame.
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 10.dp)
        ) {
            item(key = "header", contentType = "header") { NoticesHeader(state) }

            state.error?.let { error ->
                item(key = "error", contentType = "error") {
                    ErrorCard(error) { noticesViewModel.refresh() }
                }
            }

            when {
                state.isLoading -> item(key = "loading", contentType = "status") { LoadingCard() }
                state.hasNoScopes -> item(key = "noscopes", contentType = "status") { NoScopesCard() }
                state.notices.isEmpty() -> item(key = "empty", contentType = "status") { EmptyNoticesCard() }
                else -> itemsIndexed(
                    items = state.notices,
                    // Stable keys let Compose reuse rows across refreshes instead of
                    // rebuilding the list when a notice is published or removed.
                    // A freshly posted notice has no id yet, so it falls back to its
                    // position, which is unique within the list.
                    key = { index, notice -> notice.id ?: "pending-$index" },
                    contentType = { _, _ -> "notice" }
                ) { _, notice -> NoticeCard(notice) }
            }

            item(key = "post", contentType = "action") {
                Button(
                    onClick = noticesViewModel::openForm,
                    enabled = !state.hasNoScopes,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Navy,
                        disabledContainerColor = Navy.copy(alpha = .3f)
                    )
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Post Notice")
                }
            }
        }
    }

    if (state.isFormOpen) {
        PostNoticeSheet(state = state, viewModel = noticesViewModel)
    }

    state.notice?.let { message ->
        LaunchedEffect(message) {
            kotlinx.coroutines.delay(2200)
            noticesViewModel.consumeNotice()
        }
    }
}

@Composable
private fun NoticesHeader(state: NoticesUiState) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text("Notices", color = Navy, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text(
            text = when {
                state.isLoading -> "Loading your notices…"
                state.notices.isEmpty() -> "Post a notice to a year and shift."
                state.notices.size == 1 -> "1 notice posted"
                else -> "${state.notices.size} notices posted"
            },
            color = Muted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun LoadingCard() {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Text("Loading notices…", Modifier.padding(20.dp), color = Muted,
            style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NoScopesCard() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFFFF7ED)).padding(20.dp)
    ) {
        Text("No classes assigned", color = Navy, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "You need a class assignment before you can post a notice.",
            color = Muted, style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun EmptyNoticesCard() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Campaign, null, tint = Blue.copy(alpha = .55f), modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(10.dp))
        Text("No notices yet", color = Navy, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "Use Post Notice to reach a year and shift. Attach a Drive link if there is a document.",
            color = Muted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Coral.copy(alpha = .10f))) {
        Column(Modifier.padding(16.dp)) {
            Text(message, color = Coral, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRetry) { Text("Try again", color = Coral) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoticeCard(notice: PostedNotice) {
    val context = LocalContext.current

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(11.dp))
                        .background(priorityColor(notice.priority).copy(alpha = .13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Campaign, null, tint = priorityColor(notice.priority),
                        modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(notice.title, color = Navy, style = MaterialTheme.typography.titleSmall)
                    if (notice.publishedAt.isNotBlank()) {
                        Text(
                            notice.publishedAt.take(10),
                            color = Muted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            // FlowRow, not Row: the year label is long ("Third Year · TY - Information
            // Technology") and in a single-line Row it consumed the width the priority
            // badge needed, squeezing the badge's text into a one-character-wide column.
            // Wrapping lets the chips fall onto the next line instead.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (notice.yearLabel.isNotBlank()) Chip(notice.yearLabel, Purple)
                if (notice.shiftLabel.isNotBlank()) Chip(notice.shiftLabel, Mint)
                Chip(notice.category.replaceFirstChar { it.uppercase() }, Blue)
                if (notice.priority != NoticePriority.NORMAL) {
                    Chip(notice.priority.label, priorityColor(notice.priority))
                }
            }

            Spacer(Modifier.height(9.dp))
            Text(notice.content, color = Color(0xFF334155), style = MaterialTheme.typography.bodySmall)

            if (!notice.driveUrl.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(notice.driveUrl)))
                        }
                    },
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Open Attachment")
                }
            }
        }
    }
}

private fun priorityColor(priority: NoticePriority): Color = when (priority) {
    NoticePriority.NORMAL -> Blue
    NoticePriority.IMPORTANT -> Color(0xFFF2AA2B)
    NoticePriority.URGENT -> Coral
}

@Composable
private fun Chip(label: String, accent: Color) {
    Text(
        label,
        color = accent,
        style = MaterialTheme.typography.labelSmall,
        // Single line by construction. FlowRow already gives a chip a whole line when the
        // chips do not fit, so wrapping should not occur; this is a backstop so a chip that
        // is squeezed anyway degrades to an ellipsis rather than to stacked letters.
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = .11f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostNoticeSheet(state: NoticesUiState, viewModel: NoticesViewModel) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = viewModel::dismissForm,
        sheetState = sheetState,
        containerColor = Color(0xFFF7F8FC)
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Text("Post a notice", color = Navy, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            Text("Sent to one year and one shift.", color = Muted,
                style = MaterialTheme.typography.bodySmall)

            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Heading") },
                placeholder = { Text("e.g. DBMS Practical Exam schedule") },
                singleLine = true,
                isError = state.titleError != null,
                supportingText = state.titleError?.let { { Text(it) } },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.content,
                onValueChange = viewModel::onContentChange,
                label = { Text("Notice text") },
                minLines = 3,
                isError = state.contentError != null,
                supportingText = state.contentError?.let { { Text(it) } },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.driveUrl,
                onValueChange = viewModel::onDriveUrlChange,
                label = { Text("Google Drive link (optional)") },
                placeholder = { Text("https://drive.google.com/…") },
                singleLine = true,
                isError = state.linkError != null,
                supportingText = {
                    Text(state.linkError ?: "Only needed when there is a document to attach.")
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OptionChips(
                label = "Category",
                options = NoticeCategoryOption.entries,
                selected = state.category,
                labelOf = { it.label },
                onSelect = { viewModel.onCategoryChange(it) }
            )

            OptionChips(
                label = "Priority",
                options = NoticePriority.entries,
                selected = state.priority,
                labelOf = { it.label },
                onSelect = { viewModel.onPriorityChange(it) }
            )

            YearDropdown(state, viewModel::onYearSelected)
            ShiftDropdown(state, viewModel::onShiftSelected)

            state.scopeError?.let { Text(it, color = Coral, style = MaterialTheme.typography.bodySmall) }
            state.error?.let { Text(it, color = Coral, style = MaterialTheme.typography.bodySmall) }

            Button(
                onClick = viewModel::postNotice,
                enabled = state.canPost,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Navy,
                    disabledContainerColor = Navy.copy(alpha = .35f)
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                if (state.isPosting) {
                    CircularProgressIndicator(Modifier.size(17.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Post notice")
                }
            }
        }
    }
}

@Composable
private fun <T> OptionChips(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column {
        Text(label, color = Muted, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(labelOf(option)) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YearDropdown(state: NoticesUiState, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selected = state.years.firstOrNull { it.classId == state.selectedYearId }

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
            state.years.forEach { year ->
                DropdownMenuItem(
                    text = { Text(year.label) },
                    onClick = { onSelect(year.classId); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShiftDropdown(state: NoticesUiState, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selected = state.shifts.firstOrNull { it.shiftId == state.selectedShiftId }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected?.shiftLabel.orEmpty(),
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
                    text = { Text(shift.shiftLabel) },
                    onClick = { onSelect(shift.shiftId); expanded = false }
                )
            }
        }
    }
}