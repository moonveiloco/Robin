package com.contextos.app.ui.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contextos.app.data.db.entity.CollectionEntity
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.data.db.entity.NoteEntity
import com.contextos.app.data.repository.CollectionRepository
import com.contextos.app.data.repository.EntryRepository
import com.contextos.app.data.repository.NoteRepository
import com.contextos.app.diagnostics.LogLevel
import com.contextos.app.diagnostics.Logger
import com.contextos.app.ui.common.SUBSCRIBE_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EntryDetailState(
    val entry: EntryEntity,
    val activeCollections: List<CollectionEntity>,
    val allCollections: List<CollectionEntity>,
    val notes: List<NoteEntity>,
)

class EntryDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val entries: EntryRepository,
    private val notes: NoteRepository,
    private val collections: CollectionRepository,
) : ViewModel() {
    private val entryId: String = checkNotNull(savedStateHandle[KEY_ENTRY_ID])

    val state: StateFlow<EntryDetailState?> =
        combine(
            entries.observeAll(),
            notes.observeAll(),
            collections.observeAll(),
            collections.membershipsFor(entryId),
        ) { allEntries, allNotes, allCollections, memberships ->
            val entry = allEntries.firstOrNull { it.id == entryId } ?: return@combine null
            val active =
                allCollections.filter { collection ->
                    memberships.any { it.collectionId == collection.id && !it.tombstone }
                }
            EntryDetailState(
                entry = entry,
                activeCollections = active,
                allCollections = allCollections,
                notes = allNotes.filter { it.linkedEntryId == entryId },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), null)

    fun updateText(text: String) =
        viewModelScope.launch {
            val current = state.value?.entry ?: return@launch
            entries.update(current.copy(userText = text.trim()))
            Logger.log(LogLevel.DEBUG, TAG, "ENTRY_TEXT_UPDATED id=$entryId")
        }

    /** Chip add → membership row (§5.0.3). */
    fun assignTo(collectionId: String) =
        viewModelScope.launch {
            collections.assign(entryId, collectionId)
            Logger.log(LogLevel.INFO, TAG, "MEMBERSHIP_ASSIGNED entry=$entryId collection=$collectionId")
        }

    /** Chip remove → tombstone write, never a DELETE (§5.0.3). */
    fun removeFrom(collectionId: String) =
        viewModelScope.launch {
            collections.unassign(entryId, collectionId)
            Logger.log(LogLevel.INFO, TAG, "MEMBERSHIP_TOMBSTONED entry=$entryId collection=$collectionId")
        }

    /** §7.1 — user text becomes a note linked to the entry. */
    fun promoteToNote() =
        viewModelScope.launch {
            val text = state.value?.entry?.userText ?: return@launch
            if (text.isBlank()) return@launch
            val note =
                notes.create(
                    NoteEntity(
                        id = "",
                        createdAt = 0,
                        updatedAt = 0,
                        title = null,
                        body = text,
                        linkedEntryId = entryId,
                        lastModified = 0,
                        createdBy = "",
                    ),
                )
            Logger.log(LogLevel.INFO, TAG, "NOTE_PROMOTED note=${note.id} entry=$entryId")
        }

    private companion object {
        const val TAG = "ENTRY_DETAIL"

        const val KEY_ENTRY_ID = "entryId"
    }
}
