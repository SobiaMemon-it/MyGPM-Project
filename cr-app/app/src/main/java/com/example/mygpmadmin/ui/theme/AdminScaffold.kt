package com.example.mygpmadmin.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.data.repository.AuthRepositoryFactory
import com.example.mygpmadmin.ui.theme.*
import kotlinx.coroutines.launch

private val ShellBg = Color(0xFFF7F8FC)
private val ShellPurple = Color(0xFF6C4CE8)
private val ShellBlue = Color(0xFF1976D2)
private val ShellMint = Color(0xFF27B98A)
private val ShellCoral = Color(0xFFF05B68)
private val ShellYellow = Color(0xFFF2AA2B)
private val ShellNavy = Color(0xFF0D2345)
private val ShellWhite = Color.White

@Composable
fun GpmAdminScaffold(
    navController: NavController,
    role: String,
    fullName: String,
    title: String,
    currentRoute: String,
    onLogout: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) = GpmAdminShell(
    navController = navController,
    role = role,
    fullName = fullName,
    title = title,
    currentRoute = currentRoute,
    onLogout = onLogout,
    // Short, fixed sections are cheapest to render eagerly behind a single scroll
    // container, which is what these screens have always done.
    scrollableContent = true,
    content = content
)

/**
 * Scaffold variant for screens whose body is a list.
 *
 * The content column is height-bounded rather than wrapped in `verticalScroll`. An
 * unbounded scroll container measures its children with infinite height, which makes
 * a list screen build every row up front; a bounded column lets the screen host a real
 * LazyColumn so only visible rows are composed. The screen is responsible for its own
 * scrolling in this variant.
 */
@Composable
fun GpmAdminScaffoldLazy(
    navController: NavController,
    role: String,
    fullName: String,
    title: String,
    currentRoute: String,
    onLogout: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) = GpmAdminShell(
    navController = navController,
    role = role,
    fullName = fullName,
    title = title,
    currentRoute = currentRoute,
    onLogout = onLogout,
    scrollableContent = false,
    content = content
)

@Composable
private fun GpmAdminShell(
    navController: NavController,
    role: String,
    fullName: String,
    title: String,
    currentRoute: String,
    onLogout: (() -> Unit)?,
    scrollableContent: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    fun go(route: String) {
        navController.navigate(route) { launchSingleTop = true }
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(315.dp),
                drawerContainerColor = ShellWhite
            ) {
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(ShellPurple), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.School, null, tint = ShellWhite)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("MyGpm", color = ShellNavy, style = MaterialTheme.typography.titleLarge)
                        Text("STAFF", color = ShellPurple, style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = { scope.launch { drawerState.close() } }) { Icon(Icons.Default.Close, "Close menu") }
                }
                HorizontalDivider(color = Color(0xFFE7EAF0))
                Spacer(Modifier.height(8.dp))

                DrawerItem("Home", Icons.Default.Home, currentRoute == "home", ShellPurple) { go("staff_dashboard") }
                DrawerItem("Attendance", Icons.Default.EventAvailable, currentRoute == "attendance", ShellMint) { go("attendance") }
                DrawerItem("Notes", Icons.Default.MenuBook, currentRoute == "notes", ShellBlue) { go("notes") }
                DrawerItem("Notices", Icons.Default.Campaign, currentRoute == "notices", ShellCoral) { go("notices") }
                DrawerItem("Assignments", Icons.Default.Assignment, currentRoute == "assignments", ShellCoral) { go("assignments") }
                DrawerItem("Curriculum", Icons.Default.School, currentRoute == "curriculum", ShellPurple) { go("curriculum") }
                DrawerItem("Profile", Icons.Default.Person, currentRoute == "profile", ShellPurple) { go("profile") }

                Spacer(Modifier.weight(1f))
                HorizontalDivider(color = Color(0xFFE7EAF0))
                DrawerItem("Log out", Icons.Default.Logout, false, ShellCoral) {
                    scope.launch { drawerState.close() }
                    if (onLogout != null) {
                        onLogout()
                    } else {
                        scope.launch {
                            runCatching { AuthRepositoryFactory.create().signOut() }
                            navController.navigate("login") { popUpTo(0) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    ) {
        Scaffold(
            containerColor = ShellBg,
            topBar = {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, "Open menu", tint = ShellNavy) }
                    Column(Modifier.weight(1f)) {
                        Text(title, color = ShellNavy, style = MaterialTheme.typography.titleLarge)
                        Text("Staff workspace", color = Color(0xFF7A8494), style = MaterialTheme.typography.bodySmall)
                    }
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE9E4FF))
                            .clickable { go("profile") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(fullName.firstOrNull()?.uppercase() ?: "M", color = ShellPurple, style = MaterialTheme.typography.titleMedium)
                    }
                }
            },
            bottomBar = {
                Box(Modifier.fillMaxWidth().background(ShellBg).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(ShellNavy).padding(horizontal = 7.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        BottomItem("Home", Icons.Default.Home, currentRoute == "home", ShellPurple) { go("staff_dashboard") }
                        BottomItem("Attendance", Icons.Default.EventAvailable, currentRoute == "attendance", ShellMint) { go("attendance") }
                        BottomItem("Notes", Icons.Default.MenuBook, currentRoute == "notes", ShellBlue) { go("notes") }
                        BottomItem("Notices", Icons.Default.Campaign, currentRoute == "notices", ShellCoral) { go("notices") }
                        BottomItem("More", Icons.Default.MoreHoriz, false, ShellYellow) { scope.launch { drawerState.open() } }
                    }
                }
            }
        ) { padding ->
            val base = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(start = 18.dp, end = 18.dp)
                // Breathing room under the last item, so a card is never left resting
                // flush against the bottom navigation bar where it looks cut off.
                .padding(bottom = 14.dp)

            Column(
                // Only the eager variant scrolls. The lazy variant stays height-bounded
                // so a LazyColumn inside it is measured against real available height.
                modifier = if (scrollableContent) {
                    base.verticalScroll(rememberScrollState())
                } else {
                    base
                },
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content
            )
        }
    }
}

@Composable
private fun DrawerItem(label: String, icon: ImageVector, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp).clip(RoundedCornerShape(15.dp)).background(if (selected) accent.copy(alpha = .10f) else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(accent.copy(alpha = .13f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = accent, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(label, color = ShellNavy, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RowScope.BottomItem(label: String, icon: ImageVector, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(31.dp).clip(CircleShape).background(if (selected) accent else Color.Transparent), contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (selected) ShellWhite else ShellWhite.copy(alpha = .82f), modifier = Modifier.size(18.dp)) }
        Text(label, color = ShellWhite.copy(alpha = if (selected) 1f else .72f), style = MaterialTheme.typography.labelSmall)
    }
}
