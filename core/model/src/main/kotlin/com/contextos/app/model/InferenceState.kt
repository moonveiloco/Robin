package com.contextos.app.model

/**
 * Lifecycle of on-device inference for an entry (SPECS.md §5.0.1, §7.4).
 * Gruppo B drives the transitions; in the MVP the repository only ever writes
 * `SKIPPED` / `GUEST` (PLAN.md D2).
 */
enum class InferenceState {
    SKIPPED,
    QUEUED,
    PROCESSING,
    DONE,
    ERROR_PERMANENT,
    GUEST,
}
