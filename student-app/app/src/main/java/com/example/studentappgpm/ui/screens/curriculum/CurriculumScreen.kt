package com.example.studentappgpm.ui.screens.curriculum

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.data.model.SemesterInfo
import com.example.studentappgpm.data.model.SemesterPastelTheme
import com.example.studentappgpm.ui.components.GpmBottomNavigation
import com.example.studentappgpm.ui.components.GpmHamburgerButton
import com.example.studentappgpm.ui.components.GpmSearchBar
import com.example.studentappgpm.ui.components.GpmSearchIconButton
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple

/**
 * Curriculum Screen for MyGPM Student App.
 *
 * Exact visual reproduction of the authoritative reference design:
 * - Header with hamburger, "Curriculum" title, "IT – Information Technology", search, avatar
 * - Diploma banner with graduation-cap icon, programme name, books illustration
 * - 6 functional semester tabs (Sem 1 – Sem 6) with scroll sync
 * - 6 semester cards with pastel number containers, subject previews, chevrons
 * - Fixed 8-item bottom navigation with Curriculum active
 *
 * Architecture: CurriculumScreen ← CurriculumViewModel ← CurriculumRepository
 * Mock data is temporary; replace MockCurriculumRepository with GET /curriculum.
 */
@Composable
fun CurriculumScreen(
    viewModel: CurriculumViewModel,
    onNavigateToHome: () -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToNotes: () -> Unit = {},
    onNavigateToNotices: () -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToCollegeHub: () -> Unit = {},
    onNavigateToCurriculum: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSemesterDetail: (semesterNumber: Int) -> Unit = {},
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
                        text = uiState.errorMessage ?: "Failed to load curriculum",
                        color = Color(0xFFEF4444),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                // ── LazyColumn scroll state ─────────────────────────────
                val listState = rememberLazyListState()

                // Reset scroll position to top when semester filter tab changes
                LaunchedEffect(uiState.selectedSemesterIndex) {
                    listState.scrollToItem(0)
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Scrollable content area
                    LazyColumn(
                        state = listState,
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
                            CurriculumHeader(
                                branchCode = uiState.curriculum?.branchCode ?: "IT",
                                branchName = uiState.curriculum?.branch ?: "Information Technology",
                                isSearchActive = uiState.isSearchActive,
                                searchQuery = uiState.searchQuery,
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onToggleSearch = { viewModel.toggleSearch() },
                                onClearSearch = { viewModel.clearSearch() },
                                onMenuClick = onMenuClick,
                                onProfileClick = onNavigateToProfile
                            )
                        }

                        // 2. Diploma Banner
                        item {
                            CurriculumBanner(
                                programName = uiState.curriculum?.programName ?: "Diploma in Information Technology",
                                totalSemesters = uiState.curriculum?.totalSemesters ?: 6
                            )
                        }

                        // 3. Semester Tabs
                        item {
                            SemesterTabSelector(
                                totalSemesters = uiState.curriculum?.totalSemesters ?: 6,
                                selectedIndex = uiState.selectedSemesterIndex,
                                onSelect = { index -> viewModel.selectSemester(index) }
                            )
                        }

                        // 4. Semester Cards
                        if (uiState.displayedSemesters.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(text = "🎓", fontSize = 36.sp)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "No matching subjects found.",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = uiState.displayedSemesters,
                                key = { _, semester -> semester.semesterNumber }
                            ) { _, semester ->
                                SemesterCard(
                                    semester = semester,
                                    onClick = {
                                        onNavigateToSemesterDetail(semester.semesterNumber)
                                    }
                                )
                            }
                        }
                    }

                    // Fixed Bottom Navigation Bar
                    GpmBottomNavigation(
                        currentRoute = "curriculum",
                        onHomeClick = onNavigateToHome,
                        onAttendanceClick = onNavigateToAttendance,
                        onNotesClick = onNavigateToNotes,
                        onNoticesClick = onNavigateToNotices,
                        onCollegeHubClick = onNavigateToCollegeHub,
                        onCurriculumClick = { /* Already on Curriculum */ },
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  1. HEADER COMPONENT
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CurriculumHeader(
    branchCode: String,
    branchName: String,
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

            // Title & Subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Curriculum",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    letterSpacing = (-0.3).sp
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "$branchCode – $branchName",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Normal,
                    lineHeight = 16.sp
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
            placeholderText = "Search subjects..."
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  2. CURRICULUM BANNER
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CurriculumBanner(
    programName: String,
    totalSemesters: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFEDE9FE),
                        Color(0xFFF3F0FF),
                        Color(0xFFF8F6FF)
                    )
                )
            )
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Graduation cap icon in soft circle
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDDD6FE).copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    drawGraduationCapBanner(Color(0xFF6366F1))
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Center: Programme text
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = programName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$totalSemesters Semesters  •  Complete Curriculum",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Books illustration + decorative text
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    drawBooksIllustration()
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Learn\nGrow\nSucceed",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic,
                    color = Color(0xFF8B5CF6).copy(alpha = 0.7f),
                    lineHeight = 10.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  3. SEMESTER TAB SELECTOR
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SemesterTabSelector(
    totalSemesters: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val tabs = remember(totalSemesters) {
        listOf("All") + (1..totalSemesters).map { "Sem $it" }
    }

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 0.dp)
    ) {
        itemsIndexed(tabs) { index, label ->
            val isSelected = index == selectedIndex
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (isSelected) GpmPrimaryPurple else Color(0xFFF1F5F9)
                    )
                    .border(
                        width = if (isSelected) 0.dp else 1.dp,
                        color = if (isSelected) Color.Transparent else Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(index) }
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else Color(0xFF64748B)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  4. SEMESTER CARD COMPONENT
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SemesterCard(
    semester: SemesterInfo,
    onClick: () -> Unit
) {
    val theme = getSemesterPastelTheme(semester.semesterNumber)
    val (bgColor, textColor) = getSemesterPastelColors(theme)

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
            .border(1.dp, Color(0xFFE8E5F5), RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Left: Pastel semester number container
            Box(
                modifier = Modifier
                    .size(width = 54.dp, height = 62.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Sem",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor,
                        letterSpacing = 0.2.sp
                    )
                    Text(
                        text = "${semester.semesterNumber}",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        lineHeight = 28.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Middle: Semester info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Top
            ) {
                // Semester Title
                Text(
                    text = semester.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                // Subject count + Credits
                Text(
                    text = "${semester.totalSubjects} Subjects  •  ${semester.totalCredits} Credits",
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Subject preview — first 3 subjects with "• ..."
                val subjectPreview = buildSubjectPreview(semester.subjects.map { it.name })
                Text(
                    text = subjectPreview,
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Chevron Arrow
            Canvas(
                modifier = Modifier
                    .size(14.dp)
                    .align(Alignment.CenterVertically)
            ) {
                drawChevronRight(Color(0xFF94A3B8))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  5. HELPER FUNCTIONS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Build "Subject A  •  Subject B  •  Subject C  •  ..." preview string.
 */
private fun buildSubjectPreview(subjectNames: List<String>, maxPreview: Int = 3): String {
    if (subjectNames.isEmpty()) return ""
    val preview = subjectNames.take(maxPreview).joinToString("  •  ")
    return if (subjectNames.size > maxPreview) "$preview  •  ..." else preview
}

/**
 * Map semester number (1-based) to its pastel theme.
 */
private fun getSemesterPastelTheme(semesterNumber: Int): SemesterPastelTheme {
    return when (semesterNumber) {
        1 -> SemesterPastelTheme.LAVENDER
        2 -> SemesterPastelTheme.GREEN
        3 -> SemesterPastelTheme.MINT
        4 -> SemesterPastelTheme.PINK
        5 -> SemesterPastelTheme.PEACH
        6 -> SemesterPastelTheme.CORAL
        else -> SemesterPastelTheme.LAVENDER
    }
}

/**
 * Get background color and text/icon color for a pastel theme.
 */
private fun getSemesterPastelColors(theme: SemesterPastelTheme): Pair<Color, Color> {
    return when (theme) {
        SemesterPastelTheme.LAVENDER -> Color(0xFFEDE9FE) to Color(0xFF7C3AED)
        SemesterPastelTheme.GREEN -> Color(0xFFD1FAE5) to Color(0xFF059669)
        SemesterPastelTheme.MINT -> Color(0xFFCCFBF1) to Color(0xFF0D9488)
        SemesterPastelTheme.PINK -> Color(0xFFFFE4E6) to Color(0xFFE11D48)
        SemesterPastelTheme.PEACH -> Color(0xFFFED7AA) to Color(0xFFEA580C)
        SemesterPastelTheme.CORAL -> Color(0xFFFECACA) to Color(0xFFDC2626)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  6. CANVAS DRAWING HELPERS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Search magnifying glass icon.
 */
private fun DrawScope.drawSearchIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    drawCircle(color, w * 0.34f, Offset(w * 0.42f, h * 0.42f), style = Stroke(s))
    drawLine(color, Offset(w * 0.66f, h * 0.66f), Offset(w * 0.92f, h * 0.92f), s, StrokeCap.Round)
}

/**
 * Chevron right arrow.
 */
private fun DrawScope.drawChevronRight(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    val path = Path().apply {
        moveTo(w * 0.35f, h * 0.2f)
        lineTo(w * 0.72f, h * 0.5f)
        lineTo(w * 0.35f, h * 0.8f)
    }
    drawPath(path, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Graduation cap icon for the banner circle.
 */
private fun DrawScope.drawGraduationCapBanner(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()

    // Cap top (diamond shape)
    val cap = Path().apply {
        moveTo(w * 0.5f, h * 0.15f)
        lineTo(w * 0.95f, h * 0.4f)
        lineTo(w * 0.5f, h * 0.58f)
        lineTo(w * 0.05f, h * 0.4f)
        close()
    }
    drawPath(cap, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Brim bottom (curved band)
    val brim = Path().apply {
        moveTo(w * 0.22f, h * 0.48f)
        lineTo(w * 0.22f, h * 0.65f)
        cubicTo(w * 0.22f, h * 0.78f, w * 0.78f, h * 0.78f, w * 0.78f, h * 0.65f)
        lineTo(w * 0.78f, h * 0.48f)
    }
    drawPath(brim, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Tassel line from right
    drawLine(color, Offset(w * 0.88f, h * 0.4f), Offset(w * 0.88f, h * 0.72f), s, StrokeCap.Round)
    // Tassel ball
    drawCircle(color, w * 0.04f, Offset(w * 0.88f, h * 0.76f))
}

/**
 * Books illustration for the banner right side.
 */
private fun DrawScope.drawBooksIllustration() {
    val w = size.width; val h = size.height
    val s = 1.4.dp.toPx()

    // Book 1 (bottom, blue)
    drawRoundRect(
        color = Color(0xFF6366F1),
        topLeft = Offset(w * 0.05f, h * 0.55f),
        size = Size(w * 0.9f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f),
        style = Stroke(s)
    )
    drawRoundRect(
        color = Color(0xFF6366F1).copy(alpha = 0.15f),
        topLeft = Offset(w * 0.05f, h * 0.55f),
        size = Size(w * 0.9f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f)
    )

    // Book 2 (middle, green)
    drawRoundRect(
        color = Color(0xFF10B981),
        topLeft = Offset(w * 0.1f, h * 0.36f),
        size = Size(w * 0.8f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f),
        style = Stroke(s)
    )
    drawRoundRect(
        color = Color(0xFF10B981).copy(alpha = 0.15f),
        topLeft = Offset(w * 0.1f, h * 0.36f),
        size = Size(w * 0.8f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f)
    )

    // Book 3 (top, orange/amber)
    drawRoundRect(
        color = Color(0xFFF59E0B),
        topLeft = Offset(w * 0.15f, h * 0.17f),
        size = Size(w * 0.7f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f),
        style = Stroke(s)
    )
    drawRoundRect(
        color = Color(0xFFF59E0B).copy(alpha = 0.15f),
        topLeft = Offset(w * 0.15f, h * 0.17f),
        size = Size(w * 0.7f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f)
    )

    // Spine lines on books
    drawLine(Color(0xFF6366F1), Offset(w * 0.15f, h * 0.55f), Offset(w * 0.15f, h * 0.73f), s * 0.8f)
    drawLine(Color(0xFF10B981), Offset(w * 0.2f, h * 0.36f), Offset(w * 0.2f, h * 0.54f), s * 0.8f)
    drawLine(Color(0xFFF59E0B), Offset(w * 0.25f, h * 0.17f), Offset(w * 0.25f, h * 0.35f), s * 0.8f)
}

/**
 * Student profile avatar illustration matching the existing MyGPM avatar.
 */
private fun DrawScope.drawStudentAvatar() {
    val w = size.width; val h = size.height

    // Background circle
    drawCircle(Color(0xFFE0E7FF), w * 0.5f, Offset(w * 0.5f, h * 0.5f))

    // Shirt / shoulders
    val shirt = Path().apply {
        moveTo(w * 0.15f, h * 0.95f)
        cubicTo(w * 0.2f, h * 0.7f, w * 0.8f, h * 0.7f, w * 0.85f, h * 0.95f)
        close()
    }
    drawPath(shirt, Color(0xFF6366F1))

    // Face / skin
    drawCircle(Color(0xFFFED7AA), w * 0.24f, Offset(w * 0.5f, h * 0.46f))

    // Hair
    val hair = Path().apply {
        moveTo(w * 0.26f, h * 0.42f)
        cubicTo(w * 0.24f, h * 0.2f, w * 0.76f, h * 0.2f, w * 0.74f, h * 0.42f)
        cubicTo(w * 0.65f, h * 0.32f, w * 0.35f, h * 0.32f, w * 0.26f, h * 0.42f)
        close()
    }
    drawPath(hair, Color(0xFF1E293B))
}
