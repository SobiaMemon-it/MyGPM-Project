package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mygpmadmin.data.repository.StaffSession
import com.example.mygpmadmin.ui.theme.screens.login.LoginViewModel

// Palette, taken from the supplied artwork and the staff mark.
private val Bg = Color(0xFFF7F8FC)
private val Navy = Color(0xFF0D2345)
private val Violet = Color(0xFF6C4CE8)
private val Blue = Color(0xFF1976D2)
private val Mint = Color(0xFF27B98A)
private val Coral = Color(0xFFF05B68)
private val Yellow = Color(0xFFF2AA2B)
private val SoftLavender = Color(0xFFE9E4FF)
private val White = Color(0xFFFFFFFF)
private val Placeholder = Color(0xFF7A8494)
private val ErrorTint = Color(0xFFE8A8A8)
private val ErrorSurface = Color(0xFFFFEDED)

/** The layout is authored in this space and scaled to the device from it. */
private const val ART_WIDTH = 360f
private const val MARK_SPACE = 512f

/**
 * Staff login, rebuilt to the supplied artwork: a navy curved header carrying the staff
 * mark, then exactly three elements on a light field.
 *
 * Behaviour is unchanged from the previous screen. The same ViewModel callbacks drive the
 * fields, both field errors and the general error are still surfaced, the password stays
 * masked, and the button is disabled while a sign-in is in flight.
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onAuthenticated: (StaffSession) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    val submit = {
        focusManager.clearFocus()
        viewModel.login(onAuthenticated)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
    ) {
        val unit: Float = maxWidth.value / ART_WIDTH
        fun dp(value: Float): Dp = (value * unit).dp
        fun sp(value: Float): TextUnit = (value * unit).sp

        // Navy header wave with its two soft discs and one faint ring.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.width / ART_WIDTH

            val wave = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, 250f * u)
                quadraticTo(180f * u, 310f * u, 0f, 250f * u)
                close()
            }
            drawPath(wave, Navy)

            drawCircle(Violet.copy(alpha = 0.25f), 100f * u, Offset(310f * u, 30f * u))
            drawCircle(Blue.copy(alpha = 0.2f), 70f * u, Offset(30f * u, 160f * u))
            drawCircle(
                color = SoftLavender.copy(alpha = 0.12f),
                radius = 88f * u,
                center = Offset(180f * u, 125f * u),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * u)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // The staff mark, placed and scaled as the artwork places it.
            StaffMark(
                modifier = Modifier
                    .padding(start = dp(52f), top = dp(0f))
                    .size(width = dp(256f), height = dp(256f))
            )

            // Vertical gaps below the mark are taken from the artwork's own coordinates so
            // the three elements land where the design places them:
            //   mark 0..256, field one 350..404, field two 424..478, button 506..560
            Spacer(modifier = Modifier.height(dp(94f)))

            StaffField(
                value = uiState.email,
                onValueChange = viewModel::onEmailChanged,
                placeholder = "Email address",
                unit = unit,
                isError = uiState.emailError != null,
                errorMessage = uiState.emailError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )

            Spacer(modifier = Modifier.height(dp(20f)))

            StaffField(
                value = uiState.password,
                onValueChange = viewModel::onPasswordChanged,
                placeholder = "Password",
                unit = unit,
                isPassword = true,
                isError = uiState.passwordError != null,
                errorMessage = uiState.passwordError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )

            if (uiState.generalError != null) {
                Spacer(modifier = Modifier.height(dp(16f)))
                Text(
                    text = uiState.generalError.orEmpty(),
                    color = Color(0xFFF05B68),
                    fontSize = sp(13f),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = dp(28f))
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(dp(12f)))
                        .background(ErrorSurface)
                        .padding(horizontal = dp(14f), vertical = dp(11f))
                )
            }

            Spacer(modifier = Modifier.height(dp(28f)))

            StaffLoginButton(
                unit = unit,
                isLoading = uiState.isLoading,
                onClick = submit
            )
        }
    }
}

@Composable
private fun StaffField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    unit: Float,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    isError: Boolean = false,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var focused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> ErrorTint
            focused -> Violet
            else -> SoftLavender
        },
        animationSpec = tween(160),
        label = "staffFieldBorder"
    )

    fun dp(value: Float): Dp = (value * unit).dp
    fun sp(value: Float): TextUnit = (value * unit).sp

    Column(
        modifier = modifier
            .padding(horizontal = dp(28f))
            .fillMaxWidth()
    ) {
        Box {
            // The artwork shows a soft ring around the field it has focus on.
            if (focused && !isError) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(dp(17f)))
                        .border(dp(3f), SoftLavender, RoundedCornerShape(dp(17f)))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dp(54f))
                    .clip(RoundedCornerShape(dp(15f)))
                    .background(if (isError) ErrorSurface else White)
                    .border(dp(1.5f), borderColor, RoundedCornerShape(dp(15f)))
                    .padding(horizontal = dp(18f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = sp(15f),
                            fontFamily = FontFamily.SansSerif,
                            color = Placeholder
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused },
                        textStyle = TextStyle(
                            fontSize = sp(15f),
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.SansSerif,
                            color = Navy
                        ),
                        visualTransformation = if (isPassword && !passwordVisible) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        cursorBrush = SolidColor(Violet),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        singleLine = true
                    )
                }

                if (isPassword) {
                    Spacer(modifier = Modifier.width(dp(8f)))
                    StaffEyeIcon(
                        unit = unit,
                        isHidden = !passwordVisible,
                        onClick = { passwordVisible = !passwordVisible }
                    )
                }
            }
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(dp(6f)))
            Text(
                text = errorMessage,
                color = Color(0xFFF05B68),
                fontSize = sp(11f)
            )
        }
    }
}

@Composable
private fun StaffLoginButton(
    unit: Float,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    fun dp(value: Float): Dp = (value * unit).dp
    fun sp(value: Float): TextUnit = (value * unit).sp

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .padding(horizontal = dp(28f))
            .fillMaxWidth()
            .height(dp(54f))
            .clip(RoundedCornerShape(dp(16f)))
            .background(if (isLoading) Violet.copy(alpha = 0.7f) else Violet)
            .clickable(
                interactionSource = interaction,
                indication = null,
                // Disabled while signing in so a slow network cannot queue duplicates.
                enabled = !isLoading,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(dp(20f)),
                color = White,
                strokeWidth = dp(2f)
            )
        } else {
            Text(
                text = "Login",
                fontSize = sp(16f),
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif,
                color = White
            )
        }
    }
}

/** The four-tile staff mark, drawn as vectors so it stays crisp at any screen size. */
@Composable
private fun StaffMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val k = size.width / MARK_SPACE
        fun u(value: Float): Float = value * k

        // A tile is a 120 unit square with three 12 unit corners and one 60 unit outer
        // corner: the union of a rounded body and a quarter disc, both in the same colour.
        fun tile(x0: Float, y0: Float, colour: Color, start: Float, arcStart: Offset) {
            drawRoundRect(
                color = colour,
                topLeft = Offset(u(x0), u(y0)),
                size = Size(u(120f), u(120f)),
                cornerRadius = CornerRadius(u(12f), u(12f))
            )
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

        tile(130f, 130f, Blue, 180f, Offset(u(130f), u(190f)))
        tile(262f, 130f, Mint, 270f, Offset(u(322f), u(130f)))
        tile(130f, 262f, Coral, 90f, Offset(u(190f), u(382f)))
        tile(262f, 262f, Yellow, 0f, Offset(u(382f), u(322f)))

        drawCircle(Navy, u(56f), Offset(u(256f), u(256f)))
        drawCircle(White, u(42f), Offset(u(256f), u(256f)))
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

/** Show/hide control, drawn with a bar across it while the password is hidden. */
@Composable
private fun StaffEyeIcon(unit: Float, isHidden: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(unit.dp * 24f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(unit.dp * 20f)) {
            val s = size.width / 20f
            fun u(v: Float) = v * s
            drawOval(
                color = Placeholder,
                topLeft = Offset(u(0f), u(3.5f)),
                size = Size(u(20f), u(13f)),
                style = androidx.compose.ui.graphics.drawscope.Stroke(u(1.6f))
            )
            drawCircle(Placeholder, u(2.6f), Offset(u(10f), u(10f)))
            if (isHidden) {
                drawLine(
                    color = Placeholder,
                    start = Offset(u(2f), u(2f)),
                    end = Offset(u(18f), u(18f)),
                    strokeWidth = u(1.6f),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
    }
}

