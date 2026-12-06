package com.contextos.app.model

/**
 * Per-row sync status (SPECS.md §5.1). Written by the data layer from day one
 * even though the transport itself is frozen (Gruppo C).
 */
enum class SyncState {
    LOCAL,
    SYNCED,
    MODIFIED,
    CONFLICT,
}
