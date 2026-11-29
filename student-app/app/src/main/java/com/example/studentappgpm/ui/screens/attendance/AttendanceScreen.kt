package com.example.studentappgpm.ui.screens.attendance

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import com.example.studentappgpm.ui.theme.GpmTextMuted
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.studentappgpm.data.model.AttendanceDateRecord
import com.example.studentappgpm.data.model.AttendanceHistoryItem
import com.example.studentappgpm.data.model.AttendanceStatus
import com.example.studentappgpm.data.model.AttendanceSummaryData
import com.example.studentappgpm.data.model.SessionState
import com.example.studentappgpm.data.model.SubjectAttendance
import com.example.studentappgpm.ui.components.GpmBottomNavigation
import com.example.studentappgpm.ui.components.GpmHamburgerButton
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple
import com.example.studentappgpm.util.LocationHelper

// ─────────────────────────────────────────────────────────────────────────────
//  COLOR CONSTANTS
// ─────────────────────────────────────────────────────────────────────────────
private val PresentGreen = Color(0xFF10B981)
private val AbsentRed = Color(0xFFEF4444)
private val CardWhite = Color.White
private val TextDark = Color(0xFF1E1B4B)
private val TextSecondary = Color(0xFF6E6B87)
private val LavenderContainer = Color(0xFFF1EFFF)
private val MintBg = Color(0xFFECFDF5)

/**
 * Attendance Screen for MyGPM Student App.
 *
 * Provides:
 * - Overall attendance banner with circular progress
 * - Mark Today's Attendance session join
 * - Three tabs: Subject Wise, Date Wise, Overall History
 * - Calendar with Present/Absent markings only
 * - Attendance history and summary
 */
@Composable
fun AttendanceScreen(
    viewModel: AttendanceViewModel,
    onNavigateToHome: () -> Unit = {},
    onNavigateToNotes: () -> Unit = {},
    onNavigateToNotices: () -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToCollegeHub: () -> Unit = {},
    onNavigateToCurriculum: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.updateLocationPermission(granted)
    }

    LaunchedEffect(Unit) {
        viewModel.resetSessionState()
        viewModel.loadAttendanceData()
        viewModel.updateLocationPermission(LocationHelper.hasLocationPermission(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.updateLocationPermission(LocationHelper.hasLocationPermission(context))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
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
                        text = uiState.errorMessage ?: "Failed to load attendance",
                        color = AbsentRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            uiState.attendanceData != null -> {
                val data = uiState.attendanceData!!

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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Header
                        item {
                            AttendanceHeader(
                                onMenuClick = onMenuClick,
                                onProfileClick = onNavigateToProfile
                            )
                        }

                        // 2. Overall Attendance Banner
                        item {
                            OverallAttendanceBanner(summary = data.summary)
                        }

                        // 3. Mark Today's Attendance
                        item {
                            MarkAttendanceSection(
                                sessionCode = uiState.sessionCode,
                                sessionState = uiState.sessionState,
                                sessionMessage = uiState.sessionMessage,
                                refreshWarning = uiState.refreshWarning,
                                hasLocationPermission = uiState.isLocationPermissionGranted,
                                onRequestPermission = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                onSessionCodeChange = { viewModel.updateSessionCode(it) },
                                onJoinSession = { viewModel.joinSession(context) },
                                onReset = { viewModel.resetSession() }
                            )
                        }

                        // 4. Tabs
                        item {
                            AttendanceTabRow(
                                selectedTab = uiState.selectedTab,
                                onTabSelected = { viewModel.selectTab(it) }
                            )
                        }

                        // 5. Tab Content
                        when (uiState.selectedTab) {
                            AttendanceTab.SUBJECT_WISE -> {
                                items(data.subjectAttendanceList, key = { it.id }, contentType = { "subjectAttendance" }) { subject ->
                                    SubjectAttendanceCard(
                                        subject = subject,
                                        onClick = { viewModel.selectSubject(subject.id) }
                                    )
                                }
                            }
                            AttendanceTab.DATE_WISE -> {
                                // Attendance Overview + Calendar
                                item {
                                    DateWiseContent(
                                        subjects = data.subjectAttendanceList,
                                        selectedSubjectId = uiState.selectedSubjectId,
                                        selectedSubjectName = uiState.selectedSubjectName,
                                        dateRecords = uiState.currentDateRecords,
                                        hasNoRecordsForMonth = uiState.hasNoRecordsForMonth,
                                        calendarMonth = uiState.calendarMonth,
                                        calendarYear = uiState.calendarYear,
                                        onSubjectSelected = { viewModel.selectSubjectForDateWise(it) },
                                        onPreviousMonth = { viewModel.previousMonth() },
                                        onNextMonth = { viewModel.nextMonth() }
                                    )
                                }
                            }
                            AttendanceTab.OVERALL_HISTORY -> {
                                // Attendance History
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Attendance History",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark
                                        )
                                        Text(
                                            text = "See All",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GpmPrimaryPurple
                                        )
                                    }
                                }
                                items(data.historyItems, key = { it.id }, contentType = { "attendanceHistory" }) { historyItem ->
                                    AttendanceHistoryCard(item = historyItem)
                                }
                                // Attendance Summary
                                item {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    AttendanceSummaryCard(summary = data.summary)
                                }
                            }
                        }

                        // 6. Bottom motivational card
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            MotivationalCard(percentage = data.summary.overallPercentage)
                        }
                    }

                    // Bottom Navigation
                    GpmBottomNavigation(
                        currentRoute = "attendance",
                        onHomeClick = onNavigateToHome,
                        onAttendanceClick = { /* Already on Attendance */ },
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
private fun AttendanceHeader(
    onMenuClick: () -> Unit,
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

        Spacer(modifier = Modifier.width(8.dp))

        // Title & Subtitle
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Attendance",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    letterSpacing = (-0.3).sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE0E7FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        drawCalendarCheckIcon(GpmPrimaryPurple)
                    }
                }
            }
            Text(
                text = "Track your presence. Stay consistent.",
                fontSize = 11.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Normal
            )
        }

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
                Text(text = "\uD83E\uDDD1\u200D\uD83C\uDF93", fontSize = 16.sp)
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .offset(x = (-1).dp, y = (-1).dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(PresentGreen)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  2. OVERALL ATTENDANCE BANNER
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun OverallAttendanceBanner(summary: AttendanceSummaryData) {
    val animatedProgress by animateFloatAsState(
        targetValue = summary.overallPercentage / 100f,
        animationSpec = tween(1000),
        label = "overallProgress"
    )

    val pct = summary.overallPercentage
    val (bgGradient, borderColor, primaryColor, badgeText, badgeBorderColor) = when {
        pct >= 85 -> AttendanceBannerStyle(
            bgColor = Color(0xFFE8F7F0),
            borderColor = Color(0xFFD1F2E2),
            primaryColor = Color(0xFF059669),
            badgeText = "Outstanding! 🌟",
            badgeBorderColor = Color(0xFF059669).copy(alpha = 0.3f)
        )
        pct >= 75 -> AttendanceBannerStyle(
            bgColor = Color(0xFFF0F9FF),
            borderColor = Color(0xFFBAE6FD),
            primaryColor = Color(0xFF0284C7),
            badgeText = "On Track! 👍",
            badgeBorderColor = Color(0xFF0284C7).copy(alpha = 0.3f)
        )
        pct >= 60 -> AttendanceBannerStyle(
            bgColor = Color(0xFFFFFBEB),
            borderColor = Color(0xFFFDE68A),
            primaryColor = Color(0xFFD97706),
            badgeText = "Needs Attention ⚠️",
            badgeBorderColor = Color(0xFFD97706).copy(alpha = 0.3f)
        )
        else -> AttendanceBannerStyle(
            bgColor = Color(0xFFFFF1F2),
            borderColor = Color(0xFFFECDD3),
            primaryColor = Color(0xFFE11D48),
            badgeText = "Critical Shortage 🚨",
            badgeBorderColor = Color(0xFFE11D48).copy(alpha = 0.3f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgGradient)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Text info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Overall Attendance",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${summary.overallPercentage}%",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "You've attended ${summary.presentCount} out of\n${summary.totalClasses} classes",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.dp, badgeBorderColor, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryColor
                    )
                }
            }

            // Right: Circular progress
            Box(
                modifier = Modifier.size(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(100.dp)) {
                    val strokeWidth = 10.dp.toPx()
                    // Background arc
                    drawArc(
                        color = primaryColor.copy(alpha = 0.15f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                    // Progress arc
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${summary.overallPercentage}%",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                    Text(
                        text = "Overall",
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

private data class AttendanceBannerStyle(
    val bgColor: Color,
    val borderColor: Color,
    val primaryColor: Color,
    val badgeText: String,
    val badgeBorderColor: Color
)

// ─────────────────────────────────────────────────────────────────────────────
//  3. MARK TODAY'S ATTENDANCE
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MarkAttendanceSection(
    sessionCode: String,
    sessionState: SessionState,
    sessionMessage: String?,
    refreshWarning: String? = null,
    hasLocationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onSessionCodeChange: (String) -> Unit,
    onJoinSession: () -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardWhite)
            .padding(16.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDBEAFE)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        drawLocationPin(Color(0xFF3B82F6))
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Mark Today's Attendance",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = "Join the live 30s session started by your CR.",
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }
            }
            // Map icon decoration
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MintBg),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    drawMapIcon(PresentGreen)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Session Code Field
        AttendanceTextField(
            value = sessionCode,
            onValueChange = onSessionCodeChange,
            label = "Session Code",
            placeholder = "Enter 6-digit session code",
            iconDrawer = { drawKeyIcon(GpmPrimaryPurple) },
            enabled = sessionState != SessionState.VERIFYING_LOCATION &&
                sessionState != SessionState.ATTENDANCE_MARKED
        )

        Spacer(modifier = Modifier.height(12.dp))

        // ── Location Permission Note & Quick Request Box (Shown ONLY when permission NOT granted) ──
        if (!hasLocationPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFEF2F2))
                    .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFEE2E2)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(14.dp)) {
                                drawShieldIcon(Color(0xFFDC2626))
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Location Permission Required",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF991B1B)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Location access is required to verify that you are within the 100m classroom boundary before marking attendance.",
                        fontSize = 11.sp,
                        color = Color(0xFFB91C1C),
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFDC2626))
                            .clickable { onRequestPermission() }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Grant Location Permission",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            // Geofence active status info (Shown when permission is granted)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF0FDF4))
                    .border(1.dp, Color(0xFFDCFCE7), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFDCFCE7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(12.dp)) {
                            drawLocationPin(PresentGreen)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Classroom Geofence Active (100m)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF166534)
                        )
                        Text(
                            text = "Your GPS location will be verified against CR location when joining.",
                            fontSize = 10.sp,
                            color = Color(0xFF15803D),
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Session state message
        if (sessionMessage != null) {
            val msgColor = when (sessionState) {
                SessionState.ATTENDANCE_MARKED -> PresentGreen
                SessionState.SESSION_INVALID, SessionState.LOCATION_FAILED -> AbsentRed
                else -> GpmPrimaryPurple
            }
            Text(
                text = sessionMessage,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = msgColor,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // A refresh that failed after a successful mark. Shown as a muted note beside the
        // confirmation rather than as an error, because the mark itself already succeeded.
        if (refreshWarning != null) {
            Text(
                text = refreshWarning,
                fontSize = 10.sp,
                color = GpmTextMuted,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Join Session Button (DISABLED if no location permission)
        val buttonEnabled = hasLocationPermission && sessionState != SessionState.VERIFYING_LOCATION
        val buttonBg = when {
            !hasLocationPermission -> Brush.horizontalGradient(listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1)))
            sessionState == SessionState.ATTENDANCE_MARKED -> Brush.horizontalGradient(listOf(PresentGreen, Color(0xFF059669)))
            else -> Brush.horizontalGradient(listOf(GpmPrimaryPurple, Color(0xFF7C3AED)))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(buttonBg)
                .clickable(enabled = buttonEnabled) {
                    if (sessionState == SessionState.ATTENDANCE_MARKED) {
                        onReset()
                    } else {
                        onJoinSession()
                    }
                }
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                sessionState == SessionState.VERIFYING_LOCATION -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Verifying Location...",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                sessionState == SessionState.ATTENDANCE_MARKED -> {
                    Text(
                        text = "Marked Present ✓",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                !hasLocationPermission -> {
                    Text(
                        text = "Grant Location to Join",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                }
                else -> {
                    Text(
                        text = "Join Session",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    iconDrawer: DrawScope.() -> Unit,
    enabled: Boolean = true
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(LavenderContainer),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(12.dp)) {
                    iconDrawer()
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        textStyle = TextStyle(
                            color = TextDark,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(GpmPrimaryPurple),
                        singleLine = true,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  4. TABS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AttendanceTabRow(
    selectedTab: AttendanceTab,
    onTabSelected: (AttendanceTab) -> Unit
) {
    val tabs = listOf(
        AttendanceTab.SUBJECT_WISE to "Subject Wise",
        AttendanceTab.DATE_WISE to "Date Wise",
        AttendanceTab.OVERALL_HISTORY to "Overall History"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardWhite)
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        tabs.forEach { (tab, label) ->
            val isSelected = selectedTab == tab
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) GpmPrimaryPurple else Color.Transparent,
                label = "tabBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else TextSecondary,
                label = "tabText"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onTabSelected(tab) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  5. SUBJECT WISE CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SubjectAttendanceCard(
    subject: SubjectAttendance,
    onClick: () -> Unit
) {
    val progressColor = Color(subject.progressColorHex)
    val animatedProgress by animateFloatAsState(
        targetValue = subject.percentage / 100f,
        animationSpec = tween(800),
        label = "subjectProgress"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Subject icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(progressColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawSubjectIcon(subject.iconType, progressColor)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Subject name + progress bar
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subject.subjectName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = progressColor,
                    trackColor = progressColor.copy(alpha = 0.15f)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Percentage + count
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${subject.percentage}%",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = progressColor
                )
                Text(
                    text = "${subject.attended} / ${subject.totalClasses}",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Chevron
            Canvas(modifier = Modifier.size(14.dp)) {
                drawChevronRight(Color(0xFFB0AEC5))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  6. DATE WISE CONTENT
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DateWiseContent(
    subjects: List<SubjectAttendance>,
    selectedSubjectId: String?,
    selectedSubjectName: String?,
    dateRecords: List<AttendanceDateRecord>,
    hasNoRecordsForMonth: Boolean,
    calendarMonth: Int,
    calendarYear: Int,
    onSubjectSelected: (String) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val effectiveSelected = selectedSubjectId ?: "ALL"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Section label
        Text(
            text = "Attendance Overview",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )

        // Scrollable subject selector chips - "All" first, then per-subject
        val scrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // "All Subjects" chip
            val isAllSelected = effectiveSelected == "ALL"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isAllSelected) GpmPrimaryPurple else CardWhite)
                    .border(
                        1.dp,
                        if (isAllSelected) GpmPrimaryPurple else Color(0xFFE2E8F0),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSubjectSelected("ALL") }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "All",
                    fontSize = 10.sp,
                    fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isAllSelected) Color.White else TextSecondary,
                    maxLines = 1
                )
            }

            subjects.forEach { subject ->
                val isSelected = subject.id == effectiveSelected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) GpmPrimaryPurple else CardWhite)
                        .border(
                            1.dp,
                            if (isSelected) GpmPrimaryPurple else Color(0xFFE2E8F0),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSubjectSelected(subject.id) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = subject.subjectName.split(" ").take(2).joinToString(" "),
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Calendar
        AttendanceCalendar(
            month = calendarMonth,
            year = calendarYear,
            dateRecords = dateRecords,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth
        )

        // The database genuinely has no rows for this month. Say so rather than
        // leaving the grid blank, which reads as a rendering failure.
        if (hasNoRecordsForMonth) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Text(
                        text = "No attendance recorded for this month",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Sessions your CR runs will appear here once they are marked.",
                        fontSize = 10.sp,
                        color = TextSecondary,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        // Legend
        Row(
            modifier = Modifier.padding(start = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(PresentGreen)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Present", fontSize = 11.sp, color = TextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(AbsentRed)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Absent", fontSize = 11.sp, color = TextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFCBD5E1))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "No class", fontSize = 11.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun AttendanceCalendar(
    month: Int,
    year: Int,
    dateRecords: List<AttendanceDateRecord>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val monthNames = listOf(
        "", "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

    // Calculate days in month and first day of week
    val daysInMonth = getDaysInMonth(month, year)
    val firstDayOfWeek = getFirstDayOfWeek(month, year) // 0 = Monday

    // Build record lookup
    val recordMap = dateRecords
        .filter { it.month == month && it.year == year }
        .associateBy { it.day }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardWhite)
            .padding(14.dp)
    ) {
        // Month/Year header with navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${monthNames[month]} $year",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )
            Row {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(LavenderContainer)
                        .clickable(onClick = onPreviousMonth),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "<", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GpmPrimaryPurple)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(LavenderContainer)
                        .clickable(onClick = onNextMonth),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = ">", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GpmPrimaryPurple)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Day headers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            dayHeaders.forEach { day ->
                Text(
                    text = day,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    modifier = Modifier.width(36.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Calendar grid
        val totalCells = firstDayOfWeek + daysInMonth
        val rows = (totalCells + 6) / 7

        for (row in 0 until rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (col in 0..6) {
                    val cellIndex = row * 7 + col
                    val dayNum = cellIndex - firstDayOfWeek + 1

                    if (dayNum in 1..daysInMonth) {
                        val record = recordMap[dayNum]
                        CalendarDayCell(
                            day = dayNum,
                            status = record?.status
                        )
                    } else {
                        // Empty cell
                        Box(modifier = Modifier.size(36.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    status: AttendanceStatus?
) {
    val bgColor = when (status) {
        AttendanceStatus.PRESENT -> PresentGreen.copy(alpha = 0.12f)
        AttendanceStatus.ABSENT -> AbsentRed.copy(alpha = 0.12f)
        null -> Color.Transparent
    }
    val borderColor = when (status) {
        AttendanceStatus.PRESENT -> PresentGreen.copy(alpha = 0.45f)
        AttendanceStatus.ABSENT -> AbsentRed.copy(alpha = 0.45f)
        null -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$day",
                fontSize = 11.sp,
                fontWeight = if (status != null) FontWeight.Bold else FontWeight.Normal,
                color = when (status) {
                    AttendanceStatus.PRESENT -> Color(0xFF047857)
                    AttendanceStatus.ABSENT -> Color(0xFFB91C1C)
                    null -> TextSecondary
                }
            )

            if (status != null) {
                Spacer(modifier = Modifier.height(1.dp))
                Canvas(modifier = Modifier.size(9.dp)) {
                    val stroke = 1.8.dp.toPx()
                    if (status == AttendanceStatus.PRESENT) {
                        drawLine(
                            color = PresentGreen,
                            start = Offset(size.width * 0.15f, size.height * 0.55f),
                            end = Offset(size.width * 0.45f, size.height * 0.85f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = PresentGreen,
                            start = Offset(size.width * 0.45f, size.height * 0.85f),
                            end = Offset(size.width * 0.90f, size.height * 0.15f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    } else {
                        drawLine(
                            color = AbsentRed,
                            start = Offset(size.width * 0.2f, size.height * 0.2f),
                            end = Offset(size.width * 0.8f, size.height * 0.8f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = AbsentRed,
                            start = Offset(size.width * 0.8f, size.height * 0.2f),
                            end = Offset(size.width * 0.2f, size.height * 0.8f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  7. OVERALL HISTORY — HISTORY CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AttendanceHistoryCard(item: AttendanceHistoryItem) {
    val statusColor = if (item.status == AttendanceStatus.PRESENT) PresentGreen else AbsentRed
    val statusText = if (item.status == AttendanceStatus.PRESENT) "Present" else "Absent"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardWhite)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Subject icon
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(statusColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    drawSubjectIcon(item.iconType, statusColor)
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Date + Subject
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.date,
                    fontSize = 10.sp,
                    color = TextSecondary
                )
                Text(
                    text = item.subjectName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Status + Time
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = statusText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )
                Text(
                    text = item.time,
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Canvas(modifier = Modifier.size(12.dp)) {
                drawChevronRight(Color(0xFFB0AEC5))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  8. ATTENDANCE SUMMARY CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AttendanceSummaryCard(summary: AttendanceSummaryData) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardWhite)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(modifier = Modifier.size(18.dp)) {
                drawBarChartIcon(GpmPrimaryPurple)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Attendance Summary",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SummaryStatItem(
                label = "Total Classes",
                value = "${summary.totalClasses}",
                color = GpmPrimaryPurple
            )
            SummaryStatItem(
                label = "Present",
                value = "${summary.presentCount}",
                color = PresentGreen
            )
            SummaryStatItem(
                label = "Absent",
                value = "${summary.absentCount}",
                color = AbsentRed
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Overall percentage bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Overall",
                fontSize = 11.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${summary.overallPercentage}%",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = GpmPrimaryPurple
            )
        }
    }
}

@Composable
private fun SummaryStatItem(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = TextSecondary,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  9. MOTIVATIONAL CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MotivationalCard(percentage: Int = 100) {
    val (cardBg, iconColors, title, subtitle) = when {
        percentage >= 85 -> MotivationalCardStyle(
            bgColor = Color(0xFFE8F7F0),
            iconColors = listOf(Color(0xFF059669), Color(0xFF10B981)),
            title = "Top Performer! ⭐",
            subtitle = "Outstanding attendance consistency! You're on track for academic honours."
        )
        percentage >= 75 -> MotivationalCardStyle(
            bgColor = Color(0xFFF0F9FF),
            iconColors = listOf(Color(0xFF0284C7), Color(0xFF38BDF8)),
            title = "Keep the Momentum! 🚀",
            subtitle = "You're safely above the 75% attendance threshold. Keep showing up regularly!"
        )
        percentage >= 60 -> MotivationalCardStyle(
            bgColor = Color(0xFFFFFBEB),
            iconColors = listOf(Color(0xFFD97706), Color(0xFFFBBF24)),
            title = "Time to Catch Up! ⏰",
            subtitle = "You're currently below the 75% criteria. Prioritize upcoming lectures to stay safe."
        )
        else -> MotivationalCardStyle(
            bgColor = Color(0xFFFFF1F2),
            iconColors = listOf(Color(0xFFE11D48), Color(0xFFFB7185)),
            title = "Urgent Action Required 🚨",
            subtitle = "Immediate attendance needed in all upcoming lectures to meet minimum exam criteria."
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = iconColors
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    drawStarIcon(Color.White)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

private data class MotivationalCardStyle(
    val bgColor: Color,
    val iconColors: List<Color>,
    val title: String,
    val subtitle: String
)

// ─────────────────────────────────────────────────────────────────────────────
//  CALENDAR UTILITIES
// ─────────────────────────────────────────────────────────────────────────────

/** Returns number of days in a given month/year. */
private fun getDaysInMonth(month: Int, year: Int): Int {
    return when (month) {
        1 -> 31; 2 -> if (isLeapYear(year)) 29 else 28
        3 -> 31; 4 -> 30; 5 -> 31; 6 -> 30
        7 -> 31; 8 -> 31; 9 -> 30; 10 -> 31
        11 -> 30; 12 -> 31; else -> 30
    }
}

/** Checks if a year is a leap year. */
private fun isLeapYear(year: Int): Boolean {
    return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
}

/**
 * Returns the day of week for the first day of the given month.
 * 0 = Monday, 6 = Sunday (ISO-style).
 * Uses Zeller-like calculation.
 */
private fun getFirstDayOfWeek(month: Int, year: Int): Int {
    // Use Tomohiko Sakamoto's algorithm (returns 0=Sunday)
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    var y = year
    if (month < 3) y--
    val day = (y + y / 4 - y / 100 + y / 400 + t[month - 1] + 1) % 7
    // Convert to Monday-based (0=Monday)
    return if (day == 0) 6 else day - 1
}

// ─────────────────────────────────────────────────────────────────────────────
//  CANVAS ICON DRAWING FUNCTIONS
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawCalendarCheckIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawRoundRect(color, Offset(w * 0.1f, h * 0.2f), Size(w * 0.8f, h * 0.7f),
        androidx.compose.ui.geometry.CornerRadius(w * 0.1f), style = Stroke(s))
    drawLine(color, Offset(w * 0.1f, h * 0.42f), Offset(w * 0.9f, h * 0.42f), s)
    drawLine(color, Offset(w * 0.32f, h * 0.1f), Offset(w * 0.32f, h * 0.3f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.68f, h * 0.1f), Offset(w * 0.68f, h * 0.3f), s, StrokeCap.Round)
    // Checkmark
    drawLine(color, Offset(w * 0.3f, h * 0.62f), Offset(w * 0.45f, h * 0.77f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.45f, h * 0.77f), Offset(w * 0.72f, h * 0.52f), s, StrokeCap.Round)
}

private fun DrawScope.drawLocationPin(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    val pin = Path().apply {
        moveTo(w * 0.5f, h * 0.92f)
        cubicTo(w * 0.2f, h * 0.55f, w * 0.12f, h * 0.28f, w * 0.5f, h * 0.08f)
        cubicTo(w * 0.88f, h * 0.28f, w * 0.8f, h * 0.55f, w * 0.5f, h * 0.92f)
    }
    drawPath(pin, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(color, w * 0.1f, Offset(w * 0.5f, h * 0.38f), style = Stroke(s))
}

private fun DrawScope.drawMapIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.3.dp.toPx()
    drawLine(color, Offset(w * 0.15f, h * 0.1f), Offset(w * 0.15f, h * 0.9f), s)
    drawLine(color, Offset(w * 0.15f, h * 0.1f), Offset(w * 0.5f, h * 0.25f), s)
    drawLine(color, Offset(w * 0.5f, h * 0.25f), Offset(w * 0.85f, h * 0.1f), s)
    drawLine(color, Offset(w * 0.85f, h * 0.1f), Offset(w * 0.85f, h * 0.9f), s)
    drawLine(color, Offset(w * 0.85f, h * 0.9f), Offset(w * 0.5f, h * 0.75f), s)
    drawLine(color, Offset(w * 0.5f, h * 0.75f), Offset(w * 0.15f, h * 0.9f), s)
    drawLine(color, Offset(w * 0.5f, h * 0.25f), Offset(w * 0.5f, h * 0.75f), s)
}

private fun DrawScope.drawKeyIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawCircle(color, w * 0.2f, Offset(w * 0.35f, h * 0.35f), style = Stroke(s))
    drawLine(color, Offset(w * 0.5f, h * 0.48f), Offset(w * 0.88f, h * 0.86f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.72f, h * 0.7f), Offset(w * 0.85f, h * 0.57f), s, StrokeCap.Round)
}

private fun DrawScope.drawBookSmallIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.4.dp.toPx()
    drawLine(color, Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.88f), s)
    val left = Path().apply {
        moveTo(w * 0.5f, h * 0.15f)
        cubicTo(w * 0.35f, h * 0.1f, w * 0.15f, h * 0.1f, w * 0.1f, h * 0.15f)
        lineTo(w * 0.1f, h * 0.82f)
        cubicTo(w * 0.15f, h * 0.78f, w * 0.35f, h * 0.78f, w * 0.5f, h * 0.85f)
    }
    drawPath(left, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val right = Path().apply {
        moveTo(w * 0.5f, h * 0.15f)
        cubicTo(w * 0.65f, h * 0.1f, w * 0.85f, h * 0.1f, w * 0.9f, h * 0.15f)
        lineTo(w * 0.9f, h * 0.82f)
        cubicTo(w * 0.85f, h * 0.78f, w * 0.65f, h * 0.78f, w * 0.5f, h * 0.85f)
    }
    drawPath(right, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawShieldIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.4.dp.toPx()
    val shield = Path().apply {
        moveTo(w * 0.5f, h * 0.05f)
        lineTo(w * 0.88f, h * 0.2f)
        lineTo(w * 0.88f, h * 0.5f)
        cubicTo(w * 0.88f, h * 0.75f, w * 0.5f, h * 0.95f, w * 0.5f, h * 0.95f)
        cubicTo(w * 0.5f, h * 0.95f, w * 0.12f, h * 0.75f, w * 0.12f, h * 0.5f)
        lineTo(w * 0.12f, h * 0.2f)
        close()
    }
    drawPath(shield, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawChevronRight(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.8.dp.toPx()
    drawLine(color, Offset(w * 0.3f, h * 0.2f), Offset(w * 0.7f, h * 0.5f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.7f, h * 0.5f), Offset(w * 0.3f, h * 0.8f), s, StrokeCap.Round)
}

private fun DrawScope.drawBarChartIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 2.dp.toPx()
    drawLine(color, Offset(w * 0.2f, h * 0.9f), Offset(w * 0.2f, h * 0.45f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.45f, h * 0.9f), Offset(w * 0.45f, h * 0.2f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.7f, h * 0.9f), Offset(w * 0.7f, h * 0.55f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.1f, h * 0.9f), Offset(w * 0.9f, h * 0.9f), s * 0.7f, StrokeCap.Round)
}

private fun DrawScope.drawStarIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    val star = Path().apply {
        moveTo(w * 0.5f, h * 0.05f)
        lineTo(w * 0.62f, h * 0.35f)
        lineTo(w * 0.95f, h * 0.38f)
        lineTo(w * 0.7f, h * 0.6f)
        lineTo(w * 0.78f, h * 0.92f)
        lineTo(w * 0.5f, h * 0.75f)
        lineTo(w * 0.22f, h * 0.92f)
        lineTo(w * 0.3f, h * 0.6f)
        lineTo(w * 0.05f, h * 0.38f)
        lineTo(w * 0.38f, h * 0.35f)
        close()
    }
    drawPath(star, color)
}

/** Draws a subject-specific icon based on iconType. */
private fun DrawScope.drawSubjectIcon(iconType: String, color: Color) {
    when (iconType) {
        "network" -> drawNetworkIcon(color)
        "computer" -> drawComputerIcon(color)
        "code" -> drawCodeIcon(color)
        "web" -> drawWifiIcon(color)
        else -> drawDefaultSubjectIcon(color)
    }
}

private fun DrawScope.drawNetworkIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawCircle(color, w * 0.42f, Offset(w * 0.5f, h * 0.5f), style = Stroke(s))
    drawLine(color, Offset(w * 0.08f, h * 0.5f), Offset(w * 0.92f, h * 0.5f), s)
    drawOval(color, Offset(w * 0.28f, h * 0.08f), Size(w * 0.44f, h * 0.84f), style = Stroke(s))
}

private fun DrawScope.drawComputerIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawRoundRect(color, Offset(w * 0.1f, h * 0.12f), Size(w * 0.8f, h * 0.55f),
        androidx.compose.ui.geometry.CornerRadius(w * 0.06f), style = Stroke(s))
    drawLine(color, Offset(w * 0.35f, h * 0.67f), Offset(w * 0.35f, h * 0.82f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.65f, h * 0.67f), Offset(w * 0.65f, h * 0.82f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.25f, h * 0.85f), Offset(w * 0.75f, h * 0.85f), s, StrokeCap.Round)
}

private fun DrawScope.drawCodeIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    // <
    drawLine(color, Offset(w * 0.35f, h * 0.25f), Offset(w * 0.1f, h * 0.5f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.1f, h * 0.5f), Offset(w * 0.35f, h * 0.75f), s, StrokeCap.Round)
    // >
    drawLine(color, Offset(w * 0.65f, h * 0.25f), Offset(w * 0.9f, h * 0.5f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.9f, h * 0.5f), Offset(w * 0.65f, h * 0.75f), s, StrokeCap.Round)
    // /
    drawLine(color, Offset(w * 0.55f, h * 0.15f), Offset(w * 0.45f, h * 0.85f), s, StrokeCap.Round)
}

private fun DrawScope.drawWifiIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawCircle(color, w * 0.06f, Offset(w * 0.5f, h * 0.82f))
    val arc1 = Path().apply {
        moveTo(w * 0.3f, h * 0.62f)
        cubicTo(w * 0.3f, h * 0.52f, w * 0.7f, h * 0.52f, w * 0.7f, h * 0.62f)
    }
    drawPath(arc1, color, style = Stroke(s, cap = StrokeCap.Round))
    val arc2 = Path().apply {
        moveTo(w * 0.15f, h * 0.42f)
        cubicTo(w * 0.15f, h * 0.25f, w * 0.85f, h * 0.25f, w * 0.85f, h * 0.42f)
    }
    drawPath(arc2, color, style = Stroke(s, cap = StrokeCap.Round))
}

private fun DrawScope.drawDefaultSubjectIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawCircle(color, w * 0.35f, Offset(w * 0.5f, h * 0.5f), style = Stroke(s))
    drawLine(color, Offset(w * 0.5f, h * 0.25f), Offset(w * 0.5f, h * 0.5f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.7f, h * 0.6f), s, StrokeCap.Round)
}
