package com.contextos.app.model

/**
 * Single source of truth for the wire-protocol and logical-schema versions
 * (SPECS.md §4, §5.0; PLAN.md D6). Room's own `version` is the migration counter
 * and lives in `ContextDatabase` (starts at 1) — do not confuse the two.
 */
object Protocol {
    const val PROTOCOL_VERSION: String = "2.0"

    const val SCHEMA_VERSION: String = "2.0"
}
