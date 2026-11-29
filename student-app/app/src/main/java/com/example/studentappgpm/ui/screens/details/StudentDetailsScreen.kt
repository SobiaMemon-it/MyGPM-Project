package com.example.studentappgpm.ui.screens.details

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentapp2.data.model.StudentContext
import com.example.studentappgpm.ui.components.GpmDropdownField
import com.example.studentappgpm.ui.components.GpmInputField
import com.example.studentappgpm.ui.components.GpmPrimaryButton
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple
import com.example.studentappgpm.ui.theme.GpmTextMuted

/**
 * Screen 4: Student Details Screen
 * Reference: Attached UI reference image.
 * - Back arrow at top left
 * - "MyGPM" title centered at top
 * - Graduation cap + books illustration
 * - "Student Details" heading in purple
 * - Subtitle + permanent details notice
 * - White rounded form card with 6 fields:
 *   1. Name (person icon) — editable
 *   2. Enrollment No (ID card icon) — editable, auto-uppercase
 *   3. Department (building icon) — dropdown: Information Technology
 *   4. Year (calendar icon) — dropdown: First Year, Second Year, Third Year
 *   5. Term (document icon) — dropdown: Even, Odd
 *   6. Shift (clock icon) — read-only, auto-determined from enrollment
 * - "View Dashboard →" button — validates all fields, navigates on success.
 */
@Composable
fun StudentDetailsScreen(
    viewModel: StudentDetailsViewModel,
    onProfileCompleted: (StudentContext) -> Unit = {},
    onNavigateToDashboard: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEBE8FA),
                        Color(0xFFF3F0FC),
                        Color(0xFFF7F5FD),
                        Color(0xFFFFFFFF),
                        Color(0xFFF7F5FD),
                        Color(0xFFEDE9FC)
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
                lineTo(width * 0.65f, 0f)
                cubicTo(
                    width * 0.5f, height * 0.06f,
                    width * 0.18f, height * 0.04f,
                    0f, height * 0.12f
                )
                close()
            }
            drawPath(path = topPath, color = Color(0xFFDCD6F7).copy(alpha = 0.55f))

            // Second top wave (lighter, smaller)
            val topPath2 = Path().apply {
                moveTo(0f, 0f)
                lineTo(width * 0.4f, 0f)
                cubicTo(
                    width * 0.3f, height * 0.04f,
                    width * 0.1f, height * 0.03f,
                    0f, height * 0.08f
                )
                close()
            }
            drawPath(path = topPath2, color = Color(0xFFC9BFEE).copy(alpha = 0.35f))

            // Bottom wave
            val bottomPath = Path().apply {
                moveTo(0f, height)
                cubicTo(
                    width * 0.25f, height * 0.94f,
                    width * 0.65f, height * 0.96f,
                    width, height * 0.84f
                )
                lineTo(width, height)
                close()
            }
            drawPath(path = bottomPath, color = Color(0xFFDCD6F7).copy(alpha = 0.55f))

            // Deeper bottom wave
            val bottomPath2 = Path().apply {
                moveTo(0f, height)
                cubicTo(
                    width * 0.3f, height * 0.96f,
                    width * 0.7f, height * 0.98f,
                    width, height * 0.9f
                )
                lineTo(width, height)
                close()
            }
            drawPath(path = bottomPath2, color = Color(0xFFC4B8EB).copy(alpha = 0.45f))
        }

        // Decorative circle at top-right (matching reference)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 10.dp, y = 160.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0xFFBEB4E8).copy(alpha = 0.5f))
        )

        // Small decorative dots
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 30.dp, y = 280.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(Color(0xFFD4CDF0).copy(alpha = 0.6f))
        )

        // Main scrollable content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- Top Bar: Back Arrow + "MyGPM" title ----
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                // Back arrow on the left
                Text(
                    text = "←",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clickable { /* Back navigation handled by system back */ }
                        .padding(8.dp)
                )

                // "MyGPM" title centered
                Text(
                    text = "MyGpm",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF1E1B4B),
                    modifier = Modifier.align(Alignment.Center),
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ---- Graduation Cap + Books Illustration ----
            GraduationCapIllustration(
                modifier = Modifier.size(110.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ---- "Student Details" heading ----
            Text(
                text = "Student Details",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = GpmPrimaryPurple,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ---- Subtitle ----
            Text(
                text = "Please fill in your information below",
                fontSize = 14.sp,
                color = GpmTextMuted,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ---- Permanent Details Notice ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ⓘ",
                    fontSize = 13.sp,
                    color = Color(0xFF8C86A8)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Please enter your official details carefully. These details cannot be changed later.",
                    fontSize = 11.sp,
                    color = Color(0xFF8C86A8),
                    lineHeight = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ---- White Rounded Form Card ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
                // 1. Name Field
                FieldWithIcon(icon = "👤") {
                    GpmInputField(
                        value = uiState.name,
                        onValueChange = { viewModel.onNameChanged(it) },
                        label = "Name",
                        placeholder = "Enter your full name",
                        errorMessage = uiState.nameError
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 2. Enrollment No Field
                FieldWithIcon(icon = "🪪") {
                    GpmInputField(
                        value = uiState.enrollmentNo,
                        onValueChange = { viewModel.onEnrollmentNoChanged(it) },
                        label = "Enrollment No",
                        placeholder = "Enter your enrollment number",
                        errorMessage = uiState.enrollmentNoError,
                        readOnly = true
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 3. Department Dropdown
                FieldWithIcon(icon = "🏛️") {
                    GpmDropdownField(
                        label = "Department",
                        placeholder = "Select department",
                        selectedValue = uiState.selectedDepartment,
                        options = uiState.availableDepartments,
                        onOptionSelected = { viewModel.onDepartmentSelected(it) },
                        errorMessage = uiState.departmentError
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 4. Year Dropdown
                FieldWithIcon(icon = "📅") {
                    GpmDropdownField(
                        label = "Semester",
                        placeholder = "Select semester",
                        selectedValue = uiState.selectedYear,
                        options = uiState.availableYears,
                        onOptionSelected = { viewModel.onYearSelected(it) },
                        errorMessage = uiState.yearError
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 5. Term Dropdown
                FieldWithIcon(icon = "📄") {
                    GpmDropdownField(
                        label = "Academic Year",
                        placeholder = "Select academic year",
                        selectedValue = uiState.selectedTerm,
                        options = uiState.availableTerms,
                        onOptionSelected = { viewModel.onTermSelected(it) },
                        errorMessage = uiState.termError
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 6. Shift — READ-ONLY, auto-determined from enrollment number
                FieldWithIcon(icon = "🕐") {
                    GpmDropdownField(
                        label = "Shift",
                        placeholder = "Select shift",
                        selectedValue = uiState.selectedShift,
                        options = uiState.availableShifts,
                        onOptionSelected = { viewModel.onShiftSelected(it) },
                        errorMessage = uiState.shiftError,
                        enabled = !uiState.isLoading
                    )
                }
            }

            // General error message
            if (uiState.errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFEF2F2))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "⚠️", fontSize = 16.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.errorMessage ?: "",
                        color = Color(0xFFEF4444),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Button: "View Dashboard →"
            GpmPrimaryButton(
                text = "View Dashboard",
                onClick = {
                    viewModel.submitStudentDetails { studentContext ->
                        onProfileCompleted(studentContext)
                        onNavigateToDashboard()
                    }
                },
                isLoading = uiState.isLoading
            )
        }
    }
}

/**
 * Graduation cap + books illustration matching the reference image.
 * Renders a stylized purple/lavender graduation cap sitting on books.
 */
@Composable
private fun GraduationCapIllustration(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        val purpleDark = Color(0xFF4A3BBF)
        val purpleMid = Color(0xFF6C5CE7)
        val purpleLight = Color(0xFF8B7FF0)
        val lavender = Color(0xFFD4CBF5)

        // ---- Books Stack (bottom) ----
        // Bottom book (widest, lighter)
        val bookBottomY = h * 0.68f
        val bookH = h * 0.10f
        drawRoundRect(
            color = lavender,
            topLeft = Offset(cx - w * 0.36f, bookBottomY),
            size = androidx.compose.ui.geometry.Size(w * 0.72f, bookH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
        )

        // Middle book (slightly narrower, medium purple)
        val bookMidY = bookBottomY - bookH * 0.85f
        drawRoundRect(
            color = purpleLight.copy(alpha = 0.7f),
            topLeft = Offset(cx - w * 0.30f, bookMidY),
            size = androidx.compose.ui.geometry.Size(w * 0.60f, bookH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
        )

        // Top book (narrowest, darkest)
        val bookTopY = bookMidY - bookH * 0.85f
        drawRoundRect(
            color = purpleMid.copy(alpha = 0.8f),
            topLeft = Offset(cx - w * 0.26f, bookTopY),
            size = androidx.compose.ui.geometry.Size(w * 0.52f, bookH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
        )

        // ---- Graduation Cap (on top of books) ----
        val capBaseY = bookTopY - h * 0.02f

        // Mortarboard (diamond shape)
        val mortarboardPath = Path().apply {
            moveTo(cx, capBaseY - h * 0.18f) // top point
            lineTo(cx + w * 0.28f, capBaseY - h * 0.08f) // right
            lineTo(cx, capBaseY + h * 0.02f) // bottom
            lineTo(cx - w * 0.28f, capBaseY - h * 0.08f) // left
            close()
        }
        drawPath(mortarboardPath, color = purpleDark)

        // Cap band / skullcap (curved bottom under mortarboard)
        val skullCapPath = Path().apply {
            moveTo(cx - w * 0.14f, capBaseY - h * 0.02f)
            cubicTo(
                cx - w * 0.10f, capBaseY + h * 0.06f,
                cx + w * 0.10f, capBaseY + h * 0.06f,
                cx + w * 0.14f, capBaseY - h * 0.02f
            )
            close()
        }
        drawPath(skullCapPath, color = purpleMid)

        // Tassel string
        val tasselStartX = cx
        val tasselStartY = capBaseY - h * 0.08f
        val tasselEndX = cx + w * 0.22f
        val tasselEndY = capBaseY + h * 0.12f
        drawLine(
            color = purpleLight,
            start = Offset(tasselStartX, tasselStartY),
            end = Offset(tasselEndX, tasselEndY),
            strokeWidth = w * 0.02f,
            cap = StrokeCap.Round
        )

        // Tassel ball
        drawCircle(
            color = purpleMid,
            radius = w * 0.028f,
            center = Offset(tasselEndX, tasselEndY)
        )

        // Small decorative button on mortarboard center
        drawCircle(
            color = purpleLight,
            radius = w * 0.02f,
            center = Offset(cx, capBaseY - h * 0.08f)
        )
    }
}

/**
 * Row layout with a circular icon badge on the left and the field content on the right.
 * Matches the reference Page 4 icon + field pattern.
 */
@Composable
private fun FieldWithIcon(
    icon: String,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 22.dp) // Align badge with the input area (below label)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFFEDE9FE)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 18.sp)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

