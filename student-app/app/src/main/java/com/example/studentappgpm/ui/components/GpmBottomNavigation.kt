package com.example.studentappgpm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.ui.theme.GpmBadgeBg
import com.example.studentappgpm.ui.theme.GpmLavenderBorder
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple
import com.example.studentappgpm.ui.theme.GpmTextMuted

/**
 * Shared Bottom Navigation Bar used across screens (Dashboard, Notes, etc.).
 *
 * Six destinations: Home, Attendance, Notes, Notices, College Hub, Curriculum.
 * Assignments and Profile are deliberately absent. A bottom bar is for the handful of
 * places a student moves between constantly, and at eight items the labels were down to
 * 8sp and effectively unreadable. Both screens stay reachable from the navigation drawer
 * and, for Profile, from the avatar in each screen header, so nothing is lost.
 *
 * Selection animates rather than snapping, and the bar is separated from the content by
 * a hairline instead of a heavy drop shadow.
 *
 * @param currentRoute The route string of the currently active screen.
 */
@Composable
fun GpmBottomNavigation(
    currentRoute: String,
    onHomeClick: () -> Unit,
    onAttendanceClick: () -> Unit,
    onNotesClick: () -> Unit,
    onNoticesClick: () -> Unit,
    onCollegeHubClick: () -> Unit,
    onCurriculumClick: () -> Unit
) {
    val items = listOf(
        NavDestination("Home", currentRoute == "home" || currentRoute == "dashboard", onHomeClick) { drawHomeIcon(it) },
        NavDestination("Attendance", currentRoute == "attendance", onAttendanceClick) { drawCalendarIcon(it) },
        NavDestination("Notes", currentRoute == "notes", onNotesClick) { drawBookIcon(it) },
        NavDestination("Notices", currentRoute == "notices", onNoticesClick) { drawBellIcon(it) },
        NavDestination("College Hub", currentRoute == "college_hub", onCollegeHubClick) { drawBuildingIcon(it) },
        NavDestination("Curriculum", currentRoute == "curriculum", onCurriculumClick) { drawGradCapIcon(it) }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
    ) {
        // Hairline divider instead of shadow(8.dp): a shadow that heavy read as a
        // separate slab floating over the content.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GpmLavenderBorder)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { destination ->
                GpmBottomNavItem(
                    modifier = Modifier.weight(1f),
                    label = destination.label,
                    isSelected = destination.isSelected,
                    onClick = destination.onClick,
                    iconDrawer = destination.iconDrawer
                )
            }
        }
    }
}

private class NavDestination(
    val label: String,
    val isSelected: Boolean,
    val onClick: () -> Unit,
    val iconDrawer: DrawScope.(Color) -> Unit
)
@Composable
private fun GpmBottomNavItem(
    modifier: Modifier = Modifier,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    iconDrawer: DrawScope.(Color) -> Unit
) {
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) GpmPrimaryPurple else GpmTextMuted,
        animationSpec = tween(durationMillis = 200),
        label = "navIconColor"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) GpmPrimaryPurple else GpmTextMuted,
        animationSpec = tween(durationMillis = 200),
        label = "navLabelColor"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "navPillAlpha"
    )

    Column(
        modifier = modifier
            // A real ripple. The bar previously disabled its indication entirely, so
            // taps gave no feedback at all.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 22.dp),
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(GpmBadgeBg.copy(alpha = pillAlpha))
                .padding(horizontal = 14.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                iconDrawer(iconColor)
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 1.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  CANVAS ICON DRAWING FUNCTIONS
//  Clean monochrome line icons shared across all screens.
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawHomeIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.6.dp.toPx()
    val roof = Path().apply {
        moveTo(w * 0.5f, h * 0.1f)
        lineTo(w * 0.1f, h * 0.45f)
        lineTo(w * 0.9f, h * 0.45f)
        close()
    }
    drawPath(roof, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawRect(color, Offset(w * 0.2f, h * 0.45f), Size(w * 0.6f, h * 0.45f), style = Stroke(s))
    drawRect(color, Offset(w * 0.38f, h * 0.58f), Size(w * 0.24f, h * 0.32f), style = Stroke(s))
}

private fun DrawScope.drawCalendarIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawRoundRect(color, Offset(w * 0.1f, h * 0.2f), Size(w * 0.8f, h * 0.7f), CornerRadius(w * 0.1f), style = Stroke(s))
    drawLine(color, Offset(w * 0.1f, h * 0.42f), Offset(w * 0.9f, h * 0.42f), s)
    drawLine(color, Offset(w * 0.32f, h * 0.1f), Offset(w * 0.32f, h * 0.3f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.68f, h * 0.1f), Offset(w * 0.68f, h * 0.3f), s, StrokeCap.Round)
}

private fun DrawScope.drawBookIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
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

private fun DrawScope.drawBellIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    val bellPath = Path().apply {
        moveTo(w * 0.15f, h * 0.65f)
        cubicTo(w * 0.15f, h * 0.25f, w * 0.85f, h * 0.25f, w * 0.85f, h * 0.65f)
        lineTo(w * 0.92f, h * 0.73f)
        lineTo(w * 0.08f, h * 0.73f)
        close()
    }
    drawPath(bellPath, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(color, w * 0.06f, Offset(w * 0.5f, h * 0.87f))
    drawLine(color, Offset(w * 0.5f, h * 0.08f), Offset(w * 0.5f, h * 0.2f), s, StrokeCap.Round)

    // Sparkle star on top right (exact visual match)
    val sparkle = Path().apply {
        moveTo(w * 0.82f, h * 0.10f)
        lineTo(w * 0.85f, h * 0.19f)
        lineTo(w * 0.94f, h * 0.22f)
        lineTo(w * 0.85f, h * 0.25f)
        lineTo(w * 0.82f, h * 0.34f)
        lineTo(w * 0.79f, h * 0.25f)
        lineTo(w * 0.70f, h * 0.22f)
        lineTo(w * 0.79f, h * 0.19f)
        close()
    }
    drawPath(sparkle, color)
}

private fun DrawScope.drawBuildingIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    drawRect(color, Offset(w * 0.2f, h * 0.3f), Size(w * 0.6f, h * 0.6f), style = Stroke(s))
    val roofPath = Path().apply {
        moveTo(w * 0.15f, h * 0.3f)
        lineTo(w * 0.5f, h * 0.1f)
        lineTo(w * 0.85f, h * 0.3f)
    }
    drawPath(roofPath, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(color, Offset(w * 0.35f, h * 0.42f), Offset(w * 0.35f, h * 0.82f), s)
    drawLine(color, Offset(w * 0.5f, h * 0.42f), Offset(w * 0.5f, h * 0.82f), s)
    drawLine(color, Offset(w * 0.65f, h * 0.42f), Offset(w * 0.65f, h * 0.82f), s)
}

private fun DrawScope.drawGradCapIcon(color: Color) {
    val w = size.width; val h = size.height
    val s = 1.5.dp.toPx()
    val capPath = Path().apply {
        moveTo(w * 0.5f, h * 0.15f)
        lineTo(w * 0.95f, h * 0.38f)
        lineTo(w * 0.5f, h * 0.55f)
        lineTo(w * 0.05f, h * 0.38f)
        close()
    }
    drawPath(capPath, color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(color, Offset(w * 0.5f, h * 0.38f), Offset(w * 0.5f, h * 0.55f), s * 0.8f)
    val basePath = Path().apply {
        moveTo(w * 0.25f, h * 0.48f)
        cubicTo(w * 0.25f, h * 0.7f, w * 0.75f, h * 0.7f, w * 0.75f, h * 0.48f)
    }
    drawPath(basePath, color, style = Stroke(s, cap = StrokeCap.Round))
    drawLine(color, Offset(w * 0.82f, h * 0.38f), Offset(w * 0.88f, h * 0.65f), s, StrokeCap.Round)
    drawCircle(color, w * 0.04f, Offset(w * 0.88f, h * 0.7f))
}
