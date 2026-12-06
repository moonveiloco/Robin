package com.contextos.app.ui.collections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.ui.components.ConfirmDialog
import com.contextos.app.ui.components.TextEntryDialog

/**
 * §7.1/§10.7 collection detail: entries currently in the collection,
 * rename, delete (tombstone memberships; entries survive as "Uncategorized").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailScreen(
    viewModel: CollectionDetailViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = state ?: return
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            DetailTopBar(
                title = current.collection.name,
                onBack = onBack,
                onRename = { renaming = true },
                onDelete = { deleting = true },
            )
        },
    ) { padding ->
        if (current.entries.isEmpty()) {
            EmptyState(modifier = Modifier.padding(padding))
        } else {
            EntryList(
                entries = current.entries,
                onRemoveEntry = viewModel::removeEntry,
                modifier = Modifier.padding(padding),
            )
        }
    }
    if (renaming) {
        TextEntryDialog(
            title = "Rinomina collezione",
            label = "Nome",
            onDismiss = { renaming = false },
            onConfirm = viewModel::rename,
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = "Eliminare la collezione?",
            text = "Le voci restano nel diario ma perdono l'appartenenza (finiranno in \"Senza collezione\").",
            onDismiss = { deleting = false },
            onConfirm = {
                viewModel.delete()
                onBack()
            },
        )
    }
}

@Composable
private fun DetailTopBar(
    title: String,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    CenterAlignedTopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "indietro")
            }
        },
        actions = {
            IconButton(onClick = onRename) {
                Icon(Icons.Filled.Edit, contentDescription = "rinomina")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "elimina")
            }
        },
    )
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Nessuna voce in questa collezione.\nAssegna le voci dal dettaglio voce.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun EntryList(
    entries: List<EntryEntity>,
    onRemoveEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(entries, key = { it.id }) { entry ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        entry.userText.orEmpty().ifBlank { "(senza testo)" },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                TextButton(onClick = { onRemoveEntry(entry.id) }) {
                    Text("Rimuovi")
                }
            }
        }
    }
}
