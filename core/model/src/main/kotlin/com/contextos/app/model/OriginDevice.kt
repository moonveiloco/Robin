package com.contextos.app.model

/**
 * Which device generated a row (SPECS.md §5.0.7, `audit_log.origin_device`).
 * Free-form device identifiers (`created_by`, `assigned_by`, `updated_by`) are
 * plain strings instead, reserved for future multi-device ids (§5.1).
 */
enum class OriginDevice {
    PHONE,
    DESKTOP,
}
