package com.contextos.app.ui.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.contextos.app.data.db.entity.CollectionEntity
import com.contextos.app.ui.components.ZoomableImage
import java.io.File

private const val PROMOTE_PREVIEW_CHARS = 80

/**
 * §7.1 entry detail: zoomable screenshot, user text, collection chips
 * (add/remove → OR-Set tombstone), "Promote to Note". The tool/AI section is
 * hidden in the MVP (PLAN.md D2 — "Save only").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryDetailScreen(
    viewModel: EntryDetailViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = state ?: return
    var editingText by remember { mutableStateOf(false) }
    var pickingCollection by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            DetailTopBar(onBack = onBack)
        },
    ) { padding ->
        DetailBody(
            state = current,
            onEdit = { editingText = true },
            onAdd = { pickingCollection = true },
            onRemove = viewModel::removeFrom,
            onPromote = viewModel::promoteToNote,
        )
    }
    if (editingText) {
        com.contextos.app.ui.components.TextEntryDialog(
            title = "Testo della voce",
            label = "Testo",
            onDismiss = { editingText = false },
            onConfirm = viewModel::updateText,
        )
    }
    if (pickingCollection) {
        CollectionPicker(
            all =
                current.allCollections.filterNot { candidate ->
                    current.activeCollections.any { it.id == candidate.id }
                },
            onPick = viewModel::assignTo,
            onDismiss = { pickingCollection = false },
        )
    }
}

@Composable
private fun DetailTopBar(onBack: () -> Unit) {
    CenterAlignedTopAppBar(
        title = { Text("Voce") },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "indietro")
            }
        },
    )
}

@Composable
private fun DetailBody(
    state: EntryDetailState,
    onEdit: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onPromote: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenshotSection(state.entry)
        TextSection(
            text = state.entry.userText.orEmpty(),
            onEdit = onEdit,
        )
        CollectionChips(
            active = state.activeCollections,
            onRemove = onRemove,
            onAdd = onAdd,
        )
        NoteSection(state.notes, onPromote)
    }
}

@Composable
private fun ScreenshotSection(entry: com.contextos.app.data.db.entity.EntryEntity) {
    val path = entry.screenshotPath
    if (path == null) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(96.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Nessuna immagine (voce solo testo).",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    } else {
        ZoomableImage(
            image = File(path),
            contentDescription = "screenshot della voce",
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(240.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Immagine non disponibile", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun TextSection(
    text: String,
    onEdit: () -> Unit,
) {
    OutlinedTextField(
        value = text,
        onValueChange = {},
        readOnly = true,
        label = { Text("Testo") },
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = null,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        OutlinedButton(onClick = onEdit) {
            Text("Modifica testo")
        }
    }
}

@Composable
private fun CollectionChips(
    active: List<CollectionEntity>,
    onRemove: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Collezioni", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            active.forEach { collection ->
                AssistChip(
                    onClick = { onRemove(collection.id) },
                    label = { Text(collection.name) },
                )
            }
            AssistChip(onClick = onAdd, label = { Text("+ Aggiungi") })
        }
        Text(
            "Tocca una chip per rimuovere la voce dalla collezione.",
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun CollectionPicker(
    all: List<CollectionEntity>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aggiungi a collezione") },
        text = {
            Column {
                if (all.isEmpty()) {
                    Text("Nessuna collezione disponibile.")
                }
                all.forEach { collection ->
                    OutlinedButton(onClick = { onPick(collection.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(collection.name)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Chiudi") }
        },
    )
}

@Composable
private fun NoteSection(
    notes: List<com.contextos.app.data.db.entity.NoteEntity>,
    onPromote: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Note collegate", style = MaterialTheme.typography.titleSmall)
        notes.forEach { note ->
            Text(note.title ?: note.body.take(PROMOTE_PREVIEW_CHARS), style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = onPromote) { Text("Promuovi a nota") }
    }
}
