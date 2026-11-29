package com.example.studentappgpm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Shared uniform 3-bar hamburger icon button across all 8 screens:
 * Home, Attendance, Notes, Notices, Assignments, College Hub, Curriculum, Profile.
 *
 * Guarantees identical design, size (32.dp touch target, 20.dp width bars, 2.2.dp height,
 * RoundedCornerShape(1.1.dp), 4.dp spacing), stroke/line weight, color (Color(0xFF1E1B4B)),
 * alignment, padding, and position.
 */
@Composable
fun GpmHamburgerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF1E1B4B)
) {
    Box(
        modifier = modifier
            .size(32.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.2.dp)
                    .clip(RoundedCornerShape(1.1.dp))
                    .background(tint)
            )
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.2.dp)
                    .clip(RoundedCornerShape(1.1.dp))
                    .background(tint)
            )
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.2.dp)
                    .clip(RoundedCornerShape(1.1.dp))
                    .background(tint)
            )
        }
    }
}
