package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavController
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold
import androidx.compose.ui.unit.dp

@Composable
fun CurriculumSubjectScreen(navController: NavController, role: String, fullName: String, code: String) {
    GpmAdminScaffold(navController, role, fullName, "Curriculum", "curriculum") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(code, color = Color(0xFF0D2345), style = MaterialTheme.typography.headlineSmall)
            Text("Subject curriculum", color = Color(0xFF0D2345).copy(alpha = .60f))
            Card(modifier = Modifier.fillMaxWidth()) { Text("Syllabus, units, uploaded curriculum documents and progress will be loaded from the curriculum repository.") }
            Button(onClick = { /* repository progress hook */ }, modifier = Modifier.fillMaxWidth()) { Text("Update progress") }
        }
    }
}
