package com.contextos.app.ui.collections

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contextos.app.data.db.entity.CollectionEntity
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.data.repository.CollectionRepository
import com.contextos.app.data.repository.EntryRepository
import com.contextos.app.diagnostics.LogLevel
import com.contextos.app.diagnostics.Logger
import com.contextos.app.ui.common.SUBSCRIBE_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CollectionDetailState(
    val collection: CollectionEntity,
    val entries: List<EntryEntity>,
)

class CollectionDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val collections: CollectionRepository,
    entries: EntryRepository,
) : ViewModel() {
    private val collectionId: String = checkNotNull(savedStateHandle[KEY_COLLECTION_ID])

    val state: StateFlow<CollectionDetailState?> =
        combine(
            collections.observeAll(),
            entries.observeAll(),
            collections.membershipsForCollection(collectionId),
        ) { allCollections, allEntries, memberships ->
            val collection =
                allCollections.firstOrNull { it.id == collectionId }
                    ?: return@combine null
            val activeIds = memberships.filter { !it.tombstone }.map { it.entryId }.toSet()
            CollectionDetailState(
                collection = collection,
                entries = allEntries.filter { it.id in activeIds },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), null)

    /** §10.7 — the entry itself is never deleted, only its membership tombstoned. */
    fun removeEntry(entryId: String) =
        viewModelScope.launch {
            collections.unassign(entryId, collectionId)
            Logger.log(LogLevel.INFO, TAG, "MEMBERSHIP_TOMBSTONED entry=$entryId collection=$collectionId")
        }

    fun rename(name: String) =
        viewModelScope.launch {
            val collection = state.value?.collection ?: return@launch
            if (name.isBlank()) return@launch
            collections.update(collection.copy(name = name.trim()))
            Logger.log(LogLevel.INFO, TAG, "COLLECTION_RENAMED id=$collectionId")
        }

    /** Tombstones memberships first, then drops the collection row (§10.7). */
    fun delete() =
        viewModelScope.launch {
            collections.delete(collectionId)
            Logger.log(LogLevel.WARN, TAG, "COLLECTION_DELETED id=$collectionId")
        }

    private companion object {
        const val TAG = "COLLECTION_DETAIL"

        const val KEY_COLLECTION_ID = "collectionId"
    }
}
