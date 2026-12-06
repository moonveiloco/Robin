package com.contextos.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contextos.app.data.db.SettingsKeys
import com.contextos.app.data.repository.SettingsRepository
import com.contextos.app.di.AppPaths
import com.contextos.app.diagnostics.LogLevel
import com.contextos.app.diagnostics.Logger
import com.contextos.app.ui.common.SUBSCRIBE_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.nio.file.Files

data class SettingsState(
    val guestModeDefault: Boolean = false,
    val screenshotInPrivateStorage: Boolean = true,
    val inferenceToggleDefault: Boolean = true,
    val developerLogsEnabled: Boolean = false,
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val paths: AppPaths,
) : ViewModel() {
    /** §5.0.8 defaults; app_settings overrides as `true`/`false` strings. */
    val state: StateFlow<SettingsState> =
        combine(
            settings.observe(SettingsKeys.GUEST_MODE_DEFAULT),
            settings.observe(SettingsKeys.SCREENSHOT_IN_PRIVATE_STORAGE),
            settings.observe(SettingsKeys.INFERENCE_TOGGLE_DEFAULT),
            settings.observe(SettingsKeys.DEVELOPER_LOGS_ENABLED),
        ) { guest, storage, inference, devLogs ->
            SettingsState(
                guestModeDefault = guest?.value.toBooleanOrNull(false),
                screenshotInPrivateStorage = storage?.value.toBooleanOrNull(true),
                inferenceToggleDefault = inference?.value.toBooleanOrNull(true),
                developerLogsEnabled = devLogs?.value.toBooleanOrNull(false),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), SettingsState())

    fun setGuestModeDefault(enabled: Boolean) = setFlag(SettingsKeys.GUEST_MODE_DEFAULT, enabled)

    fun setScreenshotInPrivateStorage(enabled: Boolean) = setFlag(SettingsKeys.SCREENSHOT_IN_PRIVATE_STORAGE, enabled)

    fun setDeveloperLogsEnabled(enabled: Boolean) =
        viewModelScope.launch {
            settings.set(SettingsKeys.DEVELOPER_LOGS_ENABLED, enabled.toString())
            if (enabled) {
                Files.createDirectories(paths.logsDir.toPath())
                Logger.enable(paths.logsDir.toPath())
                Logger.log(LogLevel.INFO, TAG, "DEVLOGS_ENABLED")
            } else {
                Logger.disable()
            }
        }

    private fun setFlag(
        key: String,
        value: Boolean,
    ) = viewModelScope.launch {
        settings.set(key, value.toString())
        Logger.log(LogLevel.DEBUG, TAG, "SETTING_UPDATED key=$key")
    }

    private fun String?.toBooleanOrNull(default: Boolean): Boolean =
        when (this) {
            "true" -> true
            "false" -> false
            else -> default
        }

    private companion object {
        const val TAG = "SETTINGS"
    }
}
