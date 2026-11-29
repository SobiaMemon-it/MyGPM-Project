package com.example.studentappgpm.ui.screens.placeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple
import com.example.studentappgpm.ui.theme.GpmTextMuted
import com.example.studentappgpm.ui.theme.GpmTextPrimary

/**
 * Minimal placeholder destination screen for non-dashboard destinations:
 * - Attendance
 * - Notes
 * - Notices
 * - Assignments
 * - College Hub
 * - Curriculum
 * - Profile
 *
 * Provides minimal UI to ensure all dashboard interactions & bottom bar items
 * are fully navigable and can return back to the Dashboard screen.
 */
@Composable
fun PlaceholderDestinationScreen(
    title: String,
    icon: String,
    onBackToDashboard: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GpmLavenderBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEDE9FE)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, fontSize = 32.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = GpmTextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Screen destination ready. UI will be developed in a future milestone.",
                fontSize = 13.sp,
                color = GpmTextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onBackToDashboard,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GpmPrimaryPurple,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "← Back to Dashboard",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
