package com.example.mygpmadmin.ui.theme.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold
@Composable fun ManageCRAccessScreen(navController:NavController){var show by remember{mutableStateOf(false)};GpmAdminScaffold(navController,"teacher","Mariya Khan","Manage CR Access","cr_permissions"){Text("Manage CR Access",color=Color(0xFF0D2345),style=MaterialTheme.typography.headlineSmall);Text("Grant scoped, temporary permissions to class representatives.",color=Color(0xFF0D2345).copy(alpha=.60f));Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFFE9E4FF))){Column(Modifier.padding(18.dp)){Text("Aman Agarwal",style=MaterialTheme.typography.titleLarge);Text("First Shift • Information Technology",color=Color(0xFF0D2345).copy(alpha=.60f));Spacer(Modifier.height(12.dp));Text("Active permissions",style=MaterialTheme.typography.labelLarge);Text("Start attendance • Upload resources",color=Color(0xFF27B98A));Spacer(Modifier.height(12.dp));Button(onClick={show=true},shape=RoundedCornerShape(16.dp)){Icon(Icons.Default.Key,null);Spacer(Modifier.width(8.dp));Text("Edit permissions")}}};Text("Permission rules",style=MaterialTheme.typography.titleLarge);Text("Teacher is the authority. CR permissions are action-specific, scope-specific and expire. The backend must re-check them when the action is requested.",color=Color(0xFF0D2345).copy(alpha=.60f));if(show)AlertDialog(onDismissRequest={show=false},title={Text("Edit CR permissions")},text={Text("Permission selection UI is ready to connect to /cr/permissions. No permission is granted by this mock dialog.")},confirmButton={TextButton(onClick={show=false}){Text("Close")}})}}
