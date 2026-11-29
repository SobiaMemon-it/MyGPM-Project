package com.example.studentappgpm.ui.screens.notices

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.data.model.NoticeCategory
import com.example.studentappgpm.data.model.NoticeFilterTab
import com.example.studentappgpm.data.model.NoticeIconType
import com.example.studentappgpm.data.model.NoticeItem
import com.example.studentappgpm.ui.components.GpmBottomNavigation
import com.example.studentappgpm.ui.components.GpmHamburgerButton
import com.example.studentappgpm.ui.components.GpmSearchBar
import com.example.studentappgpm.ui.components.GpmSearchIconButton
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple

/**
 * Notices Screen for MyGPM Student App.
 *
 * Exact visual reproduction of the authoritative reference design:
 * - Header with hamburger icon, title, subtitle, search icon button, and student avatar with online status
 * - Functional filter tabs: All (purple active pill), Important (red dot), Exams (blue dot)
 * - Important Notice banner with soft peach-pink gradient, badge, metadata, clipboard & alarm clock illustration, and chevron
 * - All Notices section with functional "View all ›" toggle and clickable notice cards matching the exact reference
 * - Functional search with dynamic filtering and dismiss action
 * - Notice details modal bottom sheet for inspecting notice content & attachments
 * - Fixed 8-item bottom navigation with Notices active
 */
@Composable
fun NoticesScreen(
    viewModel: NoticesViewModel,
    onNavigateToHome: () -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToNotes: () -> Unit = {},
    onNavigateToNotices: () -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToCollegeHub: () -> Unit = {},
    onNavigateToCurriculum: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    // Dismiss notice details on back press if open
    BackHandler(enabled = uiState.selectedNoticeForDetail != null) {
        viewModel.dismissNoticeDetail()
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
                        text = uiState.errorMessage ?: "Failed to load notices",
                        color = Color(0xFFEF4444),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Scrollable content area
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 10.dp,
                            bottom = 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Header
                        item {
                            NoticesHeader(
                                isSearchActive = uiState.isSearchActive,
                                searchQuery = uiState.searchQuery,
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onToggleSearch = { viewModel.toggleSearch() },
                                onClearSearch = { viewModel.clearSearch() },
                                onMenuClick = onMenuClick,
                                onProfileClick = onNavigateToProfile
                            )
                        }

                        // 2. Filter Tabs Row (All, Important, Exams)
                        item {
                            NoticesTabRow(
                                selectedTab = uiState.selectedTab,
                                onTabSelected = { viewModel.selectTab(it) }
                            )
                        }

                        // 3. Important Notice Banner Section (visible when not actively searching or when search matches it)
                        val featured = uiState.featuredImportantNotice
                        if (featured != null && !uiState.isSearchActive && uiState.selectedTab != NoticeFilterTab.EXAMS) {
                            item {
                                ImportantNoticeSection(
                                    notice = featured,
                                    onClick = { viewModel.selectNoticeForDetail(featured) }
                                )
                            }
                        }

                        // 4. "All Notices" Section Header
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val sectionTitle = when {
                                    uiState.isSearchActive && uiState.searchQuery.isNotBlank() ->
                                        "Search Results (${uiState.displayedNotices.size})"
                                    uiState.selectedTab == NoticeFilterTab.IMPORTANT -> "Important Notices"
                                    uiState.selectedTab == NoticeFilterTab.EXAMS -> "Exam Notices"
                                    else -> "All Notices"
                                }

                                Text(
                                    text = sectionTitle,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1B4B)
                                )

                                if (!uiState.isSearchActive && uiState.selectedTab == NoticeFilterTab.ALL) {
                                    Text(
                                        text = if (uiState.showAllNotices) "Show less ↑" else "View all ›",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = GpmPrimaryPurple,
                                        modifier = Modifier
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { viewModel.toggleShowAll() }
                                            )
                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                    )
                                }
                            }
                        }

                        // 5. Notice Cards List
                        if (uiState.displayedNotices.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(text = "🔔", fontSize = 32.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (uiState.isSearchActive) "No notices match your search" else "No notices available",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }
                        } else {
                            items(uiState.displayedNotices, key = { it.id }) { notice ->
                                NoticeCard(
                                    notice = notice,
                                    onClick = { viewModel.selectNoticeForDetail(notice) }
                                )
                            }
                        }
                    }

                    // 6. Fixed Bottom Navigation Bar
                    GpmBottomNavigation(
                        currentRoute = "notices",
                        onHomeClick = onNavigateToHome,
                        onAttendanceClick = onNavigateToAttendance,
                        onNotesClick = onNavigateToNotes,
                        onNoticesClick = { /* Already on Notices */ },
                        onCollegeHubClick = onNavigateToCollegeHub,
                        onCurriculumClick = onNavigateToCurriculum
                    )
                }
            }
        }

        // Notice Details Modal Bottom Sheet
        uiState.selectedNoticeForDetail?.let { selectedNotice ->
            NoticeDetailBottomSheet(
                notice = selectedNotice,
                onDismiss = { viewModel.dismissNoticeDetail() }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  1. HEADER COMPONENT
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NoticesHeader(
    isSearchActive: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hamburger Menu Icon
            GpmHamburgerButton(onClick = onMenuClick)

            Spacer(modifier = Modifier.width(10.dp))

            // Title & Subtitle Column
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Notices",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    letterSpacing = (-0.3).sp
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "Stay informed. Never miss an update.",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Normal
                )
            }

            // Search Icon Button (shared component)
            GpmSearchIconButton(
                isActive = isSearchActive,
                onClick = onToggleSearch
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Student Profile Avatar with Online Status Indicator
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                // Circular Avatar
                Canvas(modifier = Modifier.size(36.dp)) {
                    drawStudentAvatar()
                }

                // Green Online Indicator Dot (Bottom-Right)
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E))
                )
            }
        }

        // Expandable Search Bar (shared component)
        GpmSearchBar(
            isVisible = isSearchActive,
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            onClearQuery = onClearSearch,
            placeholderText = "Search notices..."
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  2. FILTER TABS ROW
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NoticesTabRow(
    selectedTab: NoticeFilterTab,
    onTabSelected: (NoticeFilterTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tab 1: All
        FilterPill(
            label = "All",
            isSelected = selectedTab == NoticeFilterTab.ALL,
            indicatorColor = null,
            onClick = { onTabSelected(NoticeFilterTab.ALL) }
        )

        // Tab 2: Important
        FilterPill(
            label = "Important",
            isSelected = selectedTab == NoticeFilterTab.IMPORTANT,
            indicatorColor = Color(0xFFEF4444), // Red dot
            onClick = { onTabSelected(NoticeFilterTab.IMPORTANT) }
        )

        // Tab 3: Exams
        FilterPill(
            label = "Exams",
            isSelected = selectedTab == NoticeFilterTab.EXAMS,
            indicatorColor = Color(0xFF3B82F6), // Blue dot
            onClick = { onTabSelected(NoticeFilterTab.EXAMS) }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    isSelected: Boolean,
    indicatorColor: Color?,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) Color(0xFF635BFF) else Color.White
    val textColor = if (isSelected) Color.White else Color(0xFF334155)
    val borderColor = if (isSelected) Color.Transparent else Color(0xFFE2E8F0)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Indicator Dot (red for Important, blue for Exams when unselected)
            if (indicatorColor != null && !isSelected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(indicatorColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  3. IMPORTANT NOTICE SECTION
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ImportantNoticeSection(
    notice: NoticeItem,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Section Title with Bell Icon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            Canvas(modifier = Modifier.size(17.dp)) {
                drawSectionBellIcon(Color(0xFFF97316))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Important Notice",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B)
            )
        }

        // Peach-Pink Gradient Banner Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFF0ED),
                            Color(0xFFFFE8EC),
                            Color(0xFFFCE7F3)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color(0xFFFFD1D6).copy(alpha = 0.7f),
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Information Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    // IMPORTANT Pill Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFFFE2E5))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "IMPORTANT",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444),
                            letterSpacing = 0.4.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(7.dp))

                    // Notice Title
                    Text(
                        text = notice.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1B4B),
                        lineHeight = 19.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Date & Clock Meta Row
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(modifier = Modifier.size(13.dp)) {
                            drawCalendarOutlineIcon(Color(0xFF64748B))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = notice.date,
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.Normal
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Canvas(modifier = Modifier.size(13.dp)) {
                            drawClockOutlineIcon(Color(0xFF64748B))
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right Illustration: Clipboard Checklist & Alarm Clock
                Canvas(modifier = Modifier.size(76.dp, 60.dp)) {
                    drawImportantNoticeIllustration()
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Right Chevron Arrow
                Canvas(modifier = Modifier.size(14.dp)) {
                    drawChevronRight(Color(0xFF94A3B8))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  4. NOTICE CARD COMPONENT
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NoticeCard(
    notice: NoticeItem,
    onClick: () -> Unit
) {
    val isExam = notice.category == NoticeCategory.EXAM

    // Badge styling
    val badgeBg = if (isExam) Color(0xFFEDE9FE) else Color(0xFFFFE4E6)
    val badgeColor = if (isExam) Color(0xFF635BFF) else Color(0xFFEF4444)
    val badgeText = notice.category.label

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 1.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color(0x0A000000)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        // Decorative subtle pastel corner wave in bottom-right (exact reference detail)
        Canvas(
            modifier = Modifier
                .size(60.dp)
                .align(Alignment.BottomEnd)
        ) {
            val waveColor = if (isExam) Color(0xFFEDE9FE).copy(alpha = 0.5f) else Color(0xFFFFE4E6).copy(alpha = 0.5f)
            val path = Path().apply {
                moveTo(size.width, size.height * 0.4f)
                cubicTo(
                    size.width * 0.6f, size.height * 0.5f,
                    size.width * 0.4f, size.height * 0.8f,
                    size.width * 0.2f, size.height
                )
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path, color = waveColor)
        }

        // Card Content
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Category Squircle Icon
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(getIconContainerBg(notice.iconType)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    drawNoticeTypeIcon(notice.iconType)
                }
            }

            Spacer(modifier = Modifier.width(13.dp))

            // Middle Info Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                // Category Pill Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        letterSpacing = 0.4.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Notice Title
                Text(
                    text = notice.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(5.dp))

                // Date & Time Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(modifier = Modifier.size(12.dp)) {
                        drawCalendarOutlineIcon(Color(0xFF64748B))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = notice.date,
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Normal
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Canvas(modifier = Modifier.size(12.dp)) {
                        drawClockOutlineIcon(Color(0xFF64748B))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = notice.time,
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right Chevron Arrow
            Canvas(modifier = Modifier.size(14.dp)) {
                drawChevronRight(Color(0xFF94A3B8))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  5. NOTICE DETAIL BOTTOM SHEET
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoticeDetailBottomSheet(
    notice: NoticeItem,
    onDismiss: () -> Unit
) {
    val isExam = notice.category == NoticeCategory.EXAM
    val badgeBg = if (isExam) Color(0xFFEDE9FE) else Color(0xFFFFE4E6)
    val badgeColor = if (isExam) Color(0xFF635BFF) else Color(0xFFEF4444)
    var isDownloaded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header Row: Category Badge & Issuer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = notice.category.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        letterSpacing = 0.4.sp
                    )
                }

                Text(
                    text = notice.department,
                    fontSize = 11.5.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Notice Title
            Text(
                text = notice.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B),
                lineHeight = 24.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Date & Time Timestamp
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(modifier = Modifier.size(13.dp)) {
                    drawCalendarOutlineIcon(Color(0xFF64748B))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = notice.date,
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "•", fontSize = 11.sp, color = Color(0xFF94A3B8))
                Spacer(modifier = Modifier.width(8.dp))
                Canvas(modifier = Modifier.size(13.dp)) {
                    drawClockOutlineIcon(Color(0xFF64748B))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = notice.time,
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Divider line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFE2E8F0))
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Notice Description Content
            Text(
                text = notice.description,
                fontSize = 14.sp,
                color = Color(0xFF334155),
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal
            )

            // Attachment Card (if present)
            notice.attachmentName?.let { attachmentName ->
                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // PDF icon box
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFE4E6)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "PDF",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF4444)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attachmentName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1E1B4B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = notice.attachmentSize ?: "Document",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Download Action Button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDownloaded) Color(0xFFECFDF5) else Color(0xFFEDE9FE))
                                .clickable { isDownloaded = !isDownloaded }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isDownloaded) "Downloaded ✓" else "Download",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDownloaded) Color(0xFF10B981) else GpmPrimaryPurple
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Close Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF1F5F9))
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Close",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  6. CANVAS DRAWING HELPERS
// ─────────────────────────────────────────────────────────────────────────────

private fun getIconContainerBg(iconType: NoticeIconType): Color {
    return when (iconType) {
        NoticeIconType.DOCUMENT_PENCIL -> Color(0xFFEDE9FE)
        NoticeIconType.DOCUMENT_EXCLAMATION -> Color(0xFFFFE4E6)
        NoticeIconType.DOCUMENT_LINES -> Color(0xFFE0F2FE)
        NoticeIconType.MEGAPHONE -> Color(0xFFEDE9FE)
        NoticeIconType.CALENDAR -> Color(0xFFFEF3C7)
    }
}

/**
 * Draws specific notice icon based on NoticeIconType.
 */
private fun DrawScope.drawNoticeTypeIcon(iconType: NoticeIconType) {
    val w = size.width
    val h = size.height
    when (iconType) {
        NoticeIconType.DOCUMENT_PENCIL -> {
            // Document with pencil (DBMS Practical Exam) - purple
            val stroke = 1.6.dp.toPx()
            val purple = Color(0xFF6366F1)
            // Document outline
            val docPath = Path().apply {
                moveTo(w * 0.2f, h * 0.15f)
                lineTo(w * 0.6f, h * 0.15f)
                lineTo(w * 0.78f, h * 0.33f)
                lineTo(w * 0.78f, h * 0.85f)
                lineTo(w * 0.2f, h * 0.85f)
                close()
            }
            drawPath(docPath, purple, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Folded corner
            val fold = Path().apply {
                moveTo(w * 0.6f, h * 0.15f)
                lineTo(w * 0.6f, h * 0.33f)
                lineTo(w * 0.78f, h * 0.33f)
            }
            drawPath(fold, purple, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Pencil across bottom right
            drawLine(purple, Offset(w * 0.45f, h * 0.82f), Offset(w * 0.85f, h * 0.5f), stroke * 1.2f, StrokeCap.Round)
        }
        NoticeIconType.DOCUMENT_EXCLAMATION -> {
            // Document with alert/exclamation (Revised Grading Policy) - red
            val stroke = 1.6.dp.toPx()
            val red = Color(0xFFEF4444)
            // Document outline
            val docPath = Path().apply {
                moveTo(w * 0.2f, h * 0.15f)
                lineTo(w * 0.6f, h * 0.15f)
                lineTo(w * 0.78f, h * 0.33f)
                lineTo(w * 0.78f, h * 0.85f)
                lineTo(w * 0.2f, h * 0.85f)
                close()
            }
            drawPath(docPath, red, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Exclamation circle on bottom right of document
            drawCircle(red, w * 0.16f, Offset(w * 0.72f, h * 0.72f))
            drawLine(Color.White, Offset(w * 0.72f, h * 0.63f), Offset(w * 0.72f, h * 0.73f), 1.6.dp.toPx(), StrokeCap.Round)
            drawCircle(Color.White, 1.2.dp.toPx(), Offset(w * 0.72f, h * 0.79f))
        }
        NoticeIconType.DOCUMENT_LINES -> {
            // Document with horizontal text lines (Mid Sem Exam, Updated Syllabus) - blue
            val stroke = 1.6.dp.toPx()
            val blue = Color(0xFF0284C7)
            val docPath = Path().apply {
                moveTo(w * 0.22f, h * 0.15f)
                lineTo(w * 0.58f, h * 0.15f)
                lineTo(w * 0.78f, h * 0.35f)
                lineTo(w * 0.78f, h * 0.85f)
                lineTo(w * 0.22f, h * 0.85f)
                close()
            }
            drawPath(docPath, blue, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Text lines
            drawLine(blue, Offset(w * 0.32f, h * 0.48f), Offset(w * 0.68f, h * 0.48f), stroke, StrokeCap.Round)
            drawLine(blue, Offset(w * 0.32f, h * 0.62f), Offset(w * 0.68f, h * 0.62f), stroke, StrokeCap.Round)
            drawLine(blue, Offset(w * 0.32f, h * 0.76f), Offset(w * 0.52f, h * 0.76f), stroke, StrokeCap.Round)
        }
        NoticeIconType.MEGAPHONE -> {
            // Megaphone / Speaker (Library Timings) - purple
            val stroke = 1.6.dp.toPx()
            val purple = Color(0xFF8B5CF6)
            // Cone of megaphone
            val cone = Path().apply {
                moveTo(w * 0.32f, h * 0.38f)
                lineTo(w * 0.65f, h * 0.22f)
                lineTo(w * 0.65f, h * 0.78f)
                lineTo(w * 0.32f, h * 0.62f)
                close()
            }
            drawPath(cone, purple, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Handle
            drawLine(purple, Offset(w * 0.38f, h * 0.62f), Offset(w * 0.34f, h * 0.85f), stroke * 1.2f, StrokeCap.Round)
            // Sound wave arcs
            val arc1 = Path().apply {
                moveTo(w * 0.74f, h * 0.35f)
                cubicTo(w * 0.8f, h * 0.45f, w * 0.8f, h * 0.55f, w * 0.74f, h * 0.65f)
            }
            drawPath(arc1, purple, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        NoticeIconType.CALENDAR -> {
            drawCalendarOutlineIcon(Color(0xFFD97706))
        }
    }
}

/**
 * Draws the clipboard checklist and red alarm clock illustration for the Important Notice banner.
 */
private fun DrawScope.drawImportantNoticeIllustration() {
    val w = size.width
    val h = size.height

    // 1. Clipboard body (angled slightly or upright)
    val cbLeft = w * 0.12f
    val cbTop = h * 0.1f
    val cbWidth = w * 0.48f
    val cbHeight = h * 0.82f

    // Clipboard backboard (blue/purple)
    drawRoundRect(
        color = Color(0xFF6366F1),
        topLeft = Offset(cbLeft, cbTop),
        size = Size(cbWidth, cbHeight),
        cornerRadius = CornerRadius(6.dp.toPx())
    )

    // Inner paper sheet (white)
    val pInset = 3.dp.toPx()
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(cbLeft + pInset, cbTop + pInset + 6.dp.toPx()),
        size = Size(cbWidth - (pInset * 2), cbHeight - (pInset * 2) - 6.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx())
    )

    // Clipboard top clip (dark navy/blue)
    drawRoundRect(
        color = Color(0xFF1E1B4B),
        topLeft = Offset(cbLeft + (cbWidth * 0.28f), cbTop - 2.dp.toPx()),
        size = Size(cbWidth * 0.44f, 7.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx())
    )

    // Checklist checkboxes & lines on clipboard
    val checkColor = Color(0xFF3B82F6)
    val lineCol = Color(0xFFE2E8F0)
    for (i in 0..2) {
        val yOffset = cbTop + 14.dp.toPx() + (i * 11.dp.toPx())
        // Checkmark box
        drawRoundRect(
            color = checkColor,
            topLeft = Offset(cbLeft + 7.dp.toPx(), yOffset),
            size = Size(7.dp.toPx(), 7.dp.toPx()),
            cornerRadius = CornerRadius(1.5.dp.toPx())
        )
        // Little check tick inside
        val tick = Path().apply {
            moveTo(cbLeft + 8.5.dp.toPx(), yOffset + 3.5.dp.toPx())
            lineTo(cbLeft + 10.dp.toPx(), yOffset + 5.dp.toPx())
            lineTo(cbLeft + 13.dp.toPx(), yOffset + 2.dp.toPx())
        }
        drawPath(tick, Color.White, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
        // Content line
        drawLine(
            color = lineCol,
            start = Offset(cbLeft + 18.dp.toPx(), yOffset + 3.5.dp.toPx()),
            end = Offset(cbLeft + cbWidth - 6.dp.toPx(), yOffset + 3.5.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 2. Cute Alarm Clock beside clipboard
    val clockCenterX = w * 0.68f
    val clockCenterY = h * 0.58f
    val clockRadius = w * 0.22f

    // Bells on top of clock (red/coral)
    val bellRadius = clockRadius * 0.38f
    drawCircle(Color(0xFFEF4444), bellRadius, Offset(clockCenterX - (clockRadius * 0.7f), clockCenterY - (clockRadius * 0.7f)))
    drawCircle(Color(0xFFEF4444), bellRadius, Offset(clockCenterX + (clockRadius * 0.7f), clockCenterY - (clockRadius * 0.7f)))

    // Clock feet (pegs)
    drawLine(
        Color(0xFF1E1B4B),
        Offset(clockCenterX - (clockRadius * 0.6f), clockCenterY + (clockRadius * 0.8f)),
        Offset(clockCenterX - (clockRadius * 0.85f), clockCenterY + (clockRadius * 1.15f)),
        2.dp.toPx(),
        StrokeCap.Round
    )
    drawLine(
        Color(0xFF1E1B4B),
        Offset(clockCenterX + (clockRadius * 0.6f), clockCenterY + (clockRadius * 0.8f)),
        Offset(clockCenterX + (clockRadius * 0.85f), clockCenterY + (clockRadius * 1.15f)),
        2.dp.toPx(),
        StrokeCap.Round
    )

    // Clock outer body (bright coral red)
    drawCircle(Color(0xFFEF4444), clockRadius, Offset(clockCenterX, clockCenterY))

    // Clock white face
    drawCircle(Color.White, clockRadius * 0.76f, Offset(clockCenterX, clockCenterY))

    // Clock center dot & hands
    drawCircle(Color(0xFF1E1B4B), 1.5.dp.toPx(), Offset(clockCenterX, clockCenterY))
    // Hour hand at 10
    drawLine(
        Color(0xFF1E1B4B),
        Offset(clockCenterX, clockCenterY),
        Offset(clockCenterX - (clockRadius * 0.4f), clockCenterY - (clockRadius * 0.25f)),
        1.8.dp.toPx(),
        StrokeCap.Round
    )
    // Minute hand at 2
    drawLine(
        Color(0xFFEF4444),
        Offset(clockCenterX, clockCenterY),
        Offset(clockCenterX + (clockRadius * 0.45f), clockCenterY - (clockRadius * 0.35f)),
        1.4.dp.toPx(),
        StrokeCap.Round
    )
}

/**
 * Draws the section bell icon for "Important Notice".
 */
private fun DrawScope.drawSectionBellIcon(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.6.dp.toPx()
    val bellPath = Path().apply {
        moveTo(w * 0.2f, h * 0.68f)
        cubicTo(w * 0.2f, h * 0.3f, w * 0.8f, h * 0.3f, w * 0.8f, h * 0.68f)
        lineTo(w * 0.88f, h * 0.74f)
        lineTo(w * 0.12f, h * 0.74f)
        close()
    }
    drawPath(bellPath, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(color, w * 0.08f, Offset(w * 0.5f, h * 0.88f))
    drawLine(color, Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.24f), s, StrokeCap.Round)
}

/**
 * Draws calendar outline icon.
 */
private fun DrawScope.drawCalendarOutlineIcon(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.3.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.08f, h * 0.18f),
        size = Size(w * 0.84f, h * 0.72f),
        cornerRadius = CornerRadius(w * 0.12f),
        style = Stroke(s)
    )
    drawLine(color, Offset(w * 0.08f, h * 0.42f), Offset(w * 0.92f, h * 0.42f), s)
    drawLine(color, Offset(w * 0.32f, h * 0.08f), Offset(w * 0.32f, h * 0.26f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.68f, h * 0.08f), Offset(w * 0.68f, h * 0.26f), s, StrokeCap.Round)
}

/**
 * Draws clock outline icon.
 */
private fun DrawScope.drawClockOutlineIcon(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.3.dp.toPx()
    drawCircle(color, w * 0.42f, Offset(w * 0.5f, h * 0.5f), style = Stroke(s))
    drawLine(color, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.24f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.72f, h * 0.5f), s, StrokeCap.Round)
}

/**
 * Draws search magnifying glass icon.
 */
private fun DrawScope.drawSearchIcon(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.8.dp.toPx()
    drawCircle(color, w * 0.34f, Offset(w * 0.42f, h * 0.42f), style = Stroke(s))
    drawLine(color, Offset(w * 0.66f, h * 0.66f), Offset(w * 0.92f, h * 0.92f), s, StrokeCap.Round)
}

/**
 * Draws chevron right arrow.
 */
private fun DrawScope.drawChevronRight(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.8.dp.toPx()
    val path = Path().apply {
        moveTo(w * 0.35f, h * 0.2f)
        lineTo(w * 0.72f, h * 0.5f)
        lineTo(w * 0.35f, h * 0.8f)
    }
    drawPath(path, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Draws student profile avatar illustrated circle matching the reference image.
 */
private fun DrawScope.drawStudentAvatar() {
    val w = size.width
    val h = size.height

    // Background circle (soft peach/lavender)
    drawCircle(Color(0xFFE0E7FF), w * 0.5f, Offset(w * 0.5f, h * 0.5f))

    // Shirt / shoulders (indigo/purple)
    val shirt = Path().apply {
        moveTo(w * 0.15f, h * 0.95f)
        cubicTo(w * 0.2f, h * 0.7f, w * 0.8f, h * 0.7f, w * 0.85f, h * 0.95f)
        close()
    }
    drawPath(shirt, Color(0xFF6366F1))

    // Face / skin (peach)
    drawCircle(Color(0xFFFED7AA), w * 0.24f, Offset(w * 0.5f, h * 0.46f))

    // Hair (dark navy)
    val hair = Path().apply {
        moveTo(w * 0.26f, h * 0.42f)
        cubicTo(w * 0.24f, h * 0.2f, w * 0.76f, h * 0.2f, w * 0.74f, h * 0.42f)
        cubicTo(w * 0.65f, h * 0.32f, w * 0.35f, h * 0.32f, w * 0.26f, h * 0.42f)
        close()
    }
    drawPath(hair, Color(0xFF1E293B))
}
