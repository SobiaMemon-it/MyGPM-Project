package com.example.studentappgpm.ui.screens.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.BuildConfig
import com.example.studentappgpm.ui.theme.GpmBadgeBg
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmLavenderBorder
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple
import com.example.studentappgpm.ui.theme.GpmTextPrimary
import com.example.studentappgpm.ui.theme.GpmTextSecondary

/**
 * The institution this app serves. Defined once so the About copy cannot drift from
 * itself, and so the name is changed in one place if the college is ever renamed.
 */
private const val COLLEGE_NAME = "Government Polytechnic Mumbai"

/**
 * About MyGPM: what the app is, and who built it.
 *
 * Replaces the blank placeholder that used to sit at this route. The developer credits
 * come from [DEVELOPER_CREDITS], so the list on screen and the list in code cannot drift.
 */
@Composable
fun AboutMyGpmScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GpmLavenderBackground)
            .statusBarsPadding()
    ) {
        AboutTopBar(onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            AppIdentityCard()

            SectionCard(title = "About") {
                Text(
                    text = "MyGPM is the student companion for $COLLEGE_NAME. It brings " +
                        "attendance, notes, notices, assignments, curriculum and college " +
                        "information into one place, so a student can check what is due and what " +
                        "has been announced without visiting several pages or asking around.",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = GpmTextSecondary
                )
            }

            SectionCard(title = "Developers") {
                DEVELOPER_CREDITS.forEachIndexed { index, credit ->
                    if (index > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(GpmLavenderBorder)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    DeveloperRow(credit)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AboutTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "←",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = GpmTextPrimary
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = "About MyGPM",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = GpmTextPrimary
        )
    }
}

@Composable
private fun AppIdentityCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(GpmPrimaryPurple),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "M",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "MyGpm",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = GpmTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Student companion for $COLLEGE_NAME",
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = GpmTextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Version ${BuildConfig.VERSION_NAME}",
                fontSize = 11.5.sp,
                color = GpmTextSecondary
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = GpmTextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun DeveloperRow(credit: DeveloperCredit) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(GpmBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = credit.name.trim().take(1).uppercase(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = GpmPrimaryPurple
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = credit.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GpmTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${credit.role} · ${credit.enrollmentNumber}",
                    fontSize = 12.5.sp,
                    color = GpmTextSecondary
                )
            }
        }

        // Only rendered when supplied, so an entry without profiles still looks finished.
        val links = buildList {
            credit.github?.let { add("GitHub" to it) }
            credit.linkedIn?.let { add("LinkedIn" to it) }
        }
        if (links.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                links.forEach { (label, url) ->
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = GpmPrimaryPurple,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(GpmBadgeBg)
                            .clickable { openLink(context, url) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

private fun openLink(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

