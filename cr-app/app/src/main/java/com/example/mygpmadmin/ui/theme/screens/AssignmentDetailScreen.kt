package com.example.mygpmadmin.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffold

private val Navy = Color(0xFF0D2345)
private val Purple = Color(0xFF6C4CE8)
private val Coral = Color(0xFFF05B68)
private val Blue = Color(0xFF1976D2)

@Composable
fun AssignmentDetailScreen(
    navController: NavController,
    role: String,
    title: String
) {

    var showEditDialog by remember {
        mutableStateOf(false)
    }

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    var showSupabaseMessage by remember {
        mutableStateOf(false)
    }

    var editedTitle by remember {
        mutableStateOf(title)
    }

    var editedDetails by remember {
        mutableStateOf(
            "Complete the assignment according to the instructions provided."
        )
    }

    GpmAdminScaffold(
        navController,
        role,
        "Staff",
        "Assignment",
        "assignments"
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // =====================================================
            // HEADER
            // =====================================================

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                IconButton(
                    onClick = {
                        navController.popBackStack()
                    }
                ) {

                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Navy
                    )
                }

                Spacer(
                    Modifier.width(4.dp)
                )

                Text(
                    text = "Assignment",
                    color = Navy,
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            // =====================================================
            // ASSIGNMENT CARD
            // =====================================================

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFE7EA)
                )
            ) {

                Column(
                    modifier = Modifier.padding(20.dp)
                ) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .background(
                                    Color.White.copy(alpha = 0.80f),
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {

                            Icon(
                                Icons.Default.Assignment,
                                contentDescription = null,
                                tint = Coral,
                                modifier = Modifier.size(29.dp)
                            )
                        }

                        Spacer(
                            Modifier.width(14.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {

                            Text(
                                text = title,
                                color = Navy,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "Published",
                                color = Coral,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Spacer(
                        Modifier.height(20.dp)
                    )

                    DetailRow(
                        label = "Subject",
                        value = "DBMS"
                    )

                    DetailRow(
                        label = "Class",
                        value = "IT Semester 5"
                    )

                    DetailRow(
                        label = "Shift",
                        value = "First Shift"
                    )

                    DetailRow(
                        label = "Due date",
                        value = "25 May"
                    )
                }
            }

            // =====================================================
            // DETAILS
            // =====================================================

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {

                Column(
                    modifier = Modifier.padding(20.dp)
                ) {

                    Text(
                        text = "Assignment Details",
                        color = Navy,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(
                        Modifier.height(10.dp)
                    )

                    Text(
                        text = editedDetails,
                        color = Navy.copy(alpha = 0.68f)
                    )
                }
            }

            // =====================================================
            // FILE
            // =====================================================

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFE3F0FF)
                )
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = null,
                        tint = Blue
                    )

                    Spacer(
                        Modifier.width(10.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            text = "Assignment file",
                            color = Navy,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "Supabase Storage file",
                            color = Navy.copy(alpha = 0.55f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    TextButton(
                        onClick = {
                            showSupabaseMessage = true
                        }
                    ) {

                        Text(
                            text = "Open",
                            color = Blue
                        )
                    }
                }
            }

            // =====================================================
            // STAFF ACTIONS
            // =====================================================

            Button(
                    onClick = {
                        showEditDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Purple
                    )
                ) {

                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null
                    )

                    Spacer(
                        Modifier.width(8.dp)
                    )

                    Text("Edit Assignment")
                }

                OutlinedButton(
                    onClick = {
                        showDeleteDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Coral
                    )
                ) {

                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null
                    )

                    Spacer(
                        Modifier.width(8.dp)
                    )

                    Text("Delete Assignment")
                }
        }
    }

    // ============================================================
    // EDIT DIALOG
    // ============================================================

    if (showEditDialog) {

        AlertDialog(
            onDismissRequest = {
                showEditDialog = false
            },

            title = {

                Text(
                    text = "Edit Assignment",
                    color = Navy,
                    fontWeight = FontWeight.Bold
                )
            },

            text = {

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    OutlinedTextField(
                        value = editedTitle,
                        onValueChange = {
                            editedTitle = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = {
                            Text("Assignment title")
                        }
                    )

                    OutlinedTextField(
                        value = editedDetails,
                        onValueChange = {
                            editedDetails = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        label = {
                            Text("Details")
                        }
                    )

                    Text(
                        text = "Changes will be saved to Supabase during backend integration.",
                        color = Navy.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },

            confirmButton = {

                Button(
                    onClick = {

                        showEditDialog = false
                        showSupabaseMessage = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Purple
                    )
                ) {

                    Text("Save Changes")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showEditDialog = false
                    }
                ) {

                    Text("Cancel")
                }
            }
        )
    }

    // ============================================================
    // DELETE CONFIRMATION
    // ============================================================

    if (showDeleteDialog) {

        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
            },

            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = Coral
                )
            },

            title = {
                Text(
                    text = "Delete Assignment?",
                    color = Navy
                )
            },

            text = {
                Text(
                    "This will eventually remove the assignment record and its associated Supabase Storage file."
                )
            },

            confirmButton = {

                Button(
                    onClick = {

                        showDeleteDialog = false
                        showSupabaseMessage = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Coral
                    )
                ) {

                    Text("Delete")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showDeleteDialog = false
                    }
                ) {

                    Text("Cancel")
                }
            }
        )
    }

    // ============================================================
    // SUPABASE MESSAGE
    // ============================================================

    if (showSupabaseMessage) {

        AlertDialog(
            onDismissRequest = {
                showSupabaseMessage = false
            },

            title = {

                Text(
                    text = "Supabase Integration",
                    color = Navy,
                    fontWeight = FontWeight.Bold
                )
            },

            text = {

                Text(
                    "This action is ready for Supabase backend integration. The current screen is using demo/local data, so no database record has been changed yet."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        showSupabaseMessage = false
                    }
                ) {

                    Text(
                        text = "Okay",
                        color = Purple
                    )
                }
            }
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {

        Text(
            text = label,
            color = Navy.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelMedium
        )

        Text(
            text = value,
            color = Navy,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}