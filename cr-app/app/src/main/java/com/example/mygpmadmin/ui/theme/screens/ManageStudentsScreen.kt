package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold

@Composable
fun StudentsScreen(navController: NavController, role: String) {
    GpmAdminScaffold(
        navController = navController,
        role = role,
        fullName = "Staff",
        title = "Students",
        currentRoute = "students"
    ) {
        Text("Students", color = Color(0xFF0D2345), style = MaterialTheme.typography.headlineSmall)
        Text("Students within your authorized academic scope.", color = Color(0xFF0D2345).copy(alpha = .60f))
        listOf("Aman Agarwal • Roll 12", "Reeva Jaiswal • Roll 18", "Akash Nair • Roll 27", "Rhea Bhatt • Roll 41").forEach { student ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .background(Color(0xFFE9E4FF), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, null, tint = Color(0xFF6C4CE8))
                }
                Spacer(Modifier.width(12.dp))
                Text(student, color = Color(0xFF0D2345))
            }
        }
    }
}
