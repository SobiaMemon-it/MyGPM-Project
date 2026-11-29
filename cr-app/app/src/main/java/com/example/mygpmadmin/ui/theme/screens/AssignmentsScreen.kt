package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold

private val Navy = Color(0xFF0D2345)
private val Coral = Color(0xFFF05B68)
private val Purple = Color(0xFF6C4CE8)
private val Blue = Color(0xFF1976D2)

private data class A(val title: String, val subject: String, val due: String, val status: String)

@Composable
fun AssignmentsScreen(navController: NavController, role: String) {
    var q by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    val list = listOf(
        A("DBMS Assignment 2", "DBMS", "25 May", "Published"),
        A("Python Practical File", "Python", "30 May", "Draft"),
        A("Computer Networks Worksheet", "Computer Networks", "02 June", "Published")
    )

    GpmAdminScaffold(
        navController = navController,
        role = role,
        fullName = "Staff",
        title = "Assignments",
        currentRoute = "assignments"
    ) {
        Text("Assignments", color = Navy, style = MaterialTheme.typography.headlineSmall)
        Text(
            "Create and manage work for your assigned classes.",
            color = Navy.copy(alpha = 0.60f)
        )
        OutlinedTextField(
            value = q,
            onValueChange = { q = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search assignments") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            shape = RoundedCornerShape(18.dp)
        )
        list.filter { it.title.contains(q, ignoreCase = true) || it.subject.contains(q, ignoreCase = true) }
            .forEach { a ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(21.dp))
                        .background(if (a.status == "Draft") Color(0xFFE9E4FF) else Color(0xFFFFE7EA))
                        .clickable { navController.navigate("assignment_detail/${java.net.URLEncoder.encode(a.title, "UTF-8")}") }
                        .padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.75f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Assignment,
                            null,
                            tint = if (a.status == "Draft") Purple else Coral
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.title, color = Navy, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${a.subject} • Due ${a.due}",
                            color = Navy.copy(alpha = 0.58f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            a.status,
                            color = if (a.status == "Draft") Purple else Coral,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = Navy)
                }
            }
        Button(
            onClick = { show = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple)
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(8.dp))
            Text("Create / Upload Assignment")
        }
    }

    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text("Create assignment") },
            text = { Text("File picker and Supabase Storage will be connected during backend integration. The permission check remains backend-authoritative.") },
            confirmButton = {
                TextButton(onClick = { show = false }) {
                    Text("Okay")
                }
            }
        )
    }
}
