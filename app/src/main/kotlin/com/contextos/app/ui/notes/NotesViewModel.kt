package com.contextos.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contextos.app.data.db.entity.NoteEntity
import com.contextos.app.data.repository.NoteRepository
import com.contextos.app.diagnostics.LogLevel
import com.contextos.app.diagnostics.Logger
import com.contextos.app.ui.common.SUBSCRIBE_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotesViewModel(
    private val notes: NoteRepository,
) : ViewModel() {
    val notesList: StateFlow<List<NoteEntity>> =
        notes
            .observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), emptyList())

    fun create(
        title: String,
        body: String,
    ) {
        if (body.isBlank()) return
        viewModelScope.launch {
            val created =
                notes.create(
                    NoteEntity(
                        id = "",
                        createdAt = 0,
                        updatedAt = 0,
                        title = title.ifBlank { null },
                        body = body.trim(),
                        linkedEntryId = null,
                        lastModified = 0,
                        createdBy = "",
                    ),
                )
            Logger.log(LogLevel.INFO, TAG, "NOTE_CREATED id=${created.id}")
        }
    }

    fun update(
        note: NoteEntity,
        title: String,
        body: String,
    ) = viewModelScope.launch {
        notes.update(note.copy(title = title.ifBlank { null }, body = body.trim()))
        Logger.log(LogLevel.INFO, TAG, "NOTE_UPDATED id=${note.id}")
    }

    private companion object {
        const val TAG = "NOTES"
    }
}
