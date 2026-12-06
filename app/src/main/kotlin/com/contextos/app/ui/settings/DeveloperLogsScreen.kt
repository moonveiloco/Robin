package com.contextos.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contextos.app.diagnostics.LogLine

/**
 * §7.1 developer section: redacted log viewer (latest lines) + SAF export
 * (ACTION_CREATE_DOCUMENT — no extra permission, PLAN.md Fase 4).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperLogsScreen(
    viewModel: DeveloperLogsViewModel,
    onBack: () -> Unit,
) {
    val lines by viewModel.logLines.collectAsStateWithLifecycle()
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(enabled) {
        viewModel.refresh()
    }

    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("text/plain"),
        ) { uri ->
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(viewModel.export().toByteArray(Charsets.UTF_8))
                }
            }
        }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Log sviluppatore") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "indietro")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text("Registra log", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Solo eventi e stati, mai contenuto delle voci.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = enabled, onCheckedChange = viewModel::toggle)
            }
            Button(
                onClick = { exportLauncher.launch("robin-dev.log") },
                enabled = enabled,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text("Esporta…")
            }
            Text(
                if (lines.isEmpty()) "Nessuna riga registrata." else "Ultime ${lines.size} righe:",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(16.dp),
            )
            LogLineList(lines)
        }
    }
}

@Composable
private fun LogLineList(lines: List<LogLine>) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(lines.asReversed(), key = { "${it.ts}-${it.message.hashCode()}" }) { line ->
            Text(
                line.format(),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }
    }
}
