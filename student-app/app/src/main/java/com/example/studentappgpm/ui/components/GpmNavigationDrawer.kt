package com.example.studentappgpm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple

data class DrawerItemData(
    val routeKey: String,
    val label: String,
    val onClick: () -> Unit
)

/**
 * Shared Navigation Drawer Sheet used across the entire app.
 *
 * Contains EXACTLY 8 destinations:
 * 1. Home
 * 2. Attendance
 * 3. Notes
 * 4. Notices
 * 5. Assignments
 * 6. College Hub
 * 7. Curriculum
 * 8. Profile
 *
 * Strictly NO Timetable destination per specification.
 */
@Composable
fun GpmNavigationDrawerSheet(
    currentRoute: String,
    studentName: String = "Owais Patel",
    enrollmentNo: String = "2200230147",
    departmentYear: String = "Information Technology • TY",
    profileBitmap: ImageBitmap? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onNavigateToNotices: () -> Unit,
    onNavigateToAssignments: () -> Unit,
    onNavigateToCollegeHub: () -> Unit,
    onNavigateToCurriculum: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        drawerContainerColor = Color.White,
        modifier = modifier.width(300.dp)
    ) {
        // Drawer Header with Student Info
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF8170F5), Color(0xFFA592F6))
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color.White, CircleShape)
                    .background(Color(0xFFEDE9FE)),
                contentAlignment = Alignment.Center
            ) {
                if (profileBitmap != null) {
                    Image(
                        bitmap = profileBitmap,
                        contentDescription = "Profile Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawDrawerStudentAvatar()
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = studentName,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = enrollmentNo,
                fontSize = 13.sp,
                color = Color(0xFFE0E7FF)
            )
            Text(
                text = departmentYear,
                fontSize = 11.sp,
                color = Color(0xFFF1F5F9).copy(alpha = 0.9f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Exactly the 8 destinations in specification order
        val drawerItems = listOf(
            DrawerItemData("dashboard", "Home", onNavigateToHome),
            DrawerItemData("attendance", "Attendance", onNavigateToAttendance),
            DrawerItemData("notes", "Notes", onNavigateToNotes),
            DrawerItemData("notices", "Notices", onNavigateToNotices),
            DrawerItemData("assignments", "Assignments", onNavigateToAssignments),
            DrawerItemData("college_hub", "College Hub", onNavigateToCollegeHub),
            DrawerItemData("curriculum", "Curriculum", onNavigateToCurriculum),
            DrawerItemData("profile", "Profile", onNavigateToProfile)
        )

        drawerItems.forEach { item ->
            val isSelected = when (item.routeKey) {
                "dashboard" -> currentRoute == "dashboard" || currentRoute == "home"
                else -> currentRoute == item.routeKey
            }

            NavigationDrawerItem(
                label = {
                    Text(
                        text = item.label,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                selected = isSelected,
                onClick = {
                    onCloseDrawer()
                    if (!isSelected) {
                        item.onClick()
                    }
                },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = Color(0xFFEDE9FE),
                    selectedTextColor = GpmPrimaryPurple,
                    unselectedTextColor = Color(0xFF334155)
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
            )
        }
    }
}

private fun DrawScope.drawDrawerStudentAvatar() {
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
