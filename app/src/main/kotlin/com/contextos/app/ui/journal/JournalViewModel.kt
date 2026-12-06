package com.contextos.app.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.data.repository.EntryRepository
import com.contextos.app.data.repository.NoteRepository
import com.contextos.app.diagnostics.LogLevel
import com.contextos.app.diagnostics.Logger
import com.contextos.app.model.InferenceState
import com.contextos.app.ui.common.SUBSCRIBE_TIMEOUT_MS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** §7.1 journal filters: All / Notes / Errors (ERROR_PERMANENT arrives with Gruppo B). */
enum class JournalFilter { ALL, NOTES, ERRORS }

data class JournalItem(
    val entry: EntryEntity,
    val hasNote: Boolean,
)

class JournalViewModel(
    private val entries: EntryRepository,
    notes: NoteRepository,
) : ViewModel() {
    val filter = MutableStateFlow(JournalFilter.ALL)

    val items: StateFlow<List<JournalItem>> =
        combine(entries.observeAll(), notes.observeAll(), filter) { allEntries, allNotes, current ->
            allEntries
                .map { entry -> JournalItem(entry, allNotes.any { it.linkedEntryId == entry.id }) }
                .filter { item ->
                    when (current) {
                        JournalFilter.ALL -> true
                        JournalFilter.NOTES -> item.hasNote
                        JournalFilter.ERRORS -> item.entry.inferenceState == InferenceState.ERROR_PERMANENT
                    }
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), emptyList())

    fun setFilter(next: JournalFilter) {
        filter.value = next
    }

    /** Text-only entries keep the journal usable before capture exists (Fase 5). */
    fun createEntry(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val created = entries.create(entryDraft(text.trim()))
            Logger.log(LogLevel.INFO, TAG, "ENTRY_CREATED id=${created.id} state=SKIPPED")
        }
    }

    private fun entryDraft(text: String) =
        EntryEntity(
            id = "",
            createdAt = 0,
            screenshotPath = null,
            userText = text,
            sttTranscript = null,
            audioPath = null,
            aiResponse = null,
            aiModel = null,
            appContext = null,
            inferenceState = InferenceState.SKIPPED,
            lastModified = 0,
            createdBy = "",
        )

    private companion object {
        const val TAG = "JOURNAL"
    }
}
