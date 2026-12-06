package com.contextos.app.data.db

/** The `app_settings` keys of SPECS.md §5.0.8, as a single source in code. */
object SettingsKeys {
    const val MODEL_ID = "model_id"
    const val MODEL_TIMEOUT_MINUTES = "model_timeout_minutes"
    const val INFERENCE_TOGGLE_DEFAULT = "inference_toggle_default"
    const val INFERENCE_TIMEOUT_SECONDS = "inference_timeout_seconds"
    const val MAX_RETRY_ATTEMPTS = "max_retry_attempts"
    const val PREFERRED_BACKEND = "preferred_backend"
    const val SMART_FILING_ENABLED = "smart_filing_enabled"
    const val SMART_FILING_REQUIRES_APPROVAL = "smart_filing_requires_approval"
    const val GUEST_MODE_DEFAULT = "guest_mode_default"
    const val SCREENSHOT_IN_PRIVATE_STORAGE = "screenshot_in_private_storage"
    const val EXPORT_INCLUDE_SCREENSHOTS = "export_include_screenshots"
    const val EXPORT_INCLUDE_AUDIO = "export_include_audio"
    const val NUDGE_MASTER_ENABLED = "nudge_master_enabled"
    const val TELEMETRY_ENABLED = "telemetry_enabled"
    const val DEVELOPER_LOGS_ENABLED = "developer_logs_enabled"
}
