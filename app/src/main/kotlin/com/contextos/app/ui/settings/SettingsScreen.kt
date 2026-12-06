package com.contextos.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * §7.1 Settings: capture defaults, guest mode, storage; [RESERVED] rows stay
 * disabled until their phases (smart filing, nudge); Developer section hosts
 * the log toggle, the log viewer and the audit log.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenAudit: () -> Unit,
    onOpenDeveloperLogs: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("Impostazioni") }) }) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
        ) {
            SectionTitle("Cattura")
            SwitchRow(
                title = "Modalità ospite predefinita",
                subtitle = "Le catture non scrivono nulla (§7.1)",
                checked = state.guestModeDefault,
                onChecked = viewModel::setGuestModeDefault,
            )
            SwitchRow(
                title = "Screenshot in storage privato",
                subtitle = "Mai in MediaStore (§10.3)",
                checked = state.screenshotInPrivateStorage,
                onChecked = viewModel::setScreenshotInPrivateStorage,
            )
            SwitchRow(
                title = "Toggle \"Analyze\" predefinito",
                subtitle = "Dormiente nell'MVP — \"Save only\" (D2)",
                checked = state.inferenceToggleDefault,
                onChecked = null,
            )
            SectionTitle("[RESERVED]")
            SwitchRow(title = "Smart filing", subtitle = "Riservato, post-MVP", checked = false, onChecked = null)
            SwitchRow(title = "Nudge", subtitle = "Riservato, post-MVP", checked = false, onChecked = null)
            SectionTitle("Sviluppatore")
            SwitchRow(
                title = "Registra log",
                subtitle = "Log diagnostico redatto, esportabile (mai contenuto delle voci)",
                checked = state.developerLogsEnabled,
                onChecked = viewModel::setDeveloperLogsEnabled,
            )
            NavRow(title = "Log sviluppatore", subtitle = "Visualizza ed esporta", onOpen = onOpenDeveloperLogs)
            NavRow(title = "Audit log", subtitle = "Eventi e cambi di stato", onOpen = onOpenAudit)
            HorizontalDivider()
            Text(
                "Robin v0.1.0 — nessun permesso INTERNET, nessun cloud.",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: ((Boolean) -> Unit)?,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            enabled = onChecked != null,
        )
    }
}

@Composable
private fun NavRow(
    title: String,
    subtitle: String,
    onOpen: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}
