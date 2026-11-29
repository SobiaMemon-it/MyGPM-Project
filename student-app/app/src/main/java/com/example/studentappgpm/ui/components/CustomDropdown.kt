package com.example.studentappgpm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentappgpm.ui.theme.GpmErrorRed
import com.example.studentappgpm.ui.theme.GpmIconTint
import com.example.studentappgpm.ui.theme.GpmLavenderBorder
import com.example.studentappgpm.ui.theme.GpmLavenderSurface
import com.example.studentappgpm.ui.theme.GpmPrimaryPurple
import com.example.studentappgpm.ui.theme.GpmTextPrimary
import com.example.studentappgpm.ui.theme.GpmTextSecondary
import com.example.studentappgpm.ui.theme.GpmTextTertiary

/**
 * Dropdown selector styled according to Page 4:
 * - Label above
 * - Leading icon
 * - Placeholder / selected value
 * - Trailing chevron down
 * - DropdownMenu options list
 * - Supports enabled/disabled state for read-only fields (e.g. Shift)
 */
@Composable
fun GpmDropdownField(
    label: String,
    placeholder: String,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    errorMessage: String? = null,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = GpmTextPrimary,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        val isError = errorMessage != null
        val borderColor = if (isError) Color(0xFFFCA5A5) else GpmLavenderBorder
        val bgColor = if (isError) Color(0xFFFEF2F2) else GpmLavenderSurface

        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(
                        width = 1.2.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .then(
                        if (enabled) Modifier.clickable { expanded = true }
                        else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Leading Icon
                if (leadingIcon != null) {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        leadingIcon()
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                // Selected text or placeholder
                Text(
                    text = if (selectedValue.isNotEmpty()) selectedValue else placeholder,
                    fontSize = 14.sp,
                    color = if (selectedValue.isNotEmpty()) GpmTextPrimary else GpmTextTertiary,
                    modifier = Modifier.weight(1f)
                )

                // Trailing Chevron down (only show if enabled)
                if (enabled) {
                    Text(
                        text = if (expanded) "⌃" else "⌄",
                        fontSize = 18.sp,
                        color = GpmTextSecondary
                    )
                }
            }

            // Dropdown Menu (only if enabled)
            if (enabled) {
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .background(GpmLavenderSurface)
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option,
                                    fontSize = 14.sp,
                                    color = if (option == selectedValue) GpmPrimaryPurple else GpmTextPrimary
                                )
                            },
                            onClick = {
                                onOptionSelected(option)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = GpmErrorRed,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp)
            )
        }
    }
}
