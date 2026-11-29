package com.example.studentappgpm.ui.screens.notes

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.data.model.NoteFileType
import com.example.studentappgpm.data.model.NoteResource
import com.example.studentappgpm.data.model.NoteSubject
import com.example.studentappgpm.data.model.NotesSummary
import com.example.studentappgpm.ui.components.GpmBottomNavigation
import com.example.studentappgpm.ui.components.GpmHamburgerButton
import com.example.studentappgpm.ui.components.GpmSearchBar
import com.example.studentappgpm.ui.components.GpmSearchIconButton
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple

/**
 * Notes & Resources Screen for MyGPM Student App.
 *
 * Provides organized access to lecture notes, study materials, and subject resources.
 * Supports tabbed filtering (My Notes, Subjects, Pinned), search, and subject drill-down.
 */
@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    departmentYear: String = "Information Technology • 3rd Year",
    onNavigateToHome: () -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToNotices: () -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToCollegeHub: () -> Unit = {},
    onNavigateToCurriculum: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    // The ViewModel is created with the nav graph, so its first load can run before the
    // student has signed in. Retrying on entry clears that failure, and is a no-op once
    // a load has succeeded.
    LaunchedEffect(Unit) {
        viewModel.retryIfFailed()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GpmLavenderBackground)
    ) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = GpmPrimaryPurple,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            uiState.errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.errorMessage ?: "Failed to load notes",
                        color = Color(0xFFEF4444),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            uiState.notesData != null -> {
                val data = uiState.notesData!!

                Column(modifier = Modifier.fillMaxSize()) {
                    // Main scrollable content
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Header
                        item {
                            NotesHeader(
                                isSearchActive = uiState.isSearchActive,
                                searchQuery = uiState.searchQuery,
                                departmentYear = departmentYear,
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onToggleSearch = { viewModel.toggleSearch() },
                                onMenuClick = onMenuClick,
                                onProfileClick = onNavigateToProfile
                            )
                        }

                        // 2. Tabs Row
                        item {
                            NotesTabRow(
                                selectedTab = uiState.selectedTab,
                                onTabSelected = { viewModel.selectTab(it) }
                            )
                        }

                        // Content based on search active or tab selection
                        if (uiState.isSearchActive && uiState.searchQuery.isNotBlank()) {
                            // Search Results
                            item {
                                Text(
                                    text = "Search Results (${uiState.filteredResources.size})",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1B4B)
                                )
                            }
                            if (uiState.filteredResources.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = "🔍",
                                        title = "No resources found",
                                        subtitle = "Try searching with a different term"
                                    )
                                }
                            } else {
                                items(uiState.filteredResources, key = { it.id }, contentType = { "noteResource" }) { resource ->
                                    NoteResourceCard(
                                        resource = resource,
                                        isPinned = uiState.pinnedResourceIds.contains(resource.id),
                                        onTogglePin = { viewModel.togglePin(resource.id) }
                                    )
                                }
                            }
                        } else {
                            when (uiState.selectedTab) {
                                NotesTab.MY_NOTES -> {
                                    // 3. Summary Card
                                    item {
                                        NotesSummaryCard(summary = data.summary)
                                    }

                                    // 4. Recently Added Section
                                    item {
                                        RecentlyAddedSection(
                                            resources = if (uiState.showAllRecent) data.allResources else data.recentResources,
                                            pinnedIds = uiState.pinnedResourceIds,
                                            isExpanded = uiState.showAllRecent,
                                            onToggleExpand = { viewModel.toggleShowAllRecent() },
                                            onTogglePin = { viewModel.togglePin(it) }
                                        )
                                    }

                                    // 5. Subjects Section
                                    item {
                                        SubjectsSection(
                                            subjects = data.subjects,
                                            onSubjectClick = { subjectId ->
                                                viewModel.selectTab(NotesTab.SUBJECTS)
                                                viewModel.selectSubject(subjectId)
                                            },
                                            onViewAllClick = {
                                                viewModel.selectTab(NotesTab.SUBJECTS)
                                            }
                                        )
                                    }
                                }
                                NotesTab.SUBJECTS -> {
                                    if (uiState.selectedSubjectId != null) {
                                        // Filtered by subject
                                        val selectedSubject = data.subjects.find { it.id == uiState.selectedSubjectId }
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "← All Subjects",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = GpmPrimaryPurple,
                                                    modifier = Modifier.clickable { viewModel.clearSubjectFilter() }
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = selectedSubject?.name ?: "Subject Notes",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1E1B4B)
                                                )
                                            }
                                        }
                                        items(uiState.filteredResources, key = { it.id }, contentType = { "noteResource" }) { resource ->
                                            NoteResourceCard(
                                                resource = resource,
                                                isPinned = uiState.pinnedResourceIds.contains(resource.id),
                                                onTogglePin = { viewModel.togglePin(resource.id) }
                                            )
                                        }
                                    } else {
                                        // All subjects list
                                        item {
                                            Text(
                                                text = "All Subjects (${data.subjects.size})",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1E1B4B)
                                            )
                                        }
                                        items(data.subjects, key = { it.id }, contentType = { "noteSubject" }) { subject ->
                                            SubjectRowCard(
                                                subject = subject,
                                                onClick = { viewModel.selectSubject(subject.id) }
                                            )
                                        }
                                    }
                                }
                                NotesTab.PINNED -> {
                                    val pinnedResources = viewModel.getPinnedResources()
                                    item {
                                        Text(
                                            text = "Pinned Notes (${pinnedResources.size})",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1E1B4B)
                                        )
                                    }
                                    if (pinnedResources.isEmpty()) {
                                        item {
                                            EmptyStateView(
                                                icon = "📌",
                                                title = "No pinned notes yet",
                                                subtitle = "Tap the options menu on any note to pin it here for quick access"
                                            )
                                        }
                                    } else {
                                        items(pinnedResources, key = { it.id }, contentType = { "pinnedNote" }) { resource ->
                                            NoteResourceCard(
                                                resource = resource,
                                                isPinned = true,
                                                onTogglePin = { viewModel.togglePin(resource.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Navigation Bar — fixed below content
                    GpmBottomNavigation(
                        currentRoute = "notes",
                        onHomeClick = onNavigateToHome,
                        onAttendanceClick = onNavigateToAttendance,
                        onNotesClick = { /* Already on Notes */ },
                        onNoticesClick = onNavigateToNotices,
                        onCollegeHubClick = onNavigateToCollegeHub,
                        onCurriculumClick = onNavigateToCurriculum,
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  1. HEADER
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NotesHeader(
    isSearchActive: Boolean,
    searchQuery: String,
    departmentYear: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hamburger Menu Icon
            GpmHamburgerButton(onClick = onMenuClick)

            Spacer(modifier = Modifier.width(8.dp))

            // Title & Subtitle
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFE0E7FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "📖", fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Notes",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1B4B),
                        letterSpacing = (-0.3).sp
                    )
                }
                Text(
                    text = departmentYear,
                    fontSize = 11.sp,
                    color = Color(0xFF6E6B87),
                    fontWeight = FontWeight.Normal
                )
            }

            // Search Icon Button (shared component)
            GpmSearchIconButton(
                isActive = isSearchActive,
                onClick = onToggleSearch
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Profile Avatar
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))
                        )
                    )
                    .border(1.5.dp, Color.White, CircleShape)
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🧑\u200D🎓", fontSize = 16.sp)
            }
        }

        // Expandable Search Bar (shared component)
        GpmSearchBar(
            isVisible = isSearchActive,
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            onClearQuery = { onSearchQueryChange("") },
            placeholderText = "Search notes, subjects, files..."
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  2. TABS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NotesTabRow(
    selectedTab: NotesTab,
    onTabSelected: (NotesTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFECEAF8))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NotesTabItem(
            title = "My Notes",
            isSelected = selectedTab == NotesTab.MY_NOTES,
            modifier = Modifier.weight(1f),
            onClick = { onTabSelected(NotesTab.MY_NOTES) }
        )
        NotesTabItem(
            title = "Subjects",
            isSelected = selectedTab == NotesTab.SUBJECTS,
            modifier = Modifier.weight(1f),
            onClick = { onTabSelected(NotesTab.SUBJECTS) }
        )
        NotesTabItem(
            title = "Pinned",
            isSelected = selectedTab == NotesTab.PINNED,
            modifier = Modifier.weight(1f),
            onClick = { onTabSelected(NotesTab.PINNED) }
        )
    }
}

@Composable
private fun NotesTabItem(
    title: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) GpmPrimaryPurple else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (isSelected) Color.White else Color(0xFF6E6B87)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  3. SUMMARY CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NotesSummaryCard(summary: NotesSummary) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF6A5CE6), Color(0xFF5B4BD8))
                )
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${summary.totalResources}",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "Total Resources",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(36.dp)
                    .background(Color.White.copy(alpha = 0.25f))
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${summary.recentlyAdded}",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "Recently Added",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  4. RECENTLY ADDED
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun RecentlyAddedSection(
    resources: List<NoteResource>,
    pinnedIds: Set<String>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onTogglePin: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Recently Added",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B)
            )
            Text(
                text = if (isExpanded) "Show less ↑" else "View all →",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = GpmPrimaryPurple,
                modifier = Modifier.clickable(onClick = onToggleExpand)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            resources.forEach { resource ->
                NoteResourceCard(
                    resource = resource,
                    isPinned = pinnedIds.contains(resource.id),
                    onTogglePin = { onTogglePin(resource.id) }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  RESOURCE CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NoteResourceCard(
    resource: NoteResource,
    isPinned: Boolean,
    onTogglePin: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val openDrive = {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(resource.driveUrl.ifBlank { "https://drive.google.com" }))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    val fileBgColor = when (resource.fileType) {
        NoteFileType.PDF -> Color(0xFFFEE2E2)
        NoteFileType.PPT -> Color(0xFFFFEDD5)
        NoteFileType.IMAGE -> Color(0xFFE0E7FF)
        NoteFileType.DOC -> Color(0xFFE0F2FE)
        NoteFileType.DRIVE -> Color(0xFFDCFCE7)
    }

    val fileTextColor = when (resource.fileType) {
        NoteFileType.PDF -> Color(0xFFDC2626)
        NoteFileType.PPT -> Color(0xFFEA580C)
        NoteFileType.IMAGE -> Color(0xFF4F46E5)
        NoteFileType.DOC -> Color(0xFF0284C7)
        NoteFileType.DRIVE -> Color(0xFF15803D)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFF1EFF8), RoundedCornerShape(16.dp))
            .clickable { openDrive() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // File type badge icon
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(fileBgColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = resource.fileType.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = fileTextColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = resource.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1B4B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPinned) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "📌", fontSize = 11.sp)
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = resource.subjectName,
                        fontSize = 11.sp,
                        color = Color(0xFF6E6B87)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFCBD5E1))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFCBD5E1))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = resource.timeAgo,
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            // 3-dot overflow menu
            Box {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { showMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⋮",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Open in Google Drive ↗",
                                fontSize = 13.sp
                            )
                        },
                        onClick = {
                            showMenu = false
                            openDrive()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isPinned) "Unpin" else "Pin to top",
                                fontSize = 13.sp
                            )
                        },
                        onClick = {
                            showMenu = false
                            onTogglePin()
                        }
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  5. SUBJECTS SECTION
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SubjectsSection(
    subjects: List<NoteSubject>,
    onSubjectClick: (String) -> Unit,
    onViewAllClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Subjects",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B)
            )
            Text(
                text = "View all →",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = GpmPrimaryPurple,
                modifier = Modifier.clickable(onClick = onViewAllClick)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(subjects, key = { it.id }, contentType = { "subjectCard" }) { subject ->
                SubjectCard(
                    subject = subject,
                    onClick = { onSubjectClick(subject.id) }
                )
            }
        }
    }
}

@Composable
private fun SubjectCard(
    subject: NoteSubject,
    onClick: () -> Unit
) {
    val iconEmoji = when (subject.iconType) {
        "network" -> "🌐"
        "computer" -> "💻"
        "code" -> "🐍"
        "web" -> "🌍"
        else -> "📚"
    }

    Box(
        modifier = Modifier
            .width(135.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFF1EFF8), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1EEFD)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = iconEmoji, fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subject.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${subject.resourceCount} resources",
                fontSize = 10.sp,
                color = Color(0xFF6E6B87)
            )
        }
    }
}

@Composable
private fun SubjectRowCard(
    subject: NoteSubject,
    onClick: () -> Unit
) {
    val iconEmoji = when (subject.iconType) {
        "network" -> "🌐"
        "computer" -> "💻"
        "code" -> "🐍"
        "web" -> "🌍"
        else -> "📚"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFF1EFF8), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF1EEFD)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = iconEmoji, fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subject.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${subject.resourceCount} resources available",
                    fontSize = 11.sp,
                    color = Color(0xFF6E6B87)
                )
            }
            Text(
                text = "›",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF94A3B8)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  EMPTY STATE
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun EmptyStateView(
    icon: String,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = icon, fontSize = 36.sp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = Color(0xFF6E6B87),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}
