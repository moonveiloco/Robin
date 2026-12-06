package com.contextos.app.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Vector clock carried by `entries`, `notes` and `nudge_feedback` (SPECS.md §5.1).
 * Serialized as a JSON object with fixed keys `{"phone":<int>,"desktop":<int>}` —
 * the same literal used as column default in §5.0.4. The compare/merge/bump logic
 * lives in `core/sync` (Fase 2); this type is only the domain shape + wire
 * serialization. Multi-device keys (`<device_id>`) would be a major schema change
 * and stay frozen with Gruppo C.
 */
@Serializable
data class VersionVector(
    val phone: Long = 0,
    val desktop: Long = 0,
) {
    companion object {
        /**
         * Strict wire JSON: unknown keys fail parsing and defaults are always
         * emitted, so the zero clock round-trips to the exact §5.0.4 literal.
         */
        val defaultJson: Json =
            Json {
                encodeDefaults = true
            }

        /** `{"phone":0,"desktop":0}` — column default from SPECS.md §5.0.4. */
        val DEFAULT: VersionVector = VersionVector()
    }
}
