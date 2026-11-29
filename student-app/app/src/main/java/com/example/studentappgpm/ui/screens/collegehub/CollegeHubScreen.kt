package com.example.studentappgpm.ui.screens.collegehub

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.data.model.CollegeHubLinkType
import com.example.studentappgpm.data.model.QuickLinkItem
import com.example.studentappgpm.data.model.ScheduleItem
import com.example.studentappgpm.ui.components.GpmBottomNavigation
import com.example.studentappgpm.ui.components.GpmHamburgerButton
import com.example.studentappgpm.ui.components.GpmSearchBar
import com.example.studentappgpm.ui.components.GpmSearchIconButton
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple

/**
 * College Hub Screen for MyGPM Student App.
 *
 * Provides quick access to important college portals and resources.
 * Matches the reference UI design with:
 * - Header with hamburger, globe icon, title, search & profile avatar
 * - Top lavender banner
 * - 6 Quick Link cards
 * - Bottom information card
 * - Standard bottom navigation (8 items, College Hub selected)
 */
@Composable
fun CollegeHubScreen(
    viewModel: CollegeHubViewModel,
    onNavigateToHome: () -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToNotes: () -> Unit = {},
    onNavigateToNotices: () -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToCurriculum: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current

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
                        text = uiState.errorMessage ?: "Failed to load College Hub",
                        color = Color(0xFFEF4444),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            uiState.showTimetable -> {
                // Timetable viewing experience
                Column(modifier = Modifier.fillMaxSize()) {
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
                        item {
                            TimetableHeader(
                                onBackClick = { viewModel.hideTimetable() },
                                onProfileClick = onNavigateToProfile
                            )
                        }
                        item {
                            TimetableBanner()
                        }

                        if (uiState.isTimetableLoading) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = GpmPrimaryPurple,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        } else {
                            item {
                                Text(
                                    text = "Today's Schedule",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1B4B)
                                )
                            }
                            if (uiState.timetableItems.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White)
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No classes scheduled for today",
                                            color = Color(0xFF6E6B87),
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            } else {
                                items(uiState.timetableItems, key = { it.id }, contentType = { "timetableItem" }) { item ->
                                    TimetableItemCard(scheduleItem = item)
                                }
                            }
                        }
                    }

                    // Bottom Navigation
                    GpmBottomNavigation(
                        currentRoute = "college_hub",
                        onHomeClick = onNavigateToHome,
                        onAttendanceClick = onNavigateToAttendance,
                        onNotesClick = onNavigateToNotes,
                        onNoticesClick = onNavigateToNotices,
                        onCollegeHubClick = { viewModel.hideTimetable() },
                        onCurriculumClick = onNavigateToCurriculum,
                    )
                }
            }
            uiState.collegeHubData != null -> {
                val data = uiState.collegeHubData!!
                val displayLinks = if (uiState.isSearchActive && uiState.searchQuery.isNotBlank()) {
                    uiState.filteredQuickLinks
                } else {
                    data.quickLinks
                }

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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Header
                        item {
                            CollegeHubHeader(
                                isSearchActive = uiState.isSearchActive,
                                searchQuery = uiState.searchQuery,
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onToggleSearch = { viewModel.toggleSearch() },
                                onMenuClick = onMenuClick,
                                onProfileClick = onNavigateToProfile
                            )
                        }

                        // 2. Top Banner
                        if (!uiState.isSearchActive) {
                            item {
                                CollegeHubBanner(bannerText = data.bannerText)
                            }
                        }

                        // 3. Quick Links Section Header
                        item {
                            if (uiState.isSearchActive && uiState.searchQuery.isNotBlank()) {
                                Text(
                                    text = "Search Results (${displayLinks.size})",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1B4B),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            } else {
                                Text(
                                    text = "Quick Links",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1B4B),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        // 4. Quick Link Cards
                        if (displayLinks.isEmpty() && uiState.isSearchActive) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White)
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(text = "🔍", fontSize = 28.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "No links found",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF1E1B4B)
                                        )
                                        Text(
                                            text = "Try a different search term",
                                            fontSize = 12.sp,
                                            color = Color(0xFF6E6B87)
                                        )
                                    }
                                }
                            }
                        } else {
                            items(displayLinks, key = { it.id }, contentType = { "quickLink" }) { link ->
                                QuickLinkCard(
                                    quickLink = link,
                                    onClick = {
                                        when (link.linkType) {
                                            CollegeHubLinkType.TIMETABLE -> {
                                                viewModel.showTimetable()
                                            }
                                            else -> {
                                                link.url?.let { url ->
                                                    uriHandler.openUri(url)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        // 5. Bottom Information Card
                        if (!uiState.isSearchActive) {
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                CollegeHubInfoCard(
                                    title = data.infoCardTitle,
                                    subtitle = data.infoCardSubtitle
                                )
                            }
                        }
                    }

                    // Bottom Navigation Bar — fixed below content
                    GpmBottomNavigation(
                        currentRoute = "college_hub",
                        onHomeClick = onNavigateToHome,
                        onAttendanceClick = onNavigateToAttendance,
                        onNotesClick = onNavigateToNotes,
                        onNoticesClick = onNavigateToNotices,
                        onCollegeHubClick = { /* Already on College Hub */ },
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
private fun CollegeHubHeader(
    isSearchActive: Boolean,
    searchQuery: String,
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

            // Globe Icon + Title & Subtitle
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Blue Globe Icon
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFFE0E7FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(16.dp)) {
                            drawGlobeIcon(Color(0xFF5C4FE5))
                        }
                    }
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "College Hub",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1B4B),
                        letterSpacing = (-0.3).sp
                    )
                }
                Text(
                    text = "Important links, one tap away.",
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

            // Profile Avatar with green indicator
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center)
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
                // Green online indicator
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .offset(x = (-1).dp, y = (-1).dp)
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
            onClearQuery = { onSearchQueryChange("") },
            placeholderText = "Search quick links..."
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  2. TOP BANNER
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CollegeHubBanner(bannerText: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFE8E4F8),
                        Color(0xFFDDD7F4),
                        Color(0xFFD5CFF0)
                    )
                )
            )
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Banner Text
            Text(
                text = bannerText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B),
                lineHeight = 26.sp,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Decorative icons row (globe, grad cap, calendar)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Globe icon circle
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawGlobeIcon(Color(0xFF5C4FE5))
                    }
                }
                // Graduation cap icon circle
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawGradCapIconColored(Color(0xFFF59E0B))
                    }
                }
                // Calendar icon circle
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawCalendarIconColored(Color(0xFFEF4444))
                    }
                }
            }
        }

        // Decorative dots pattern (subtle)
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(120.dp, 80.dp)
                .offset(x = 10.dp, y = (-5).dp)
        ) {
            val dotColor = Color(0xFF9B8FD8).copy(alpha = 0.25f)
            val dotRadius = 2.dp.toPx()
            val spacingX = 10.dp.toPx()
            val spacingY = 10.dp.toPx()
            for (row in 0..7) {
                for (col in 0..11) {
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(
                            x = col * spacingX,
                            y = row * spacingY
                        )
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  3. QUICK LINK CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun QuickLinkCard(
    quickLink: QuickLinkItem,
    onClick: () -> Unit
) {
    val (iconContainerColor, iconDrawer) = getQuickLinkIconConfig(quickLink.linkType)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pastel icon container
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(22.dp)) {
                    iconDrawer(this)
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Title & Subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = quickLink.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E1B4B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = quickLink.subtitle,
                    fontSize = 12.sp,
                    color = Color(0xFF6E6B87),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right-facing chevron
            Canvas(modifier = Modifier.size(16.dp)) {
                drawChevronRight(Color(0xFFB0AEC5))
            }
        }
    }
}

/**
 * Returns the pastel background color and Canvas icon drawing function
 * for a given CollegeHubLinkType.
 */
private fun getQuickLinkIconConfig(
    linkType: CollegeHubLinkType
): Pair<Color, (DrawScope) -> Unit> {
    return when (linkType) {
        CollegeHubLinkType.COLLEGE_WEBSITE -> {
            Color(0xFFE0E7FF) to { scope: DrawScope -> scope.drawGlobeIcon(Color(0xFF5C4FE5)) }
        }
        CollegeHubLinkType.STUDENT_PORTAL -> {
            Color(0xFFDBEAFE) to { scope: DrawScope -> scope.drawPersonBadgeIcon(Color(0xFF3B82F6)) }
        }
        CollegeHubLinkType.EXAMINATION_PORTAL -> {
            Color(0xFFFEF3C7) to { scope: DrawScope -> scope.drawGradCapIconColored(Color(0xFFF59E0B)) }
        }
        CollegeHubLinkType.ACADEMIC_CALENDAR -> {
            Color(0xFFFFE4E6) to { scope: DrawScope -> scope.drawCalendarIconColored(Color(0xFFEF4444)) }
        }
        CollegeHubLinkType.TIMETABLE -> {
            Color(0xFFF3E8FF) to { scope: DrawScope -> scope.drawTimetableIcon(Color(0xFF8B5CF6)) }
        }
        CollegeHubLinkType.INTERNSHIPS_PLACEMENTS -> {
            Color(0xFFFFEDD5) to { scope: DrawScope -> scope.drawBriefcaseIcon(Color(0xFFF97316)) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  4. BOTTOM INFORMATION CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CollegeHubInfoCard(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF1EFFF))
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Shield/check icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF6366F1), Color(0xFF818CF8))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawShieldCheckIcon(Color.White)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color(0xFF6E6B87),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  5. TIMETABLE VIEW
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TimetableHeader(
    onBackClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Back arrow
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onBackClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val s = 2.dp.toPx()
                val w = size.width; val h = size.height
                drawLine(Color(0xFF1E1B4B), Offset(w * 0.7f, h * 0.15f), Offset(w * 0.2f, h * 0.5f), s, StrokeCap.Round)
                drawLine(Color(0xFF1E1B4B), Offset(w * 0.2f, h * 0.5f), Offset(w * 0.7f, h * 0.85f), s, StrokeCap.Round)
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFF3E8FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        drawTimetableIcon(Color(0xFF8B5CF6))
                    }
                }
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Timetable",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    letterSpacing = (-0.3).sp
                )
            }
            Text(
                text = "View your class timetable",
                fontSize = 11.sp,
                color = Color(0xFF6E6B87),
                fontWeight = FontWeight.Normal
            )
        }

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
            Text(text = "🧑‍🎓", fontSize = 16.sp)
        }
    }
}

@Composable
private fun TimetableBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFF3E8FF),
                        Color(0xFFEDE5FB)
                    )
                )
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Your schedule at\na glance!",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    lineHeight = 22.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawTimetableIcon(Color(0xFF8B5CF6))
                }
            }
        }
    }
}

@Composable
private fun TimetableItemCard(scheduleItem: ScheduleItem) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Color dot
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(scheduleItem.dotColorHex))
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Time
            Text(
                text = scheduleItem.time,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1E1B4B),
                modifier = Modifier.width(72.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Subject name
            Text(
                text = scheduleItem.subjectName.replace("\n", " "),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1E1B4B),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Location
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFF1EFFF))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = scheduleItem.location,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = GpmPrimaryPurple
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  CANVAS ICON DRAWING FUNCTIONS
//  Clean pastel icons for College Hub quick links.
// ─────────────────────────────────────────────────────────────────────────────

/** Globe icon — used for College Website and header */
private fun DrawScope.drawGlobeIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    // Outer circle
    drawCircle(color, w * 0.42f, Offset(w * 0.5f, h * 0.5f), style = Stroke(s))
    // Horizontal line
    drawLine(color, Offset(w * 0.08f, h * 0.5f), Offset(w * 0.92f, h * 0.5f), s)
    // Vertical ellipse
    drawOval(
        color,
        topLeft = Offset(w * 0.28f, h * 0.08f),
        size = Size(w * 0.44f, h * 0.84f),
        style = Stroke(s)
    )
    // Top arc
    drawLine(color, Offset(w * 0.15f, h * 0.3f), Offset(w * 0.85f, h * 0.3f), s * 0.7f)
    // Bottom arc
    drawLine(color, Offset(w * 0.15f, h * 0.7f), Offset(w * 0.85f, h * 0.7f), s * 0.7f)
}

/** Person/User icon — used for Student Portal */
private fun DrawScope.drawPersonBadgeIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    // Head
    drawCircle(color, w * 0.18f, Offset(w * 0.5f, h * 0.3f), style = Stroke(s))
    // Body
    val bodyPath = Path().apply {
        moveTo(w * 0.15f, h * 0.92f)
        cubicTo(w * 0.15f, h * 0.58f, w * 0.85f, h * 0.58f, w * 0.85f, h * 0.92f)
    }
    drawPath(bodyPath, color, style = Stroke(s, cap = StrokeCap.Round))
    // Fill body area with semi-transparent
    drawPath(bodyPath, color.copy(alpha = 0.15f))
}

/** Graduation cap icon — used for Examination Portal */
private fun DrawScope.drawGradCapIconColored(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    val capPath = Path().apply {
        moveTo(w * 0.5f, h * 0.15f)
        lineTo(w * 0.95f, h * 0.38f)
        lineTo(w * 0.5f, h * 0.55f)
        lineTo(w * 0.05f, h * 0.38f)
        close()
    }
    drawPath(capPath, color.copy(alpha = 0.2f))
    drawPath(capPath, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val basePath = Path().apply {
        moveTo(w * 0.25f, h * 0.48f)
        cubicTo(w * 0.25f, h * 0.7f, w * 0.75f, h * 0.7f, w * 0.75f, h * 0.48f)
    }
    drawPath(basePath, color, style = Stroke(s, cap = StrokeCap.Round))
    drawLine(color, Offset(w * 0.82f, h * 0.38f), Offset(w * 0.88f, h * 0.65f), s, StrokeCap.Round)
    drawCircle(color, w * 0.04f, Offset(w * 0.88f, h * 0.7f))
}

/** Calendar icon — used for Academic Calendar */
private fun DrawScope.drawCalendarIconColored(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawRoundRect(color, Offset(w * 0.1f, h * 0.2f), Size(w * 0.8f, h * 0.7f), CornerRadius(w * 0.1f), style = Stroke(s))
    // Top fill bar
    drawRoundRect(
        color.copy(alpha = 0.15f),
        Offset(w * 0.1f, h * 0.2f),
        Size(w * 0.8f, h * 0.22f),
        CornerRadius(w * 0.1f)
    )
    drawLine(color, Offset(w * 0.1f, h * 0.42f), Offset(w * 0.9f, h * 0.42f), s)
    drawLine(color, Offset(w * 0.32f, h * 0.1f), Offset(w * 0.32f, h * 0.3f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.68f, h * 0.1f), Offset(w * 0.68f, h * 0.3f), s, StrokeCap.Round)
    // Grid dots
    val dotR = 2.dp.toPx()
    drawCircle(color, dotR, Offset(w * 0.3f, h * 0.56f))
    drawCircle(color, dotR, Offset(w * 0.5f, h * 0.56f))
    drawCircle(color, dotR, Offset(w * 0.7f, h * 0.56f))
    drawCircle(color, dotR, Offset(w * 0.3f, h * 0.74f))
    drawCircle(color, dotR, Offset(w * 0.5f, h * 0.74f))
}

/** Timetable/clock-table icon — used for Timetable */
private fun DrawScope.drawTimetableIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    // Table outline
    drawRoundRect(color, Offset(w * 0.08f, h * 0.15f), Size(w * 0.84f, h * 0.72f), CornerRadius(w * 0.08f), style = Stroke(s))
    // Header line
    drawLine(color, Offset(w * 0.08f, h * 0.35f), Offset(w * 0.92f, h * 0.35f), s)
    // Vertical line
    drawLine(color, Offset(w * 0.35f, h * 0.35f), Offset(w * 0.35f, h * 0.87f), s)
    // Row lines
    drawLine(color, Offset(w * 0.08f, h * 0.55f), Offset(w * 0.92f, h * 0.55f), s * 0.7f)
    drawLine(color, Offset(w * 0.08f, h * 0.72f), Offset(w * 0.92f, h * 0.72f), s * 0.7f)
    // Small clock circle at top-right corner
    drawCircle(color.copy(alpha = 0.2f), w * 0.14f, Offset(w * 0.84f, h * 0.2f))
    drawCircle(color, w * 0.14f, Offset(w * 0.84f, h * 0.2f), style = Stroke(s * 0.8f))
    // Clock hands
    drawLine(color, Offset(w * 0.84f, h * 0.2f), Offset(w * 0.84f, h * 0.12f), s * 0.8f, StrokeCap.Round)
    drawLine(color, Offset(w * 0.84f, h * 0.2f), Offset(w * 0.91f, h * 0.2f), s * 0.8f, StrokeCap.Round)
}

/** Briefcase icon — used for Internships and Placements */
private fun DrawScope.drawBriefcaseIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    // Main body
    drawRoundRect(color, Offset(w * 0.08f, h * 0.3f), Size(w * 0.84f, h * 0.58f), CornerRadius(w * 0.08f), style = Stroke(s))
    // Handle
    val handle = Path().apply {
        moveTo(w * 0.32f, h * 0.3f)
        lineTo(w * 0.32f, h * 0.2f)
        cubicTo(w * 0.32f, h * 0.1f, w * 0.68f, h * 0.1f, w * 0.68f, h * 0.2f)
        lineTo(w * 0.68f, h * 0.3f)
    }
    drawPath(handle, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Middle belt
    drawLine(color, Offset(w * 0.08f, h * 0.55f), Offset(w * 0.92f, h * 0.55f), s)
    // Clasp
    drawRoundRect(color, Offset(w * 0.42f, h * 0.48f), Size(w * 0.16f, h * 0.14f), CornerRadius(w * 0.03f), style = Stroke(s))
}

/** Search icon (magnifying glass) */
private fun DrawScope.drawSearchIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    drawCircle(color, w * 0.32f, Offset(w * 0.42f, h * 0.42f), style = Stroke(s))
    drawLine(color, Offset(w * 0.65f, h * 0.65f), Offset(w * 0.92f, h * 0.92f), s, StrokeCap.Round)
}

/** Chevron right arrow */
private fun DrawScope.drawChevronRight(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    drawLine(color, Offset(w * 0.3f, h * 0.2f), Offset(w * 0.7f, h * 0.5f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.7f, h * 0.5f), Offset(w * 0.3f, h * 0.8f), s, StrokeCap.Round)
}

/** Shield with checkmark icon */
private fun DrawScope.drawShieldCheckIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    // Shield outline
    val shield = Path().apply {
        moveTo(w * 0.5f, h * 0.05f)
        lineTo(w * 0.9f, h * 0.2f)
        lineTo(w * 0.9f, h * 0.5f)
        cubicTo(w * 0.9f, h * 0.78f, w * 0.5f, h * 0.95f, w * 0.5f, h * 0.95f)
        cubicTo(w * 0.5f, h * 0.95f, w * 0.1f, h * 0.78f, w * 0.1f, h * 0.5f)
        lineTo(w * 0.1f, h * 0.2f)
        close()
    }
    drawPath(shield, color.copy(alpha = 0.2f))
    drawPath(shield, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Checkmark
    val check = Path().apply {
        moveTo(w * 0.3f, h * 0.5f)
        lineTo(w * 0.45f, h * 0.65f)
        lineTo(w * 0.7f, h * 0.35f)
    }
    drawPath(check, color, style = Stroke(s * 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
