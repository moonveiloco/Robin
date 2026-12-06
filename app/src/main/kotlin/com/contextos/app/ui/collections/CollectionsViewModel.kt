package com.contextos.app.ui.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contextos.app.data.db.entity.CollectionEntity
import com.contextos.app.data.repository.CollectionRepository
import com.contextos.app.diagnostics.LogLevel
import com.contextos.app.diagnostics.Logger
import com.contextos.app.ui.common.SUBSCRIBE_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CollectionsViewModel(
    private val collections: CollectionRepository,
) : ViewModel() {
    val collectionsList: StateFlow<List<CollectionEntity>> =
        collections
            .observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), emptyList())

    fun create(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val created =
                collections.create(
                    CollectionEntity(
                        id = "",
                        name = name.trim(),
                        description = null,
                        aiContextHint = null,
                        color = null,
                        icon = null,
                        createdAt = 0,
                        nudgeSchedule = null,
                        lastModified = 0,
                        createdBy = "",
                    ),
                )
            Logger.log(LogLevel.INFO, TAG, "COLLECTION_CREATED id=${created.id}")
        }
    }

    private companion object {
        const val TAG = "COLLECTIONS"
    }
}
