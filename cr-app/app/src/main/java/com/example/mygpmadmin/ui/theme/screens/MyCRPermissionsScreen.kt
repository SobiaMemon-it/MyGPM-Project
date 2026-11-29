package com.example.mygpmadmin.ui.theme.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold
@Composable fun MyCRPermissionsScreen(navController:NavController,fullName:String){val items=listOf("Start attendance" to true,"Correct attendance" to false,"Upload resources" to true,"Publish notices" to false,"Update curriculum" to false);GpmAdminScaffold(navController,"cr",fullName,"My CR Permissions","my_permissions"){Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(Color(0xFFE9E4FF)).padding(18.dp)){Icon(Icons.Default.Security,null,tint=Color(0xFF6C4CE8));Spacer(Modifier.width(12.dp));Column{Text("Teacher-controlled access",style=MaterialTheme.typography.titleMedium);Text("Permissions are checked again by the backend at operation time.",color=Color(0xFF0D2345).copy(alpha=.60f),style=MaterialTheme.typography.bodySmall)}};items.forEach{(name,allowed)->Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(16.dp),horizontalArrangement=Arrangement.SpaceBetween){Row{Icon(if(allowed)Icons.Default.CheckCircle else Icons.Default.Lock,null,tint=if(allowed)Color(0xFF27B98A)else Color(0xFFF05B68));Spacer(Modifier.width(10.dp));Text(name)};Text(if(allowed)"Allowed" else "Not granted",color=if(allowed)Color(0xFF27B98A)else Color(0xFFF05B68),style=MaterialTheme.typography.labelLarge)}}}}
