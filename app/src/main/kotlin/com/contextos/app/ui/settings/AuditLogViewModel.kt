package com.contextos.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contextos.app.data.db.entity.AuditLogEntity
import com.contextos.app.data.repository.SettingsRepository
import com.contextos.app.ui.common.SUBSCRIBE_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class AuditLogViewModel(
    settings: SettingsRepository,
) : ViewModel() {
    val events: StateFlow<List<AuditLogEntity>> =
        settings
            .observeAudit(RECENT_LIMIT)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), emptyList())

    private companion object {
        const val RECENT_LIMIT = 100
    }
}
