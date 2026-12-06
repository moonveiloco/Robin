package com.contextos.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.contextos.app.ui.collections.CollectionDetailScreen
import com.contextos.app.ui.collections.CollectionsScreen
import com.contextos.app.ui.journal.EntryDetailScreen
import com.contextos.app.ui.journal.JournalScreen
import com.contextos.app.ui.notes.NotesScreen
import com.contextos.app.ui.settings.AuditLogScreen
import com.contextos.app.ui.settings.DeveloperLogsScreen
import com.contextos.app.ui.settings.SettingsScreen
import org.koin.androidx.compose.koinViewModel

private data class TopDestination(
    val route: String,
    val label: String,
)

private val topLevel =
    listOf(
        TopDestination("journal", "Diario"),
        TopDestination("collections", "Collezioni"),
        TopDestination("notes", "Note"),
        TopDestination("settings", "Impostazioni"),
    )

/** Single-activity shell: journal-first navigation (§7.1, PLAN.md Fase 4). */
@Composable
fun RobinApp() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            if (topLevel.any { it.route == route }) {
                BottomBar(navController, route)
            }
        },
    ) { padding ->
        NavHost(navController, startDestination = "journal", modifier = Modifier.padding(padding)) {
            composable("journal") {
                JournalScreen(
                    viewModel = koinViewModel(),
                    onOpenEntry = { id -> navController.navigate("entry/$id") },
                )
            }
            composable("entry/{entryId}") { backStackEntry ->
                EntryDetailScreen(
                    viewModel = koinViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable("collections") {
                CollectionsScreen(
                    viewModel = koinViewModel(),
                    onOpenCollection = { id -> navController.navigate("collection/$id") },
                )
            }
            composable("collection/{collectionId}") {
                CollectionDetailScreen(
                    viewModel = koinViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable("notes") {
                NotesScreen(viewModel = koinViewModel())
            }
            composable("settings") {
                SettingsScreen(
                    viewModel = koinViewModel(),
                    onOpenAudit = { navController.navigate("audit") },
                    onOpenDeveloperLogs = { navController.navigate("devlogs") },
                )
            }
            composable("audit") {
                AuditLogScreen(viewModel = koinViewModel(), onBack = { navController.popBackStack() })
            }
            composable("devlogs") {
                DeveloperLogsScreen(viewModel = koinViewModel(), onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun BottomBar(
    navController: NavHostController,
    currentRoute: String?,
) {
    NavigationBar {
        topLevel.forEach { destination ->
            val icon =
                when (destination.route) {
                    "journal" -> Icons.Filled.Star
                    "collections" -> Icons.Filled.Collections
                    "notes" -> Icons.Filled.Notes
                    else -> Icons.Filled.Settings
                }
            NavigationBarItem(
                selected = destination.route == currentRoute,
                onClick = {
                    navController.navigate(destination.route) {
                        popUpTo("journal") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(icon, contentDescription = destination.label) },
                label = { Text(destination.label) },
            )
        }
    }
}
