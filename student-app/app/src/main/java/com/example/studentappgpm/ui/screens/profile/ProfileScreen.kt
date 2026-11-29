package com.example.studentappgpm.ui.screens.profile

import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.studentappgpm.ui.components.GpmHamburgerButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.ui.components.GpmBottomNavigation
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple
import kotlinx.coroutines.launch

/**
 * Profile Screen for MyGPM Student App.
 *
 * Visual design exactly matches the reference image:
 * - Hamburger icon at top-left opening the 8-item navigation drawer
 * - Purple gradient header card with avatar, student name, enrollment no, and department/year pill
 * - Tap avatar to pick a local photo from device gallery
 * - White "Student Details" card with 6 view-only fields separated by dividers:
 *     Name, Enrollment No., Department, Year, Shift, Term
 * - White menu card with Help & Support and About MyGPM (navigates to blank screens)
 * - Soft rose-tinted "Log Out" card with functional logout
 * - Fixed 8-destination bottom navigation bar (Home, Attendance, Notes, Notices, Assignments, College Hub, Curriculum, Profile)
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onNavigateToHome: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onNavigateToNotices: () -> Unit,
    onNavigateToAssignments: () -> Unit,
    onNavigateToCollegeHub: () -> Unit,
    onNavigateToCurriculum: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHelpSupport: () -> Unit,
    onNavigateToAboutMyGpm: () -> Unit,
    onLogout: () -> Unit,
    onMenuClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Local image picker for profile photo
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.updateProfilePicture(uri)
        }
    }

    // Decode picked URI into ImageBitmap
    val profileBitmap: ImageBitmap? = remember(uiState.profilePictureUri) {
        uiState.profilePictureUri?.let { uri ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }.asImageBitmap()
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri).asImageBitmap()
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FB))
    ) {
        // Main scrollable content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
        ) {
            // Top Header Row: Hamburger menu icon at top-left
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GpmHamburgerButton(onClick = onMenuClick)
            }

                // 1. Purple Gradient Student Header Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFF8170F5), Color(0xFFA592F6))
                            )
                        )
                ) {
                    // Subtle background decorative wave accent
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val decoPath = Path().apply {
                            moveTo(w * 0.65f, 0f)
                            cubicTo(w * 0.75f, h * 0.4f, w * 0.70f, h * 0.7f, w, h * 0.9f)
                            lineTo(w, 0f)
                            close()
                        }
                        drawPath(decoPath, color = Color.White.copy(alpha = 0.08f))
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = w * 0.35f,
                            center = Offset(w * 0.95f, h * 0.5f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Profile Avatar (Clickable to change photo locally)
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, Color.White, CircleShape)
                                .background(Color(0xFFEDE9FE))
                                .clickable {
                                    imagePickerLauncher.launch("image/*")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (profileBitmap != null) {
                                Image(
                                    bitmap = profileBitmap,
                                    contentDescription = "Profile Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawStudentAvatar()
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        // Student Info Column
                        Column(
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = uiState.name,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = uiState.enrollmentNo,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFFEDE9FE)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Pill Tag: "Information Technology • 3rd Year"
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .background(Color.White.copy(alpha = 0.22f))
                                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                        ) {
                                                            Text(
                                                                text = if (uiState.year.isNotBlank()) "${uiState.department}  •  ${uiState.year}" else "${uiState.department}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Student Details Card (Strictly View-Only)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .shadow(elevation = 1.dp, shape = RoundedCornerShape(18.dp), ambientColor = Color(0x0A000000), spotColor = Color(0x0A000000))
                        .background(Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // Section Header: Person icon in lavender circle + "Student Details"
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEDE9FE)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(16.dp)) {
                                    drawPersonDetailIcon(GpmPrimaryPurple)
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = "Student Details",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Detail Rows (View-Only)
                        ProfileDetailRow(label = "Name", value = uiState.name)
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        ProfileDetailRow(label = "Enrollment No.", value = uiState.enrollmentNo)
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        ProfileDetailRow(label = "Department", value = uiState.department)
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        ProfileDetailRow(label = "Year", value = uiState.year)
                                                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                                                if (uiState.semester.isNotBlank()) {
                                                    ProfileDetailRow(label = "Semester", value = "Semester ${uiState.semester}")
                                                    HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                                }

                                                ProfileDetailRow(label = "Shift", value = uiState.shift)
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        ProfileDetailRow(label = "Academic Year", value = uiState.term)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Menu Items Card (Help & Support + About MyGPM)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .shadow(elevation = 1.dp, shape = RoundedCornerShape(18.dp), ambientColor = Color(0x0A000000), spotColor = Color(0x0A000000))
                        .background(Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        // Help & Support
                        ProfileMenuItemRow(
                            title = "Help & Support",
                            subtitle = "Get help with the MyGPM app",
                            iconDrawer = { color -> drawHeadsetIcon(color) },
                            iconBgColor = Color(0xFFEDE9FE),
                            iconColor = GpmPrimaryPurple,
                            onClick = onNavigateToHelpSupport
                        )

                        HorizontalDivider(
                            color = Color(0xFFF1F5F9),
                            thickness = 1.dp,
                            modifier = Modifier.padding(start = 68.dp, end = 16.dp)
                        )

                        // About MyGPM
                        ProfileMenuItemRow(
                            title = "About MyGPM",
                            subtitle = "App version and information",
                            iconDrawer = { color -> drawInfoCircleIcon(color) },
                            iconBgColor = Color(0xFFEDE9FE),
                            iconColor = GpmPrimaryPurple,
                            onClick = onNavigateToAboutMyGpm
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. Log Out Card (Soft rose tint with functional logout)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFFFFE4E6), RoundedCornerShape(18.dp))
                        .background(Color(0xFFFFF1F2))
                        .clickable {
                            viewModel.logout(onLogout)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rose container with red logout icon
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFE4E6)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(20.dp)) {
                                drawLogoutIcon(Color(0xFFE11D48))
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Log Out",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE11D48)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Sign out from your account",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B)
                            )
                        }

                        // Right Chevron in red
                        Canvas(modifier = Modifier.size(8.dp, 14.dp)) {
                            drawRightChevron(Color(0xFFE11D48))
                        }
                    }
                }

                // Bottom padding to ensure content is fully scrollable above fixed bottom navigation
                Spacer(modifier = Modifier.height(96.dp))
            }

            // Fixed Bottom Navigation Bar (Profile is 8th item, selected)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                GpmBottomNavigation(
                    currentRoute = "profile",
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

/**
 * Clean view-only row with fixed label width and left-aligned values.
 */
@Composable
private fun ProfileDetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF64748B),
            modifier = Modifier.width(125.dp)
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF0F172A)
        )
    }
}

/**
 * Clickable menu item row with icon, title, subtitle, and chevron.
 */
@Composable
private fun ProfileMenuItemRow(
    title: String,
    subtitle: String,
    iconDrawer: DrawScope.(Color) -> Unit,
    iconBgColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBgColor),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                iconDrawer(iconColor)
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1E293B)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF64748B)
            )
        }

        // Chevron icon
        Canvas(modifier = Modifier.size(8.dp, 14.dp)) {
            drawRightChevron(Color(0xFF94A3B8))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// CANVAS ICONS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Illustrated cartoon student avatar matching the reference design.
 */
private fun DrawScope.drawStudentAvatar() {
    val w = size.width
    val h = size.height

    // Background circle: soft lavender
    drawCircle(Color(0xFFE0E7FF), w * 0.5f, Offset(w * 0.5f, h * 0.5f))

    // Purple hoodie shoulders
    val hoodie = Path().apply {
        moveTo(w * 0.12f, h * 0.98f)
        cubicTo(w * 0.18f, h * 0.68f, w * 0.82f, h * 0.68f, w * 0.88f, h * 0.98f)
        close()
    }
    drawPath(hoodie, Color(0xFF6366F1))

    // White hoodie drawstring / collar inner
    val innerCollar = Path().apply {
        moveTo(w * 0.42f, h * 0.72f)
        lineTo(w * 0.50f, h * 0.88f)
        lineTo(w * 0.58f, h * 0.72f)
        close()
    }
    drawPath(innerCollar, Color.White)

    // Neck
    drawRect(
        color = Color(0xFFFED7AA),
        topLeft = Offset(w * 0.44f, h * 0.56f),
        size = Size(w * 0.12f, h * 0.16f)
    )

    // Face / skin
    drawCircle(Color(0xFFFED7AA), w * 0.23f, Offset(w * 0.5f, h * 0.44f))

    // Ears
    drawCircle(Color(0xFFFED7AA), w * 0.05f, Offset(w * 0.26f, h * 0.45f))
    drawCircle(Color(0xFFFED7AA), w * 0.05f, Offset(w * 0.74f, h * 0.45f))

    // Eyes
    drawCircle(Color(0xFF1E293B), w * 0.025f, Offset(w * 0.43f, h * 0.43f))
    drawCircle(Color(0xFF1E293B), w * 0.025f, Offset(w * 0.57f, h * 0.43f))

    // Smile
    val smile = Path().apply {
        moveTo(w * 0.45f, h * 0.51f)
        cubicTo(w * 0.47f, h * 0.55f, w * 0.53f, h * 0.55f, w * 0.55f, h * 0.51f)
    }
    drawPath(smile, Color(0xFF1E293B), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))

    // Hair: Styled dark sweep
    val hair = Path().apply {
        moveTo(w * 0.25f, h * 0.42f)
        cubicTo(w * 0.20f, h * 0.20f, w * 0.40f, h * 0.15f, w * 0.55f, h * 0.16f)
        cubicTo(w * 0.72f, h * 0.17f, w * 0.80f, h * 0.26f, w * 0.76f, h * 0.40f)
        cubicTo(w * 0.68f, h * 0.32f, w * 0.56f, h * 0.30f, w * 0.46f, h * 0.36f)
        cubicTo(w * 0.38f, h * 0.34f, w * 0.30f, h * 0.38f, w * 0.25f, h * 0.42f)
        close()
    }
    drawPath(hair, Color(0xFF1E293B))
}

/**
 * Outline Person icon for Student Details header.
 */
private fun DrawScope.drawPersonDetailIcon(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.6.dp.toPx()
    // Head circle
    drawCircle(color, w * 0.22f, Offset(w * 0.5f, h * 0.30f), style = Stroke(s))
    // Body curve
    val body = Path().apply {
        moveTo(w * 0.18f, h * 0.88f)
        cubicTo(w * 0.18f, h * 0.62f, w * 0.82f, h * 0.62f, w * 0.82f, h * 0.88f)
    }
    drawPath(body, color, style = Stroke(s, cap = StrokeCap.Round))
}

/**
 * Headset / Headphones icon for Help & Support.
 */
private fun DrawScope.drawHeadsetIcon(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.6.dp.toPx()

    // Headband arc
    val band = Path().apply {
        moveTo(w * 0.18f, h * 0.60f)
        cubicTo(w * 0.18f, h * 0.18f, w * 0.82f, h * 0.18f, w * 0.82f, h * 0.60f)
    }
    drawPath(band, color, style = Stroke(s, cap = StrokeCap.Round))

    // Ear pads
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.12f, h * 0.50f),
        size = Size(w * 0.14f, h * 0.32f),
        cornerRadius = CornerRadius(w * 0.06f),
        style = Stroke(s)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.74f, h * 0.50f),
        size = Size(w * 0.14f, h * 0.32f),
        cornerRadius = CornerRadius(w * 0.06f),
        style = Stroke(s)
    )

    // Mic extension
    val mic = Path().apply {
        moveTo(w * 0.22f, h * 0.78f)
        cubicTo(w * 0.26f, h * 0.90f, w * 0.40f, h * 0.90f, w * 0.45f, h * 0.85f)
    }
    drawPath(mic, color, style = Stroke(s, cap = StrokeCap.Round))
}

/**
 * Info (i) icon for About MyGPM.
 */
private fun DrawScope.drawInfoCircleIcon(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.6.dp.toPx()

    // Outer circle
    drawCircle(color, w * 0.44f, Offset(w * 0.5f, h * 0.5f), style = Stroke(s))
    // Dot of 'i'
    drawCircle(color, w * 0.045f, Offset(w * 0.5f, h * 0.32f))
    // Stem of 'i'
    drawLine(color, Offset(w * 0.5f, h * 0.46f), Offset(w * 0.5f, h * 0.70f), s, StrokeCap.Round)
}

/**
 * Logout icon: Door with arrow pointing right out.
 */
private fun DrawScope.drawLogoutIcon(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.8.dp.toPx()

    // Door frame (top, left, bottom)
    val door = Path().apply {
        moveTo(w * 0.55f, h * 0.18f)
        lineTo(w * 0.22f, h * 0.18f)
        lineTo(w * 0.22f, h * 0.82f)
        lineTo(w * 0.55f, h * 0.82f)
    }
    drawPath(door, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Arrow line
    drawLine(color, Offset(w * 0.40f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), s, StrokeCap.Round)

    // Arrowhead
    val arrowhead = Path().apply {
        moveTo(w * 0.72f, h * 0.36f)
        lineTo(w * 0.86f, h * 0.50f)
        lineTo(w * 0.72f, h * 0.64f)
    }
    drawPath(arrowhead, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Right chevron '>' for menu items.
 */
private fun DrawScope.drawRightChevron(color: Color) {
    val w = size.width
    val h = size.height
    val s = 1.8.dp.toPx()
    val chevron = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, h * 0.5f)
        lineTo(0f, h)
    }
    drawPath(chevron, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
