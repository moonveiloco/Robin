package com.contextos.app.ui.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import com.contextos.app.data.db.entity.NoteEntity
import com.contextos.app.ui.components.NoteEditorDialog

/** §7.1 notes: list, create, edit. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(viewModel: NotesViewModel) {
    val notes by viewModel.notesList.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var creating by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Note") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuova nota") },
            )
        },
    ) { padding ->
        NotesBody(
            notes = notes,
            modifier = Modifier.padding(padding),
            onEdit = { editing = it },
        )
    }
    if (creating) {
        NoteEditorDialog(
            initialTitle = null,
            initialBody = "",
            onDismiss = { creating = false },
            onConfirm = { title, body -> viewModel.create(title, body) },
        )
    }
    editing?.let { note ->
        NoteEditorDialog(
            initialTitle = note.title,
            initialBody = note.body,
            onDismiss = { editing = null },
            onConfirm = { title, body -> viewModel.update(note, title, body) },
        )
    }
}

@Composable
private fun NotesBody(
    notes: List<NoteEntity>,
    modifier: Modifier = Modifier,
    onEdit: (NoteEntity) -> Unit,
) {
    if (notes.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Nessuna nota.\nPromuovi una voce dal diario o scrivine una nuova.")
        }
    } else {
        LazyColumn(modifier = modifier.fillMaxSize()) {
            items(notes, key = { it.id }) { note ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onEdit(note) }
                            .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        note.title ?: "(senza titolo)",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        note.body,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                    )
                }
            }
        }
    }
}
