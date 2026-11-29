package com.example.studentappgpm.ui.screens.dashboard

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.studentapp2.data.model.StudentProfileSetup
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.data.model.AttendanceSummary
import com.example.studentappgpm.data.model.NoticeSummary
import com.example.studentappgpm.data.model.ScheduleItem
import com.example.studentappgpm.data.model.StudentHeaderInfo
import com.example.studentappgpm.data.model.SubjectAttendanceItem
import com.example.studentappgpm.ui.components.GpmBottomNavigation
import com.example.studentappgpm.ui.components.GpmHamburgerButton
import com.example.studentappgpm.ui.components.GpmSearchBar
import com.example.studentappgpm.ui.components.GpmSearchIconButton
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple

/**
 * Home / Dashboard Screen for MyGPM Student App.
 *
 * Layout structure: Scaffold-like with a scrollable LazyColumn above a
 * fixed-position bottom navigation bar. The LazyColumn bottom padding
 * ensures all content clears the navigation bar.
 */
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToNotes: () -> Unit = {},
    onNavigateToNotices: () -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToCollegeHub: () -> Unit = {},
    onNavigateToSchedule: () -> Unit = onNavigateToCollegeHub,
    onNavigateToCurriculum: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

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
                        text = uiState.errorMessage ?: "Failed to load dashboard",
                        color = Color(0xFFEF4444),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            uiState.dashboardData != null -> {
                val data = uiState.dashboardData!!

                Column(modifier = Modifier.fillMaxSize()) {
                    // Main scrollable content — takes remaining space above bottom nav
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
                        // 1. Top Header (with search icon)
                        item {
                            DashboardHeader(
                                headerInfo = data.headerInfo,
                                isSearchActive = uiState.isSearchActive,
                                onMenuClick = onMenuClick,
                                onSearchClick = { viewModel.toggleSearch() },
                                onProfileClick = onNavigateToProfile
                            )
                        }

                        // 1b. Search Bar (below header)
                        item {
                            GpmSearchBar(
                                isVisible = uiState.isSearchActive,
                                query = uiState.searchQuery,
                                onQueryChange = { viewModel.updateSearchQuery(it) },
                                onClearQuery = { viewModel.clearSearch() },
                                placeholderText = "Search notes, notices, assignments..."
                            )
                        }

                        // Content: either search results or normal dashboard
                        if (uiState.isSearchActive && uiState.searchQuery.isNotBlank()) {
                            // Global Search Results
                            item {
                                Text(
                                    text = "Search Results (${uiState.globalSearchResults.size})",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1B4B)
                                )
                            }

                            if (uiState.globalSearchResults.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(text = "🔍", fontSize = 36.sp)
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "No results found",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1E1B4B)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Try searching with a different term",
                                                fontSize = 11.sp,
                                                color = Color(0xFF6E6B87),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(uiState.globalSearchResults, key = { it.id }, contentType = { "searchResult" }) { result ->
                                    GlobalSearchResultCard(result = result)
                                }
                            }
                        } else {
                            // Normal Dashboard Content

                            // 2. Today's Schedule Card
                            item {
                                ScheduleSection(
                                    scheduleList = data.todaySchedule,
                                    onViewAllClick = onNavigateToSchedule
                                )
                            }

                            // 3. Overall Attendance Card
                            item {
                                OverallAttendanceCard(
                                    attendance = data.overallAttendance,
                                    onClick = onNavigateToAttendance
                                )
                            }

                            // 4. Quick Access Section
                            item {
                                QuickAccessSection(
                                    noticesBadgeCount = data.quickAccessBadge.noticesUnreadCount,
                                    onNotesClick = onNavigateToNotes,
                                    onCurriculumClick = onNavigateToCurriculum,
                                    onNoticesClick = onNavigateToNotices
                                )
                            }

                            // 5. Newly Uploaded Notice Card
                            item {
                                NewlyUploadedNoticeCard(
                                    notice = data.latestNotice,
                                    onClick = onNavigateToNotices
                                )
                            }

                            // 6. Subject Attendance Card
                            item {
                                SubjectAttendanceCard(
                                    subjects = data.subjectAttendanceList,
                                    onViewAllClick = onNavigateToAttendance
                                )
                            }
                        }
                    }

                    // 7. Bottom Navigation Bar — fixed below content (shared component)
                    GpmBottomNavigation(
                        currentRoute = "home",
                        onHomeClick = { /* Already on Home */ },
                        onAttendanceClick = onNavigateToAttendance,
                        onNotesClick = onNavigateToNotes,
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
private fun DashboardHeader(
    headerInfo: StudentHeaderInfo,
    isSearchActive: Boolean,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Hamburger Menu Icon
        GpmHamburgerButton(onClick = onMenuClick)

        Spacer(modifier = Modifier.width(10.dp))

        // Greeting & Subtitle
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headerInfo.greeting,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B),
                letterSpacing = (-0.3).sp
            )
            Text(
                text = headerInfo.subtitle,
                fontSize = 11.sp,
                color = Color(0xFF6E6B87),
                fontWeight = FontWeight.Normal
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Search Icon Button (consistent shared component)
        GpmSearchIconButton(
            isActive = isSearchActive,
            onClick = onSearchClick
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Student Profile Avatar
        Box(
            modifier = Modifier
                .size(40.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onProfileClick
                )
        ) {
            // Circular avatar with a gradient background
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))
                        )
                    )
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Simple monochrome person silhouette drawn with Canvas
                Canvas(modifier = Modifier.size(20.dp)) {
                    val cx = size.width / 2f
                    // Head
                    drawCircle(
                        color = Color.White,
                        radius = size.width * 0.2f,
                        center = Offset(cx, size.height * 0.3f)
                    )
                    // Body arc
                    val bodyPath = Path().apply {
                        moveTo(cx - size.width * 0.38f, size.height * 0.95f)
                        cubicTo(
                            cx - size.width * 0.35f, size.height * 0.55f,
                            cx + size.width * 0.35f, size.height * 0.55f,
                            cx + size.width * 0.38f, size.height * 0.95f
                        )
                    }
                    drawPath(bodyPath, color = Color.White)
                }
            }

            // Green online indicator dot
            if (headerInfo.isOnline) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  GLOBAL SEARCH RESULT CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GlobalSearchResultCard(result: GlobalSearchResult) {
    val (badgeBg, badgeColor) = when (result.contentType) {
        GlobalSearchContentType.NOTES -> Color(0xFFEDE9FE) to Color(0xFF6D28D9)
        GlobalSearchContentType.NOTICE -> Color(0xFFFFE4E6) to Color(0xFFEF4444)
        GlobalSearchContentType.ASSIGNMENT -> Color(0xFFDCFCE7) to Color(0xFF16A34A)
        GlobalSearchContentType.CURRICULUM -> Color(0xFFE0F2FE) to Color(0xFF0284C7)
        GlobalSearchContentType.COLLEGE_HUB -> Color(0xFFFFF7ED) to Color(0xFFEA580C)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFF1EFF8), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Content type badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = result.contentType.label,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        letterSpacing = 0.4.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                // Title
                Text(
                    text = result.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                // Subtitle
                Text(
                    text = result.subtitle,
                    fontSize = 11.sp,
                    color = Color(0xFF6E6B87),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
//  2. TODAY'S SCHEDULE
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ScheduleSection(
    scheduleList: List<ScheduleItem>,
    onViewAllClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF6A5CE6), Color(0xFF5B4BD8))
                )
            )
            .padding(14.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Calendar icon drawn with Canvas — monochrome
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "📅", fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Today's Schedule",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.22f))
                    .clickable(onClick = onViewAllClick)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "View all →",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Horizontally scrollable schedule cards
        // Use negative horizontal padding to let cards extend to edges of the purple container
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = 0.dp, end = 8.dp)
        ) {
            items(scheduleList, key = { it.id }, contentType = { "scheduleItem" }) { item ->
                ScheduleCard(item = item)
            }
        }
    }
}

@Composable
private fun ScheduleCard(item: ScheduleItem) {
    Box(
        modifier = Modifier
            .width(120.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(item.dotColorHex))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = item.time,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.subjectName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B),
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.location,
                fontSize = 11.sp,
                color = Color(0xFF64748B)
            )
        }
    }
}

/**
 * Shown in place of a card whose data could not be loaded.
 *
 * Deliberately says nothing about the underlying value. An earlier build substituted a
 * 100% attendance figure and an invented welcome notice here, which read as real data
 * to the student.
 */
@Composable
private fun UnavailableCard(
    title: String,
    message: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E1B4B)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = message,
            fontSize = 11.sp,
            color = Color(0xFF64748B),
            lineHeight = 15.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  3. OVERALL ATTENDANCE
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun OverallAttendanceCard(
    attendance: AttendanceSummary?,
    onClick: () -> Unit
) {
    if (attendance == null) {
        UnavailableCard(
            title = "Attendance",
            message = "We couldn't load your attendance just now. Tap to try again.",
            onClick = onClick
        )
        return
    }
    val pct = attendance.percentage
    val (cardBg, cardBorder, iconBg, primaryColor, darkText, trackColor) = when {
        pct >= 85 -> AttendancePalette(
            cardBg = Color(0xFFE8F7F0),
            cardBorder = Color(0xFFD4EFE2),
            iconBg = Color(0xFFD2F0E1),
            primaryColor = Color(0xFF059669),
            darkText = Color(0xFF065F46),
            trackColor = Color(0xFFBCE7D3)
        )
        pct >= 75 -> AttendancePalette(
            cardBg = Color(0xFFF0F9FF),
            cardBorder = Color(0xFFBAE6FD),
            iconBg = Color(0xFFE0F2FE),
            primaryColor = Color(0xFF0284C7),
            darkText = Color(0xFF0369A1),
            trackColor = Color(0xFFBAE6FD)
        )
        pct >= 60 -> AttendancePalette(
            cardBg = Color(0xFFFFFBEB),
            cardBorder = Color(0xFFFDE68A),
            iconBg = Color(0xFFFEF3C7),
            primaryColor = Color(0xFFD97706),
            darkText = Color(0xFF92400E),
            trackColor = Color(0xFFFDE68A)
        )
        else -> AttendancePalette(
            cardBg = Color(0xFFFFF1F2),
            cardBorder = Color(0xFFFECDD3),
            iconBg = Color(0xFFFFE4E6),
            primaryColor = Color(0xFFE11D48),
            darkText = Color(0xFF9F1239),
            trackColor = Color(0xFFFECDD3)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left icon badge
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                // Canvas-drawn calendar check icon
                Canvas(modifier = Modifier.size(20.dp)) {
                    val w = size.width
                    val h = size.height
                    val strokePx = 1.8.dp.toPx()
                    val iconColor = primaryColor
                    // Calendar body
                    drawRoundRect(
                        color = iconColor,
                        topLeft = Offset(w * 0.1f, h * 0.2f),
                        size = androidx.compose.ui.geometry.Size(w * 0.8f, h * 0.7f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.1f),
                        style = Stroke(width = strokePx)
                    )
                    // Top header line
                    drawLine(iconColor, Offset(w * 0.1f, h * 0.38f), Offset(w * 0.9f, h * 0.38f), strokePx)
                    // Hooks
                    drawLine(iconColor, Offset(w * 0.32f, h * 0.1f), Offset(w * 0.32f, h * 0.28f), strokePx, StrokeCap.Round)
                    drawLine(iconColor, Offset(w * 0.68f, h * 0.1f), Offset(w * 0.68f, h * 0.28f), strokePx, StrokeCap.Round)
                    // Check mark
                    drawLine(iconColor, Offset(w * 0.3f, h * 0.6f), Offset(w * 0.48f, h * 0.75f), strokePx * 1.2f, StrokeCap.Round)
                    drawLine(iconColor, Offset(w * 0.48f, h * 0.75f), Offset(w * 0.72f, h * 0.5f), strokePx * 1.2f, StrokeCap.Round)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Attendance text
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Overall Attendance",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E293B)
                )
                Text(
                    text = "${attendance.percentage}%",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = darkText
                )
                Text(
                    text = attendance.statusMessage,
                    fontSize = 11.sp,
                    color = Color(0xFF334155)
                )
            }

            // Circular progress ring
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 5.5.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * (attendance.percentage / 100f),
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${attendance.percentage}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = darkText
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = "›",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF94A3B8)
            )
        }
    }
}

private data class AttendancePalette(
    val cardBg: Color,
    val cardBorder: Color,
    val iconBg: Color,
    val primaryColor: Color,
    val darkText: Color,
    val trackColor: Color
)

// ─────────────────────────────────────────────────────────────────────────────
//  4. QUICK ACCESS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun QuickAccessSection(
    noticesBadgeCount: Int,
    onNotesClick: () -> Unit,
    onCurriculumClick: () -> Unit,
    onNoticesClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Quick Access",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E1B4B)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickAccessCard(
                title = "Notes",
                iconEmoji = "📖",
                backgroundColor = Color(0xFFF1EEFD),
                iconBgColor = Color(0xFFE2DCF9),
                modifier = Modifier.weight(1f),
                onClick = onNotesClick
            )
            QuickAccessCard(
                title = "Curriculum",
                iconEmoji = "🎓",
                backgroundColor = Color(0xFFFDF0F5),
                iconBgColor = Color(0xFFFBDCE7),
                modifier = Modifier.weight(1f),
                onClick = onCurriculumClick
            )
            QuickAccessCard(
                title = "Notices",
                iconEmoji = "🔔",
                backgroundColor = Color(0xFFEEF5FD),
                iconBgColor = Color(0xFFDCEBFA),
                badgeCount = noticesBadgeCount,
                modifier = Modifier.weight(1f),
                onClick = onNoticesClick
            )
        }
    }
}

@Composable
private fun QuickAccessCard(
    title: String,
    iconEmoji: String,
    backgroundColor: Color,
    iconBgColor: Color,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column {
            Box(modifier = Modifier.size(36.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = iconEmoji, fontSize = 17.sp)
                }
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0xFFF43F5E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeCount.toString(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "›",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  5. NEWLY UPLOADED NOTICE
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NewlyUploadedNoticeCard(
    notice: NoticeSummary?,
    onClick: () -> Unit
) {
    if (notice == null) {
        UnavailableCard(
            title = "Notice",
            message = "No notice to show right now.",
            onClick = onClick
        )
        return
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFF7ED))
            .border(1.dp, Color(0xFFFED7AA).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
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
                    .clip(CircleShape)
                    .background(Color(0xFFFEE8D6)),
                contentAlignment = Alignment.Center
            ) {
                // Bell icon drawn with Canvas
                Canvas(modifier = Modifier.size(18.dp)) {
                    val w = size.width
                    val h = size.height
                    val stroke = 1.6.dp.toPx()
                    val bellColor = Color(0xFFD97706)
                    // Bell body
                    val bellPath = Path().apply {
                        moveTo(w * 0.2f, h * 0.6f)
                        cubicTo(w * 0.2f, h * 0.2f, w * 0.8f, h * 0.2f, w * 0.8f, h * 0.6f)
                        lineTo(w * 0.9f, h * 0.72f)
                        lineTo(w * 0.1f, h * 0.72f)
                        close()
                    }
                    drawPath(bellPath, bellColor)
                    // Clapper
                    drawCircle(bellColor, w * 0.06f, Offset(w * 0.5f, h * 0.85f))
                    // Top knob
                    drawCircle(bellColor, w * 0.05f, Offset(w * 0.5f, h * 0.15f))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Newly Uploaded Notice",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB45309)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = notice.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Small calendar icon
                    Canvas(modifier = Modifier.size(12.dp)) {
                        val w = size.width; val h = size.height
                        val s = 1.2.dp.toPx()
                        val c = Color(0xFF78716C)
                        drawRoundRect(c, Offset(0f, h * 0.15f), androidx.compose.ui.geometry.Size(w, h * 0.85f), androidx.compose.ui.geometry.CornerRadius(w * 0.15f), style = Stroke(s))
                        drawLine(c, Offset(0f, h * 0.38f), Offset(w, h * 0.38f), s)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = notice.updatedDate,
                        fontSize = 11.sp,
                        color = Color(0xFF78716C)
                    )
                }
            }
            Text(
                text = "›",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF94A3B8)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  6. SUBJECT ATTENDANCE
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SubjectAttendanceCard(
    subjects: List<SubjectAttendanceItem>,
    onViewAllClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFF1EFF8), RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Subject Attendance",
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
            Spacer(modifier = Modifier.height(14.dp))
            subjects.forEachIndexed { index, item ->
                SubjectAttendanceRow(item = item, onClick = onViewAllClick)
                if (index < subjects.size - 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SubjectAttendanceRow(
    item: SubjectAttendanceItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.subjectName,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1E1B4B)
            )
            Text(
                text = "${item.percentage}%",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(item.progressColorHex)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(item.progressColorHex).copy(alpha = 0.15f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (item.percentage / 100f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(item.progressColorHex))
            )
        }
    }
}

// Bottom navigation is now provided by the shared GpmBottomNavigation component
// in com.example.studentappgpm.ui.components.GpmBottomNavigation


