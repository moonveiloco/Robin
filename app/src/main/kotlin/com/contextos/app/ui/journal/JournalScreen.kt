package com.contextos.app.ui.journal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.ui.components.NewEntryDialog
import java.io.File

/** §7.1 — newest-first journal with All/Notes/Errors filters and entry detail. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    viewModel: JournalViewModel,
    onOpenEntry: (String) -> Unit,
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    var showNewEntry by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Diario") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewEntry = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuova voce") },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            FilterRow(filter, viewModel::setFilter)
            if (items.isEmpty()) {
                EmptyJournal()
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(items, key = { it.entry.id }) { item ->
                        JournalRow(item, onOpenEntry)
                    }
                }
            }
        }
    }
    if (showNewEntry) {
        NewEntryDialog(
            onDismiss = { showNewEntry = false },
            onConfirm = viewModel::createEntry,
        )
    }
}

@Composable
private fun FilterRow(
    current: JournalFilter,
    onSelect: (JournalFilter) -> Unit,
) {
    Row(modifier = Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        JournalFilter.entries.forEach { candidate ->
            FilterChip(
                selected = candidate == current,
                onClick = { onSelect(candidate) },
                label = { Text(candidate.label) },
            )
        }
    }
}

private val JournalFilter.label: String
    get() =
        when (this) {
            JournalFilter.ALL -> "Tutte"
            JournalFilter.NOTES -> "Con nota"
            JournalFilter.ERRORS -> "Errori"
        }

@Composable
private fun EmptyJournal() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            "Nessuna voce.\nAggiungi la prima voce con \"Nuova voce\", o aspetta la cattura (Fase 5).",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun JournalRow(
    item: JournalItem,
    onOpenEntry: (String) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onOpenEntry(item.entry.id) }
                .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        JournalThumbnail(item.entry)
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                item.entry.userText
                    .orEmpty()
                    .ifBlank { "(senza testo)" },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.entry.filedBy.name,
                    style = MaterialTheme.typography.labelSmall,
                )
                if (item.hasNote) {
                    Icon(
                        Icons.AutoMirrored.Filled.Note,
                        contentDescription = "ha una nota",
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalThumbnail(entry: EntryEntity) {
    val path = entry.screenshotPath
    if (path != null && File(path).exists()) {
        AsyncImage(
            model = File(path),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
        )
    } else {
        Icon(
            Icons.Filled.Image,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
        )
    }
}
