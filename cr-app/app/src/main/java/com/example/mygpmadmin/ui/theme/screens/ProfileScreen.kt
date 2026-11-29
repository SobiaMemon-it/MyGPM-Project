package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold

// =============================================================
// TEACHING ASSIGNMENT MODEL (preserved — same shape as before)
// =============================================================

data class TeachingAssignment(
    val subject: String,
    val className: String,
    val shift: String
)

// Design tokens (reference target, adapted to existing theme)
private val ProfileCardBg = Color(0xFFDCECF6)
private val ScreenNavy = Color(0xFF102B50)
private val ScreenPrimaryText = Color(0xFF172B42)
private val ScreenSecondaryText = Color(0xFF64748B)
private val SubjectCardBg = Color(0xFFFFFFFF)
private val PastelIconBg = Color(0xFFF0EAFB)
private val MetadataBadgeBg = Color(0xFFE5F0F5)

// =============================================================
// STAFF PROFILE SCREEN — redesigned UI only.
// Data source, routes and scaffold behaviour are unchanged.
// =============================================================

@Composable
fun ProfileScreen(
    navController: NavController,
    role: String,
    fullName: String,
    email: String
) {
    // Existing subject list, rendered dynamically. No hardcoding from reference.
    // Assignment management lives on other screens; this screen is read-only.
    val teachingAssignments by remember {
        mutableStateOf(
            listOf(
                TeachingAssignment(
                    subject = "Network Information & Security",
                    className = "TY IT",
                    shift = "First Shift"
                ),
                TeachingAssignment(
                    subject = "Python Programming",
                    className = "TY IT",
                    shift = "First Shift"
                )
            )
        )
    }

    val initial = fullName.firstOrNull()?.uppercase() ?: "M"

    GpmAdminScaffold(
        navController = navController,
        role = role,
        fullName = fullName,
        title = "Profile",
        currentRoute = "profile"
    ) {
        // =====================================================
        // COMPACT PROFILE INFORMATION CARD
        // =====================================================

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(ProfileCardBg)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar with user initial (no photo editing)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(SubjectCardBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = ScreenNavy
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ScreenPrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Staff",
                        style = MaterialTheme.typography.bodySmall,
                        color = ScreenSecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ProfileMetaRow(
                icon = Icons.Default.Email,
                text = formatEmailForDisplay(email)
            )

            Spacer(modifier = Modifier.height(8.dp))

            ProfileMetaRow(
                icon = Icons.Default.School,
                text = "Information Technology"
            )
        }

        // =====================================================
        // ASSIGNED SUBJECTS
        // =====================================================

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Assigned Subjects",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ScreenNavy
                )
                Text(
                    text = teachingAssignments.size.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = ScreenSecondaryText
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                teachingAssignments.forEach { assignment ->
                    TeachingAssignmentCard(assignment = assignment)
                }
            }
        }
    }
}

// =============================================================
// EMAIL DISPLAY FORMATTER (preview-side only, no backend change)
// Backend keeps the lowercase email for auth; UI shows the
// mailbox name uppercased, e.g. ss24if002@gpm.ac.in -> SS24IF002@gpm.ac.in.
// =============================================================

private fun formatEmailForDisplay(email: String): String {
    val trimmed = email.trim()
    val atIndex = trimmed.indexOf('@')
    if (atIndex <= 0) return trimmed.uppercase()
    return trimmed.substring(0, atIndex).uppercase() + trimmed.substring(atIndex)
}

// =============================================================
// PROFILE META ROW (email / department inside profile card)
// =============================================================

@Composable
private fun ProfileMetaRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = ScreenNavy
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = ScreenPrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =============================================================
// TEACHING ASSIGNMENT CARD — compact white card.
// Preserves previous read-only behaviour (no new navigation).
// =============================================================

@Composable
private fun TeachingAssignmentCard(
    assignment: TeachingAssignment,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(22.dp), clip = false)
            .clip(RoundedCornerShape(22.dp))
            .background(SubjectCardBg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(PastelIconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MenuBook,
                contentDescription = null,
                tint = ScreenNavy,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = assignment.subject,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = ScreenPrimaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoChip(
                    icon = Icons.Default.School,
                    text = assignment.className
                )
                InfoChip(
                    icon = Icons.Default.Schedule,
                    text = assignment.shift
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = ScreenSecondaryText.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

// =============================================================
// INFO CHIP (class / shift badge)
// =============================================================

@Composable
private fun InfoChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MetadataBadgeBg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = ScreenNavy
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = ScreenNavy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
