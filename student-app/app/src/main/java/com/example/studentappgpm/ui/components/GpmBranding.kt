package com.example.studentappgpm.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.ui.theme.GpmBadgeBg
import com.example.studentappgpm.ui.theme.GpmDeepNavy
import com.example.studentappgpm.ui.theme.GpmIconTint
import com.example.studentappgpm.ui.theme.GpmLavenderBackground
import com.example.studentappgpm.ui.theme.GpmLavenderBorder
import com.example.studentappgpm.ui.theme.GpmLavenderWave
import com.example.studentappgpm.ui.theme.GpmLavenderWaveLight
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple
import com.example.studentappgpm.ui.theme.GpmRoyalBlue
import com.example.studentappgpm.ui.theme.GpmTextMuted
import com.example.studentappgpm.ui.theme.GpmTextPrimary
import com.example.studentappgpm.ui.theme.GpmTextSecondary

/**
 * Background with soft curved organic lavender waves at top and bottom,
 * precisely matching Page 1, Page 2, Page 3 of the reference PDF.
 */
@Composable
fun GpmWaveBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEBE8FA),
                        Color(0xFFF7F5FD),
                        Color(0xFFFFFFFF),
                        Color(0xFFF3F0FC),
                        Color(0xFFE9E5F9)
                    )
                )
            )
    ) {
        // Decorative background waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top-left wave
            val topPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(width * 0.7f, 0f)
                cubicTo(
                    width * 0.55f, height * 0.08f,
                    width * 0.2f, height * 0.05f,
                    0f, height * 0.16f
                )
                close()
            }
            drawPath(
                path = topPath,
                color = Color(0xFFDCD6F7).copy(alpha = 0.55f)
            )

            // Second soft top wave
            val topPath2 = Path().apply {
                moveTo(0f, 0f)
                lineTo(width * 0.45f, 0f)
                cubicTo(
                    width * 0.35f, height * 0.05f,
                    width * 0.1f, height * 0.04f,
                    0f, height * 0.1f
                )
                close()
            }
            drawPath(
                path = topPath2,
                color = Color(0xFFC9BFEE).copy(alpha = 0.35f)
            )

            // Bottom-right wave
            val bottomPath = Path().apply {
                moveTo(0f, height)
                cubicTo(
                    width * 0.25f, height * 0.94f,
                    width * 0.65f, height * 0.96f,
                    width, height * 0.82f
                )
                lineTo(width, height)
                close()
            }
            drawPath(
                path = bottomPath,
                color = Color(0xFFDCD6F7).copy(alpha = 0.6f)
            )

            // Deep bottom wave
            val bottomPath2 = Path().apply {
                moveTo(0f, height)
                cubicTo(
                    width * 0.3f, height * 0.96f,
                    width * 0.7f, height * 0.98f,
                    width, height * 0.88f
                )
                lineTo(width, height)
                close()
            }
            drawPath(
                path = bottomPath2,
                color = Color(0xFFC4B8EB).copy(alpha = 0.5f)
            )
        }

        content()
    }
}

/**
 * Detailed vector rendering of the Official MyGPM Logo Emblem.
 * Faithfully mirrors the design in PDF Page 1:
 * - Circular orbit ring with upper right sparkle star
 * - Graduation cap perched above "GPM"
 * - Royal blue "GPM" typography
 * - College building silhouette with pillars and windows
 * - Open book base spread out like wings
 */
@Composable
fun GpmEmblemLogo(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 190.dp
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        val royalBlue = Color(0xFF0D47A1)
        val deepBlue = Color(0xFF082B66)
        val lightBlue = Color(0xFF1976D2)
        val skyBlue = Color(0xFF42A5F5)

        // 1. Outer Arc / Ring
        val arcStrokeWidth = w * 0.038f
        drawArc(
            color = royalBlue,
            startAngle = 145f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.08f),
            size = Size(w * 0.84f, h * 0.84f),
            style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round)
        )

        // 2. Star at top-right of orbit
        val starCx = w * 0.86f
        val starCy = h * 0.22f
        val starR = w * 0.035f
        val starPath = Path().apply {
            moveTo(starCx, starCy - starR * 1.5f)
            lineTo(starCx + starR * 0.4f, starCy - starR * 0.4f)
            lineTo(starCx + starR * 1.5f, starCy)
            lineTo(starCx + starR * 0.4f, starCy + starR * 0.4f)
            lineTo(starCx, starCy + starR * 1.5f)
            lineTo(starCx - starR * 0.4f, starCy + starR * 0.4f)
            lineTo(starCx - starR * 1.5f, starCy)
            lineTo(starCx - starR * 0.4f, starCy - starR * 0.4f)
            close()
        }
        drawPath(starPath, color = royalBlue)

        // Small secondary accent star dot
        drawCircle(
            color = royalBlue,
            radius = starR * 0.35f,
            center = Offset(w * 0.82f, h * 0.29f)
        )

        // 3. Graduation Mortarboard Cap (Top)
        val capPath = Path().apply {
            moveTo(cx, h * 0.22f)
            lineTo(cx + w * 0.17f, h * 0.27f)
            lineTo(cx, h * 0.32f)
            lineTo(cx - w * 0.17f, h * 0.27f)
            close()
        }
        drawPath(capPath, color = deepBlue)

        // Mortarboard skullcap under diamond
        val skullCapPath = Path().apply {
            moveTo(cx - w * 0.08f, h * 0.295f)
            cubicTo(
                cx - w * 0.06f, h * 0.35f,
                cx + w * 0.06f, h * 0.35f,
                cx + w * 0.08f, h * 0.295f
            )
            close()
        }
        drawPath(skullCapPath, color = royalBlue)

        // Cap tassel
        val tasselPath = Path().apply {
            moveTo(cx, h * 0.27f)
            lineTo(cx + w * 0.16f, h * 0.33f)
            lineTo(cx + w * 0.17f, h * 0.38f)
        }
        drawPath(
            tasselPath,
            color = skyBlue,
            style = Stroke(width = w * 0.015f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = skyBlue,
            radius = w * 0.012f,
            center = Offset(cx + w * 0.17f, h * 0.38f)
        )

        // 4. "GPM" Letters Silhouette
        // Letter 'G'
        val gPath = Path().apply {
            moveTo(cx - w * 0.18f, h * 0.38f)
            cubicTo(
                cx - w * 0.32f, h * 0.38f,
                cx - w * 0.34f, h * 0.54f,
                cx - w * 0.18f, h * 0.54f
            )
            lineTo(cx - w * 0.18f, h * 0.46f)
            lineTo(cx - w * 0.23f, h * 0.46f)
        }
        drawPath(
            gPath,
            color = deepBlue,
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Square, join = StrokeJoin.Round)
        )

        // Letter 'P'
        val pPath = Path().apply {
            moveTo(cx - w * 0.06f, h * 0.54f)
            lineTo(cx - w * 0.06f, h * 0.38f)
            cubicTo(
                cx + w * 0.06f, h * 0.38f,
                cx + w * 0.06f, h * 0.46f,
                cx - w * 0.06f, h * 0.46f
            )
        }
        drawPath(
            pPath,
            color = deepBlue,
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Square, join = StrokeJoin.Round)
        )

        // Letter 'M'
        val mPath = Path().apply {
            moveTo(cx + w * 0.10f, h * 0.54f)
            lineTo(cx + w * 0.10f, h * 0.38f)
            lineTo(cx + w * 0.19f, h * 0.47f)
            lineTo(cx + w * 0.28f, h * 0.38f)
            lineTo(cx + w * 0.28f, h * 0.54f)
        }
        drawPath(
            mPath,
            color = deepBlue,
            style = Stroke(width = w * 0.042f, cap = StrokeCap.Square, join = StrokeJoin.Round)
        )

        // 5. College Building Silhouette in the center
        val bldgY = h * 0.52f
        val bldgW = w * 0.36f
        val bldgH = h * 0.14f

        // Central tower
        drawRect(
            color = royalBlue,
            topLeft = Offset(cx - w * 0.07f, bldgY - h * 0.025f),
            size = Size(w * 0.14f, bldgH + h * 0.025f)
        )
        // Pediment over central tower
        val pedimentPath = Path().apply {
            moveTo(cx - w * 0.08f, bldgY - h * 0.025f)
            lineTo(cx, bldgY - h * 0.055f)
            lineTo(cx + w * 0.08f, bldgY - h * 0.025f)
            close()
        }
        drawPath(pedimentPath, color = deepBlue)

        // Side wings
        drawRect(
            color = lightBlue.copy(alpha = 0.9f),
            topLeft = Offset(cx - bldgW / 2f, bldgY),
            size = Size(bldgW, bldgH)
        )

        // Building columns / windows
        val colCount = 6
        val colSpacing = bldgW / (colCount + 1)
        for (i in 1..colCount) {
            val colX = (cx - bldgW / 2f) + i * colSpacing
            drawLine(
                color = Color.White.copy(alpha = 0.8f),
                start = Offset(colX, bldgY + h * 0.02f),
                end = Offset(colX, bldgY + bldgH - h * 0.01f),
                strokeWidth = w * 0.012f
            )
        }

        // Small "GPM" text box on tower
        drawRect(
            color = Color.White,
            topLeft = Offset(cx - w * 0.045f, bldgY - h * 0.015f),
            size = Size(w * 0.09f, h * 0.018f)
        )

        // Flanking trees
        drawCircle(
            color = royalBlue,
            radius = w * 0.028f,
            center = Offset(cx + bldgW / 2f + w * 0.025f, bldgY + bldgH * 0.6f)
        )
        drawCircle(
            color = royalBlue,
            radius = w * 0.028f,
            center = Offset(cx - bldgW / 2f - w * 0.025f, bldgY + bldgH * 0.6f)
        )

        // 6. Open Book at the base
        val bookY = h * 0.67f
        val leftPage = Path().apply {
            moveTo(cx, bookY + h * 0.04f)
            cubicTo(
                cx - w * 0.15f, bookY + h * 0.01f,
                cx - w * 0.35f, bookY - h * 0.02f,
                cx - w * 0.44f, bookY + h * 0.06f
            )
            cubicTo(
                cx - w * 0.35f, bookY + h * 0.04f,
                cx - w * 0.15f, bookY + h * 0.07f,
                cx, bookY + h * 0.09f
            )
            close()
        }
        drawPath(leftPage, color = royalBlue)

        val rightPage = Path().apply {
            moveTo(cx, bookY + h * 0.04f)
            cubicTo(
                cx + w * 0.15f, bookY + h * 0.01f,
                cx + w * 0.35f, bookY - h * 0.02f,
                cx + w * 0.44f, bookY + h * 0.06f
            )
            cubicTo(
                cx + w * 0.35f, bookY + h * 0.04f,
                cx + w * 0.15f, bookY + h * 0.07f,
                cx, bookY + h * 0.09f
            )
            close()
        }
        drawPath(rightPage, color = royalBlue)

        // Book lower spine / pages layer
        val spinePath = Path().apply {
            moveTo(cx - w * 0.38f, bookY + h * 0.09f)
            cubicTo(
                cx - w * 0.18f, bookY + h * 0.07f,
                cx + w * 0.18f, bookY + h * 0.07f,
                cx + w * 0.38f, bookY + h * 0.09f
            )
        }
        drawPath(
            spinePath,
            color = deepBlue,
            style = Stroke(width = w * 0.016f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Complete Branding block with Logo, "MY GPM", "STUDENT APP", "LEARN • CONNECT • GROW".
 */
@Composable
fun GpmBrandingHeader(
    modifier: Modifier = Modifier,
    logoSize: Dp = 190.dp
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GpmEmblemLogo(sizeDp = logoSize)

        Spacer(modifier = Modifier.height(28.dp))

        // "MY GPM"
        Text(
            text = "M Y   G P M",
            color = Color(0xFF0D47A1),
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 4.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // "— STUDENT APP —"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            HorizontalDivider(
                modifier = Modifier.width(36.dp),
                thickness = 1.2.dp,
                color = Color(0xFF475569)
            )
            Text(
                text = "  S T U D E N T   A P P  ",
                color = Color(0xFF334155),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
            HorizontalDivider(
                modifier = Modifier.width(36.dp),
                thickness = 1.2.dp,
                color = Color(0xFF475569)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // "LEARN • CONNECT • GROW"
        Text(
            text = "L E A R N   •   C O N N E C T   •   G R O W",
            color = Color(0xFF64748B),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.5.sp
        )
    }
}

/**
 * Floating decorative academic stickers for the Login and Details screens
 * matching Page 2: Mortarboard, Book, Calendar, Bell, Sparkles.
 */
@Composable
fun FloatingAcademicIconsOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "floating_icons")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_offset"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Top Left - Graduation Cap
        AcademicSticker(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 36.dp, y = 50.dp + floatOffset.dp),
            symbol = "🎓",
            tint = Color(0xFF7C6CE6)
        )

        // 2. Top Right - Open Book
        AcademicSticker(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-36).dp, y = 55.dp - floatOffset.dp),
            symbol = "📖",
            tint = Color(0xFF7C6CE6)
        )

        // 3. Mid Left - Calendar
        AcademicSticker(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 24.dp, y = (-100).dp + floatOffset.dp),
            symbol = "📅",
            tint = Color(0xFF9080F0)
        )

        // 4. Mid Right - Bell Notification
        AcademicSticker(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-24).dp, y = (-95).dp - floatOffset.dp),
            symbol = "🔔",
            tint = Color(0xFF9080F0)
        )

        // 5. Scattered Sparkles
        SparkleParticle(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 20.dp, y = 140.dp)
        )
        SparkleParticle(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-20).dp, y = 135.dp)
        )
        SparkleParticle(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-16).dp, y = 140.dp)
        )
    }
}

@Composable
private fun AcademicSticker(
    modifier: Modifier = Modifier,
    symbol: String,
    tint: Color
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontSize = 20.sp
        )
    }
}

@Composable
private fun SparkleParticle(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(14.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.width / 2f
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.3f, cy - r * 0.3f)
            lineTo(cx + r, cy)
            lineTo(cx + r * 0.3f, cy + r * 0.3f)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.3f, cy + r * 0.3f)
            lineTo(cx - r, cy)
            lineTo(cx - r * 0.3f, cy - r * 0.3f)
            close()
        }
        drawPath(path, color = Color(0xFFC4B8EB).copy(alpha = 0.7f))
    }
}

/**
 * Brand title "MyGPM" with the graduation mortarboard on top of 'M' and building below,
 * exactly matching Page 2 header.
 */
@Composable
fun MyGpmAppTitleHeader(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text(
                    text = "My",
                    color = Color(0xFF1E1B4B),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "GP",
                    color = Color(0xFF1E1B4B),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "M",
                    color = GpmPrimaryPurple,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Mortarboard tilted on the 'M'
            Text(
                text = "🎓",
                fontSize = 22.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 10.dp, y = (-2).dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Cute mini building icon
        Text(
            text = "🏛️",
            fontSize = 18.sp,
            color = GpmPrimaryPurple
        )
    }
}
