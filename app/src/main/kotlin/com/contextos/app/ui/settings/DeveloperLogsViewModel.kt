package com.contextos.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contextos.app.data.db.SettingsKeys
import com.contextos.app.data.repository.SettingsRepository
import com.contextos.app.di.AppPaths
import com.contextos.app.diagnostics.LogLevel
import com.contextos.app.diagnostics.LogLine
import com.contextos.app.diagnostics.Logger
import com.contextos.app.ui.common.SUBSCRIBE_TIMEOUT_MS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.nio.file.Files

class DeveloperLogsViewModel(
    private val settings: SettingsRepository,
    private val paths: AppPaths,
) : ViewModel() {
    private val lines = MutableStateFlow<List<LogLine>>(emptyList())

    /** Viewer content: the most recent lines in memory (PLAN.md Fase 4). */
    val logLines: StateFlow<List<LogLine>> = lines

    val enabled: StateFlow<Boolean> =
        settings
            .observe(SettingsKeys.DEVELOPER_LOGS_ENABLED)
            .map { setting -> setting?.value?.toBooleanStrictOrNull() ?: Logger.isEnabled() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS),
                Logger.isEnabled(),
            )

    fun refresh() {
        lines.value = Logger.snapshot()
    }

    fun toggle(enabled: Boolean) =
        viewModelScope.launch {
            settings.set(SettingsKeys.DEVELOPER_LOGS_ENABLED, enabled.toString())
            if (enabled) {
                Files.createDirectories(paths.logsDir.toPath())
                Logger.enable(paths.logsDir.toPath())
                Logger.log(LogLevel.INFO, TAG, "DEVLOGS_ENABLED")
            } else {
                Logger.disable()
            }
            refresh()
        }

    /** Full on-disk log for the SAF export — nothing leaves memory otherwise. */
    fun export(): String = Logger.export()

    private companion object {
        const val TAG = "DEVLOGS"
    }
}
