package com.example.studentappgpm.ui.screens.assignments

import android.content.Intent
import android.net.Uri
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
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.studentappgpm.data.model.AssignmentItem
import com.example.studentappgpm.data.model.AssignmentSubjectIcon
import com.example.studentappgpm.ui.components.GpmBottomNavigation
import com.example.studentappgpm.ui.components.GpmHamburgerButton
import com.example.studentappgpm.ui.components.GpmSearchBar
import com.example.studentappgpm.ui.components.GpmSearchIconButton
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple

/**
 * Assignments Screen for MyGPM Student App.
 *
 * Exact visual reproduction of the authoritative reference design:
 * - Header with hamburger, "Assignments" title, subtitle, search icon, student avatar
 * - NO filter tabs (All / Completed / Pending / Overdue)
 * - NO status badges
 * - Assignment cards with pastel subject icons, description, assignment name, chevron
 * - Functional search via top-right icon
 * - Fixed 8-item bottom navigation with Assignments active
 * - Assignment detail bottom sheet on card tap
 */
@Composable
fun AssignmentsScreen(
    viewModel: AssignmentsViewModel,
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

    // Dismiss detail on back press if open
    BackHandler(enabled = uiState.selectedAssignment != null) {
        viewModel.dismissAssignmentDetail()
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
                        text = uiState.errorMessage ?: "Failed to load assignments",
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
                            AssignmentsHeader(
                                isSearchActive = uiState.isSearchActive,
                                searchQuery = uiState.searchQuery,
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onToggleSearch = { viewModel.toggleSearch() },
                                onClearSearch = { viewModel.clearSearch() },
                                onMenuClick = onMenuClick,
                                onProfileClick = onNavigateToProfile
                            )
                        }

                        // 2. Assignment Cards (no filter tabs, cards start directly)
                        if (uiState.displayedAssignments.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(text = "📋", fontSize = 36.sp)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "No assignments found.",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }
                        } else {
                            items(uiState.displayedAssignments, key = { it.id }, contentType = { "assignment" }) { assignment ->
                                AssignmentCard(
                                    assignment = assignment,
                                    onClick = { viewModel.selectAssignment(assignment) }
                                )
                            }
                        }
                    }

                    // Fixed Bottom Navigation Bar
                    GpmBottomNavigation(
                        currentRoute = "assignments",
                        onHomeClick = onNavigateToHome,
                        onAttendanceClick = onNavigateToAttendance,
                        onNotesClick = onNavigateToNotes,
                        onNoticesClick = onNavigateToNotices,
                        onCollegeHubClick = onNavigateToCollegeHub,
                        onCurriculumClick = onNavigateToCurriculum,
                    )
                }
            }
        }

        // Assignment Detail Bottom Sheet
        uiState.selectedAssignment?.let { selectedAssignment ->
            AssignmentDetailBottomSheet(
                assignment = selectedAssignment,
                onDismiss = { viewModel.dismissAssignmentDetail() }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  1. HEADER COMPONENT
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AssignmentsHeader(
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
                    text = "Assignments",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    letterSpacing = (-0.3).sp
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "Keep track of your assignments and  never miss a deadline!",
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
            placeholderText = "Search assignments..."
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  2. ASSIGNMENT CARD COMPONENT
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AssignmentCard(
    assignment: AssignmentItem,
    onClick: () -> Unit
) {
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
            // Left Subject Squircle Icon
            val (iconBg, iconDrawer) = getSubjectIconConfig(assignment.subjectIcon)
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(26.dp)) {
                    iconDrawer(this)
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Middle Info Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Top
            ) {
                // Subject Name
                Text(
                    text = assignment.subjectName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                // Description
                Text(
                    text = assignment.description,
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Assignment Name with Document Icon
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(modifier = Modifier.size(13.dp)) {
                        drawDocumentIcon(Color(0xFF94A3B8))
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = assignment.assignmentName,
                        fontSize = 12.sp,
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right Chevron Arrow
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
//  3. ASSIGNMENT DETAIL BOTTOM SHEET
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignmentDetailBottomSheet(
    assignment: AssignmentItem,
    onDismiss: () -> Unit
) {
    val (iconBg, iconDrawer) = getSubjectIconConfig(assignment.subjectIcon)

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
            // Subject Icon + Subject Name Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        iconDrawer(this)
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = assignment.subjectName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1B4B)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = assignment.assignmentName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = GpmPrimaryPurple
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFE2E8F0))
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Description label
            Text(
                text = "Description",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF94A3B8),
                letterSpacing = 0.3.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = assignment.description,
                fontSize = 14.5.sp,
                color = Color(0xFF334155),
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Due Date Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Canvas(modifier = Modifier.size(16.dp)) {
                    drawCalendarIcon(Color(0xFF64748B))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Due: ${assignment.dueDate}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF334155)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Open in Google Drive Button
            val context = LocalContext.current
            val driveLink = assignment.driveUrl ?: "https://drive.google.com"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GpmPrimaryPurple)
                    .clickable {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(driveLink))
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Open in Google Drive ↗",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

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
//  4. SUBJECT ICON CONFIGURATION
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Returns the pastel background color and canvas drawer lambda for each subject icon type.
 */
private fun getSubjectIconConfig(icon: AssignmentSubjectIcon): Pair<Color, (DrawScope) -> Unit> {
    return when (icon) {
        AssignmentSubjectIcon.CODE -> {
            Color(0xFFEDE9FE) to { scope: DrawScope -> scope.drawCodeIcon() }
        }
        AssignmentSubjectIcon.NETWORK -> {
            Color(0xFFD1FAE5) to { scope: DrawScope -> scope.drawNetworkIcon() }
        }
        AssignmentSubjectIcon.COMPUTER -> {
            Color(0xFFFFE4E6) to { scope: DrawScope -> scope.drawComputerIcon() }
        }
        AssignmentSubjectIcon.CLOUD -> {
            Color(0xFFE0F2FE) to { scope: DrawScope -> scope.drawCloudIcon() }
        }
        AssignmentSubjectIcon.SECURITY -> {
            Color(0xFFFEF3C7) to { scope: DrawScope -> scope.drawSecurityIcon() }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  5. CANVAS DRAWING HELPERS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Code brackets icon </> for Python Programming (purple).
 */
private fun DrawScope.drawCodeIcon() {
    val w = size.width; val h = size.height
    val s = 2.dp.toPx()
    val color = Color(0xFF6366F1)
    // Left bracket <
    val leftBracket = Path().apply {
        moveTo(w * 0.38f, h * 0.2f)
        lineTo(w * 0.12f, h * 0.5f)
        lineTo(w * 0.38f, h * 0.8f)
    }
    drawPath(leftBracket, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Right bracket >
    val rightBracket = Path().apply {
        moveTo(w * 0.62f, h * 0.2f)
        lineTo(w * 0.88f, h * 0.5f)
        lineTo(w * 0.62f, h * 0.8f)
    }
    drawPath(rightBracket, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Forward slash /
    drawLine(color, Offset(w * 0.56f, h * 0.22f), Offset(w * 0.44f, h * 0.78f), s, StrokeCap.Round)
}

/**
 * Network nodes icon for Computer Networks (green).
 */
private fun DrawScope.drawNetworkIcon() {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    val color = Color(0xFF059669)

    // Central node
    val cx = w * 0.5f; val cy = h * 0.5f
    val nodeR = w * 0.08f

    // Top node
    val tx = w * 0.5f; val ty = h * 0.15f
    // Bottom-left node
    val blx = w * 0.2f; val bly = h * 0.8f
    // Bottom-right node
    val brx = w * 0.8f; val bry = h * 0.8f

    // Connecting lines
    drawLine(color, Offset(cx, cy), Offset(tx, ty), s, StrokeCap.Round)
    drawLine(color, Offset(cx, cy), Offset(blx, bly), s, StrokeCap.Round)
    drawLine(color, Offset(cx, cy), Offset(brx, bry), s, StrokeCap.Round)

    // Nodes (filled circles)
    drawCircle(color, nodeR * 1.8f, Offset(cx, cy))
    drawCircle(color, nodeR * 1.4f, Offset(tx, ty))
    drawCircle(color, nodeR * 1.4f, Offset(blx, bly))
    drawCircle(color, nodeR * 1.4f, Offset(brx, bry))
}

/**
 * Monitor/desktop icon for Operating Systems (pink/red).
 */
private fun DrawScope.drawComputerIcon() {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    val color = Color(0xFFE11D48)

    // Monitor body
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.1f, h * 0.12f),
        size = Size(w * 0.8f, h * 0.55f),
        cornerRadius = CornerRadius(w * 0.08f),
        style = Stroke(s)
    )
    // Monitor stand
    drawLine(color, Offset(w * 0.5f, h * 0.67f), Offset(w * 0.5f, h * 0.78f), s, StrokeCap.Round)
    // Monitor base
    drawLine(color, Offset(w * 0.3f, h * 0.82f), Offset(w * 0.7f, h * 0.82f), s * 1.2f, StrokeCap.Round)

    // Screen content line
    drawLine(color, Offset(w * 0.25f, h * 0.35f), Offset(w * 0.55f, h * 0.35f), s * 0.8f, StrokeCap.Round)
    drawLine(color, Offset(w * 0.25f, h * 0.48f), Offset(w * 0.45f, h * 0.48f), s * 0.8f, StrokeCap.Round)
}

/**
 * Cloud icon for Cloud Computing (blue).
 */
private fun DrawScope.drawCloudIcon() {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    val color = Color(0xFF0284C7)

    val cloudPath = Path().apply {
        // Start from bottom left
        moveTo(w * 0.18f, h * 0.65f)
        // Left small hump
        cubicTo(w * 0.05f, h * 0.65f, w * 0.05f, h * 0.38f, w * 0.22f, h * 0.38f)
        // Top left transition to main hump
        cubicTo(w * 0.22f, h * 0.18f, w * 0.5f, h * 0.12f, w * 0.58f, h * 0.28f)
        // Right hump
        cubicTo(w * 0.72f, h * 0.18f, w * 0.95f, h * 0.3f, w * 0.88f, h * 0.52f)
        // Bottom right curve
        cubicTo(w * 0.95f, h * 0.65f, w * 0.85f, h * 0.72f, w * 0.75f, h * 0.72f)
        // Bottom line
        lineTo(w * 0.25f, h * 0.72f)
        // Close back to start
        cubicTo(w * 0.12f, h * 0.72f, w * 0.1f, h * 0.65f, w * 0.18f, h * 0.65f)
        close()
    }
    drawPath(cloudPath, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Shield/checkmark icon for Network Information Security (yellow/gold).
 */
private fun DrawScope.drawSecurityIcon() {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    val color = Color(0xFFD97706)

    // Shield outline
    val shieldPath = Path().apply {
        moveTo(w * 0.5f, h * 0.1f)
        lineTo(w * 0.85f, h * 0.25f)
        lineTo(w * 0.85f, h * 0.55f)
        cubicTo(w * 0.85f, h * 0.75f, w * 0.5f, h * 0.92f, w * 0.5f, h * 0.92f)
        cubicTo(w * 0.5f, h * 0.92f, w * 0.15f, h * 0.75f, w * 0.15f, h * 0.55f)
        lineTo(w * 0.15f, h * 0.25f)
        close()
    }
    drawPath(shieldPath, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Checkmark inside shield
    val checkPath = Path().apply {
        moveTo(w * 0.33f, h * 0.5f)
        lineTo(w * 0.46f, h * 0.63f)
        lineTo(w * 0.67f, h * 0.38f)
    }
    drawPath(checkPath, color, style = Stroke(s * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Small document icon for assignment name row.
 */
private fun DrawScope.drawDocumentIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.3.dp.toPx()

    val docPath = Path().apply {
        moveTo(w * 0.2f, h * 0.1f)
        lineTo(w * 0.58f, h * 0.1f)
        lineTo(w * 0.8f, h * 0.32f)
        lineTo(w * 0.8f, h * 0.9f)
        lineTo(w * 0.2f, h * 0.9f)
        close()
    }
    drawPath(docPath, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Fold corner
    val fold = Path().apply {
        moveTo(w * 0.58f, h * 0.1f)
        lineTo(w * 0.58f, h * 0.32f)
        lineTo(w * 0.8f, h * 0.32f)
    }
    drawPath(fold, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Text lines
    drawLine(color, Offset(w * 0.32f, h * 0.5f), Offset(w * 0.68f, h * 0.5f), s * 0.8f, StrokeCap.Round)
    drawLine(color, Offset(w * 0.32f, h * 0.66f), Offset(w * 0.58f, h * 0.66f), s * 0.8f, StrokeCap.Round)
}

/**
 * Calendar outline icon for due date.
 */
private fun DrawScope.drawCalendarIcon(color: Color) {
    val w = size.width; val h = size.height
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
 * Student profile avatar illustration matching the reference design.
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
