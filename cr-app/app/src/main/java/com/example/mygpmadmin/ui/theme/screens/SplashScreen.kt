package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Palette, taken from the supplied artwork and the staff mark.
private val Navy = Color(0xFF0D2345)
private val Violet = Color(0xFF6C4CE8)
private val Blue = Color(0xFF1976D2)
private val Mint = Color(0xFF27B98A)
private val Coral = Color(0xFFF05B68)
private val Yellow = Color(0xFFF2AA2B)
private val SoftLavender = Color(0xFFE9E4FF)

/** The layout is authored in this space and scaled to the device from it. */
private const val ART_WIDTH = 360f

/** The mark is drawn in its own 512 unit space, then placed by the outer transform. */
private const val MARK_SPACE = 512f

private const val FADE_IN_MS = 520
private const val HOLD_MS = 620L
private const val FADE_OUT_MS = 380

/**
 * Staff splash.
 *
 * Deliberately has no progress loader: the artwork's four coloured dots are a loading
 * indicator, and there is no real work here to report, so showing one would be theatre. The
 * screen instead fades its content in, holds, and fades out, which is the whole transition
 * into the dashboard.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val fade = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        fade.animateTo(
            targetValue = 1f,
            animationSpec = tween(FADE_IN_MS, easing = FastOutSlowInEasing)
        )
        delay(HOLD_MS)
        // Faded out before navigating so the dashboard is never cut in over a still-visible
        // splash, which is what made the old version feel like a hard cut.
        fade.animateTo(
            targetValue = 0f,
            animationSpec = tween(FADE_OUT_MS, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .alpha(fade.value)
    ) {
        val unit: Float = maxWidth.value / ART_WIDTH
        fun dp(value: Float): Dp = (value * unit).dp
        fun sp(value: Float): TextUnit = (value * unit).sp

        // Ambient discs and the two faint rings behind the mark.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.width / ART_WIDTH

            drawCircle(Violet.copy(alpha = 0.25f), 120f * u, Offset(320f * u, 80f * u))
            drawCircle(Blue.copy(alpha = 0.2f), 150f * u, Offset(30f * u, 720f * u))
            drawCircle(Mint.copy(alpha = 0.15f), 70f * u, Offset(300f * u, 690f * u))
            drawCircle(
                color = SoftLavender.copy(alpha = 0.12f),
                radius = 150f * u,
                center = Offset(180f * u, 320f * u),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * u)
            )
            drawCircle(
                color = SoftLavender.copy(alpha = 0.07f),
                radius = 200f * u,
                center = Offset(180f * u, 320f * u),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * u)
            )
        }

        // The staff mark, placed and scaled as the artwork places it: 0.6 of the 512 box.
        StaffMark(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = dp(26.4f), y = dp(166.4f))
                .size(width = dp(307.2f), height = dp(307.2f))
        )

        // Wordmark: "GPM" in the serif face, " Staff" in the light sans, as in the design.
        SplashWordmark(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = dp(468f))
                .fillMaxWidth(),
            fontSize = sp(40f)
        )

        // Short accent bar under the wordmark.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = dp(160f), y = dp(520f))
                .width(dp(40f))
                .height(dp(4f))
                .clip(RoundedCornerShape(2.dp))
                .background(Violet)
        )

        Spacer(modifier = Modifier.height(dp(1f)))

        Text(
            text = "Government Polytechnic Mumbai",
            fontSize = sp(11f),
            letterSpacing = sp(1.2f),
            fontFamily = FontFamily.SansSerif,
            color = SoftLavender.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = dp(741f))
                .fillMaxWidth()
        )
    }
}

/**
 * "GPM Staff" as two separately styled runs. One Text cannot carry two families, so they
 * are measured and drawn together and centred as a single visual line.
 */
@Composable
private fun SplashWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit
) {
    val textMeasurer = rememberTextMeasurer()
    val gpm = remember { AnnotatedString("GPM") }
    val staff = remember { AnnotatedString(" Staff") }
    val gpmStyle = TextStyle(
        color = Color.White,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold
    )
    val staffStyle = TextStyle(
        color = SoftLavender,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium
    )

    Canvas(modifier = modifier.height(52.dp)) {
        val a = textMeasurer.measure(gpm, style = gpmStyle.copy(fontSize = fontSize))
        val b = textMeasurer.measure(staff, style = staffStyle.copy(fontSize = fontSize))

        val total = a.size.width + b.size.width
        val x = (size.width - total) / 2f
        val top = (size.height - maxOf(a.size.height, b.size.height)) / 2f

        drawText(a, topLeft = Offset(x, top))
        drawText(b, topLeft = Offset(x + a.size.width, top))
    }
}

/**
 * The four-tile staff mark, drawn as vectors so it stays crisp at any screen size.
 */
@Composable
private fun StaffMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val k = size.width / MARK_SPACE
        fun u(value: Float): Float = value * k

        // Each tile is a 120 unit square with three 12 unit corners and one 60 unit outer
        // corner. That is simply the union of a uniformly rounded body and a quarter disc
        // at the outer corner, so both are filled with the same colour and the silhouette
        // falls out of the overlap. No masking needed.
        fun tile(x0: Float, y0: Float, colour: Color, outer: Int) {
            drawRoundRect(
                color = colour,
                topLeft = Offset(u(x0), u(y0)),
                size = Size(u(120f), u(120f)),
                cornerRadius = CornerRadius(u(12f), u(12f))
            )
            val start = when (outer) {
                TOP_LEFT -> 180f
                TOP_RIGHT -> 270f
                BOTTOM_RIGHT -> 0f
                else -> 90f
            }
            val arcStart = when (outer) {
                TOP_LEFT -> Offset(u(x0), u(y0 + 60f))
                TOP_RIGHT -> Offset(u(x0 + 60f), u(y0))
                BOTTOM_RIGHT -> Offset(u(x0 + 120f), u(y0 + 60f))
                else -> Offset(u(x0 + 60f), u(y0 + 120f))
            }
            drawPath(
                path = Path().apply {
                    moveTo(arcStart.x, arcStart.y)
                    arcTo(
                        rect = Rect(u(x0), u(y0), u(x0 + 120f), u(y0 + 120f)),
                        startAngleDegrees = start,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false
                    )
                    close()
                },
                color = colour
            )
        }

        tile(130f, 130f, Blue, TOP_LEFT)
        tile(262f, 130f, Mint, TOP_RIGHT)
        tile(130f, 262f, Coral, BOTTOM_LEFT)
        tile(262f, 262f, Yellow, BOTTOM_RIGHT)

        // Centre medallion: navy field, white face, violet person glyph.
        drawCircle(Navy, u(56f), Offset(u(256f), u(256f)))
        drawCircle(Color.White, u(42f), Offset(u(256f), u(256f)))
        drawCircle(Violet, u(11f), Offset(u(256f), u(243f)))
        drawPath(
            path = Path().apply {
                moveTo(u(234f), u(278f))
                lineTo(u(234f), u(269f))
                quadraticTo(u(234f), u(259f), u(256f), u(259f))
                quadraticTo(u(278f), u(259f), u(278f), u(269f))
                lineTo(u(278f), u(278f))
                close()
            },
            color = Violet
        )
    }
}

private const val TOP_LEFT = 0
private const val TOP_RIGHT = 1
private const val BOTTOM_RIGHT = 2
private const val BOTTOM_LEFT = 3


