package com.example.studentappgpm.ui.screens.login

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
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
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.StudentProfileSetup
import com.example.studentappgpm.R

// Palette, taken from the supplied artwork.
private val Bg = Color(0xFFF8F7FD)
private val Purple = Color(0xFF5C4FE5)
private val PurpleLight = Color(0xFF7B6FF0)
private val PurpleDark = Color(0xFF4838D1)
private val Ring = Color(0xFFEDE9FE)
private val White = Color(0xFFFFFFFF)
private val TextPrimary = Color(0xFF1A1836)
private val TextSecondary = Color(0xFF6E6B87)
private val TextMuted = Color(0xFF8C86A8)
private val FieldBorder = Color(0xFFE8E5F5)
private val ErrorTint = Color(0xFFFCA5A5)
private val ErrorSurface = Color(0xFFFEF2F2)

/** The layout is authored in this space and scaled to the device from it. */
private const val ART_WIDTH = 360f

/**
 * Student login, rebuilt to the supplied artwork.
 *
 * Behaviour is unchanged from the previous screen: the same ViewModel callbacks drive the
 * fields, the same three error messages are shown, the password stays masked until the eye
 * is tapped, and the button is disabled while a sign-in is in flight.
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onAuthenticated: (StudentContext) -> Unit,
    onProfileSetupRequired: (StudentProfileSetup) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    val submit = {
        focusManager.clearFocus()
        viewModel.login(
            onAuthenticated = onAuthenticated,
            onProfileSetupRequired = onProfileSetupRequired
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
    ) {
        val unit: Float = maxWidth.value / ART_WIDTH
        fun dp(value: Float): Dp = (value * unit).dp
        fun sp(value: Float): TextUnit = (value * unit).sp

        // Backdrop: the purple header wave with its two decorative discs.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.width / ART_WIDTH

            val wave = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, 230f * u)
                quadraticTo(180f * u, 290f * u, 0f, 230f * u)
                close()
            }
            drawPath(wave, Purple)

            drawCircle(PurpleLight.copy(alpha = 0.35f), 100f * u, Offset(310f * u, 30f * u))
            drawCircle(PurpleDark.copy(alpha = 0.5f), 70f * u, Offset(30f * u, 150f * u))
        }

Column(
            modifier = Modifier
                .fillMaxSize()
                // Insets come before verticalScroll on purpose. Applied after it they
                // would only pad the end of the scrollable content, leaving the viewport
                // itself running under the navigation bar, so the college footer still
                // sat behind the gesture pill.
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(bottom = dp(24f)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(dp(28f)))

// The brand mark, transparent-backed so it sits directly on the purple header
            // wave with no plate edge. Sized so the ink reads at roughly the same visual
            // weight the old 184dp seal had.
            Image(
                painter = painterResource(R.drawable.brand_mark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(dp(168f))
            )

            Spacer(modifier = Modifier.height(dp(84f)))

            Text(
                text = "Welcome back",
                fontSize = sp(26f),
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif,
                color = TextPrimary,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(horizontal = dp(28f))
            )

            Spacer(modifier = Modifier.height(dp(6f)))

            Text(
                text = "Log in to continue to MyGpm",
                fontSize = sp(14f),
                fontFamily = FontFamily.SansSerif,
                color = TextSecondary,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(horizontal = dp(28f))
            )

            Spacer(modifier = Modifier.height(dp(34f)))

            LoginField(
                value = uiState.userIdInput,
                onValueChange = viewModel::onUserIdChanged,
                label = "Enrollment number",
                placeholder = "Enter enrollment number",
                unit = unit,
                isError = uiState.userIdError != null,
                errorMessage = uiState.userIdError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters
                ),
                leadingIcon = { IdCardIcon(unit = unit, tint = Purple) }
            )

            Spacer(modifier = Modifier.height(dp(22f)))

            LoginField(
                value = uiState.passwordInput,
                onValueChange = viewModel::onPasswordChanged,
                label = "Password",
                placeholder = "Enter password",
                unit = unit,
                isPassword = true,
                isError = uiState.passwordError != null,
                errorMessage = uiState.passwordError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                leadingIcon = { LockIcon(unit = unit, tint = TextMuted) }
            )

            if (uiState.generalError != null) {
                Spacer(modifier = Modifier.height(dp(16f)))
                Row(
                    modifier = Modifier
                        .padding(horizontal = dp(28f))
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(dp(12f)))
                        .background(ErrorSurface)
                        .padding(horizontal = dp(14f), vertical = dp(11f)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "⚠️", fontSize = sp(15f))
                    Spacer(modifier = Modifier.width(dp(8f)))
                    Text(
                        text = uiState.generalError.orEmpty(),
                        color = Color(0xFFEF4444),
                        fontSize = sp(13f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(dp(36f)))

            LoginButton(
                unit = unit,
                isLoading = uiState.isLoading,
                onClick = submit
            )

            // Was 96dp, which existed only to push the college name to the very bottom. On a
            // real phone that made the whole form taller than the viewport, so the login
            // screen became scrollable and the logo scrolled away. A modest gap keeps the
            // name under the button without pushing the form past the fold.
            Spacer(modifier = Modifier.height(dp(20f)))

            Text(
                text = "Government Polytechnic Mumbai",
                fontSize = sp(11f),
                letterSpacing = sp(1.2f),
                fontFamily = FontFamily.SansSerif,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * One labelled input.
 *
 * The artwork shows the focused field with a purple border inside a soft lavender ring, so
 * focus is tracked here rather than left to the platform default.
 */
@Composable
private fun LoginField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    unit: Float,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    isError: Boolean = false,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> ErrorTint
            focused -> Purple
            else -> FieldBorder
        },
        animationSpec = tween(160),
        label = "fieldBorder"
    )
    val showFocusRing = focused && !isError

    fun dp(value: Float): Dp = (value * unit).dp
    fun sp(value: Float): TextUnit = (value * unit).sp

    Column(
        modifier = modifier
            .padding(horizontal = dp(28f))
            .fillMaxWidth()
    ) {
        Text(
            text = label,
            fontSize = sp(13f),
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.SansSerif,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(dp(7f)))

        Box {
            // The soft ring sits outside the field, which is why it needs its own layer.
            if (showFocusRing) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(dp(16f)))
                        .border(dp(3f), Ring, RoundedCornerShape(dp(16f)))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dp(52f))
                    .clip(RoundedCornerShape(dp(14f)))
                    .background(if (isError) ErrorSurface else White)
                    .border(dp(1.5f), borderColor, RoundedCornerShape(dp(14f)))
                    .padding(horizontal = dp(16f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    Box(modifier = Modifier.size(dp(22f)), contentAlignment = Alignment.Center) {
                        leadingIcon()
                    }
                    Spacer(modifier = Modifier.width(dp(12f)))
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = sp(14f),
                            fontFamily = FontFamily.SansSerif,
                            color = TextMuted
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused },
                        textStyle = TextStyle(
                            fontSize = sp(14f),
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.SansSerif,
                            color = TextPrimary
                        ),
                        visualTransformation = if (isPassword && !passwordVisible) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        cursorBrush = SolidColor(Purple),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        singleLine = true
                    )
                }

                if (isPassword) {
                    Spacer(modifier = Modifier.width(dp(8f)))
                    EyeIcon(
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
                // The specific wording comes from the ViewModel, which is the only place
                // that knows why the value was rejected.
                text = errorMessage,
                color = Color(0xFFEF4444),
                fontSize = sp(11f)
            )
        }
    }
}

@Composable
private fun LoginButton(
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
            .background(if (isLoading) Purple.copy(alpha = 0.7f) else Purple)
            .clickable(
                interactionSource = interaction,
                indication = null,
                // Disabled while a sign-in is in flight so a slow network cannot queue
                // duplicate requests.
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

/** A small identity card, matching the leading icon in the artwork. */
@Composable
private fun IdCardIcon(unit: Float, tint: Color) {
    Canvas(modifier = Modifier.size(unit.dp * 22f)) {
        val s = size.width / 22f
        fun u(v: Float) = v * s
        drawRoundRect(
            color = tint,
            topLeft = Offset(u(1f), u(3f)),
            size = Size(u(20f), u(16f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(u(3f), u(3f)),
            style = Stroke(u(1.6f))
        )
        drawCircle(tint, u(2.5f), Offset(u(7f), u(10f)), style = Stroke(u(1.4f)))
        drawLine(tint, Offset(u(12f), u(9f)), Offset(u(16f), u(9f)), u(1.4f), StrokeCap.Round)
        drawLine(tint, Offset(u(12f), u(13f)), Offset(u(16f), u(13f)), u(1.4f), StrokeCap.Round)
    }
}

/** A small padlock, matching the leading icon in the artwork. */
@Composable
private fun LockIcon(unit: Float, tint: Color) {
    Canvas(modifier = Modifier.size(unit.dp * 20f)) {
        val s = size.width / 20f
        fun u(v: Float) = v * s
        drawRoundRect(
            color = tint,
            topLeft = Offset(u(2f), u(9f)),
            size = Size(u(16f), u(12f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(u(3f), u(3f)),
            style = Stroke(u(1.6f))
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(u(5f), u(3f)),
            size = Size(u(10f), u(12f)),
            style = Stroke(u(1.6f), cap = StrokeCap.Round)
        )
    }
}

/**
 * Show/hide control. The artwork draws the eye with a bar across it while the password is
 * hidden, which is the state a user needs to read.
 */
@Composable
private fun EyeIcon(unit: Float, isHidden: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(unit.dp * 24f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(unit.dp * 20f)) {
            val s = size.width / 20f
            fun u(v: Float) = v * s
            drawOval(
                color = TextMuted,
                topLeft = Offset(u(0f), u(3.5f)),
                size = Size(u(20f), u(13f)),
                style = Stroke(u(1.6f))
            )
            drawCircle(TextMuted, u(2.6f), Offset(u(10f), u(10f)))
            if (isHidden) {
                drawLine(
                    color = TextMuted,
                    start = Offset(u(2f), u(2f)),
                    end = Offset(u(18f), u(18f)),
                    strokeWidth = u(1.6f),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

