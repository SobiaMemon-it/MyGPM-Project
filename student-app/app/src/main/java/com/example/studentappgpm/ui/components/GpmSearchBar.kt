package com.example.studentappgpm.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple

/**
 * Shared, reusable search UI components for the MyGPM Student App.
 *
 * These composables guarantee a visually CONSISTENT search experience
 * across every screen that supports search (Home, Notes, Notices,
 * Assignments, Curriculum, College Hub).
 *
 * Usage:
 * 1. Place [GpmSearchIconButton] in the header row of the screen.
 * 2. Place [GpmSearchBar] below the header, wrapped in AnimatedVisibility
 *    controlled by `isSearchActive`.
 *
 * Design tokens (do not diverge from these in individual screens):
 * - Icon button: 36dp circle, canvas-drawn magnifying glass
 * - Search bar: 12dp rounded corners, white bg, purple border (0.4α),
 *   14dp horizontal / 9dp vertical padding, 13sp text, purple cursor
 */

// ─────────────────────────────────────────────────────────────────────────────
//  SEARCH ICON BUTTON
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Consistent search icon button used in every screen header.
 *
 * @param isActive Whether search mode is currently active.
 * @param onClick Callback when the button is tapped.
 */
@Composable
fun GpmSearchIconButton(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isActive) Color(0xFFEDE9FE) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            drawGpmSearchIcon(if (isActive) GpmPrimaryPurple else Color(0xFF1E1B4B))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SEARCH BAR
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Consistent expandable search bar used across all searchable screens.
 *
 * Wrap this composable inside [AnimatedVisibility] controlled by `isSearchActive`.
 *
 * @param isVisible       Whether the search bar should be shown (drives AnimatedVisibility).
 * @param query           Current search query text.
 * @param onQueryChange   Callback when the user types.
 * @param onClearQuery    Callback to clear the query (also called when "✕" is tapped).
 * @param placeholderText Hint text shown when [query] is empty.
 */
@Composable
fun GpmSearchBar(
    isVisible: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, GpmPrimaryPurple.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Leading search icon
                Canvas(modifier = Modifier.size(16.dp)) {
                    drawGpmSearchIcon(GpmPrimaryPurple)
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Text field with placeholder
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholderText,
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 13.sp,
                            color = Color(0xFF1E1B4B),
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(GpmPrimaryPurple),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Clear button
                if (query.isNotEmpty()) {
                    Text(
                        text = "✕",
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier
                            .clickable(onClick = onClearQuery)
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  CANVAS-DRAWN SEARCH ICON (shared drawing routine)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Draws a magnifying glass icon at the current canvas size.
 * Used by both [GpmSearchIconButton] and [GpmSearchBar].
 *
 * @param color The stroke color for the icon.
 */
fun DrawScope.drawGpmSearchIcon(color: Color) {
    val w = size.width
    val h = size.height
    val strokePx = w * 0.12f
    val circleRadius = w * 0.32f
    val circleCenter = Offset(w * 0.42f, h * 0.42f)

    // Magnifying glass circle
    drawCircle(
        color = color,
        radius = circleRadius,
        center = circleCenter,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )

    // Handle line
    val handleStart = Offset(
        circleCenter.x + circleRadius * 0.7f,
        circleCenter.y + circleRadius * 0.7f
    )
    val handleEnd = Offset(w * 0.9f, h * 0.9f)
    drawLine(
        color = color,
        start = handleStart,
        end = handleEnd,
        strokeWidth = strokePx * 1.1f,
        cap = StrokeCap.Round
    )
}
