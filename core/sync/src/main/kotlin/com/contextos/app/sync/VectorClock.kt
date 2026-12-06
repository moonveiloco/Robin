package com.contextos.app.sync

import com.contextos.app.model.OriginDevice
import com.contextos.app.model.VersionVector

/** Result of comparing two vector clocks (SPECS.md §5.1, partial order). */
enum class ClockRelation {
    EQUAL,
    DOMINATES,
    DOMINATED,
    CONCURRENT,
}

/**
 * Pure operations on [VersionVector] (SPECS.md §5.4): compare, merge, bump.
 * No I/O, no Android — these fix the invariants for Gruppo B/C wiring later.
 */
object VectorClock {
    /**
     * Partial order of the two clocks: `a` dominates `b` iff both counters of `a`
     * are `>=` (and at least one strictly greater). Incomparable clocks are
     * [ClockRelation.CONCURRENT]; equal clocks are [ClockRelation.EQUAL].
     */
    fun compare(
        a: VersionVector,
        b: VersionVector,
    ): ClockRelation =
        when {
            a == b -> ClockRelation.EQUAL
            a.phone >= b.phone && a.desktop >= b.desktop -> ClockRelation.DOMINATES
            a.phone <= b.phone && a.desktop <= b.desktop -> ClockRelation.DOMINATED
            else -> ClockRelation.CONCURRENT
        }

    /** Component-wise max: the smallest clock dominating both inputs. */
    fun merge(
        a: VersionVector,
        b: VersionVector,
    ): VersionVector =
        VersionVector(
            phone = maxOf(a.phone, b.phone),
            desktop = maxOf(a.desktop, b.desktop),
        )

    /**
     * Increments the caller's own counter (SPECS.md §5.4 `vc_bump`): the phone
     * bumps `phone`, the desktop `desktop`. Counters saturate at Long.MAX_VALUE
     * so the operation stays monotone for any input; real clocks never get near it.
     */
    fun bump(
        clock: VersionVector,
        by: OriginDevice,
    ): VersionVector =
        when (by) {
            OriginDevice.PHONE -> clock.copy(phone = clock.phone.saturatedInc())
            OriginDevice.DESKTOP -> clock.copy(desktop = clock.desktop.saturatedInc())
        }

    private fun Long.saturatedInc(): Long = if (this == Long.MAX_VALUE) this else this + 1
}
