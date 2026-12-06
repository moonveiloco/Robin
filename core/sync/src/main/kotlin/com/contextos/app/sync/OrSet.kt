package com.contextos.app.sync

/**
 * One membership row of the entry↔collection OR-Set (SPECS.md §5.0.3): mirrors
 * `entry_collection_xref` — a row keyed by `(entryId, collectionId, assignedBy)`
 * that is either an active assignment or a tombstone.
 */
data class Membership(
    val entryId: String,
    val collectionId: String,
    val assignedBy: String,
    val tombstone: Boolean,
)

/**
 * CRDT OR-Set semantics over [Membership] rows (SPECS.md §5.0.3, §5.4):
 *
 * - a pair `(entryId, collectionId)` is **active** iff at least one of its rows
 *   is not tombstoned;
 * - removal writes a tombstone row (never a DELETE);
 * - merge is the union of the rows of both devices.
 *
 * Convergence is guaranteed because union is commutative, associative and
 * idempotent. Two documented edge cases of the §5.0.3 schema:
 *
 * 1. Same-tag conflict (the same `(entryId, collectionId, assignedBy)` key known
 *    with different tombstone values on the two devices, e.g. a stale replica):
 *    the tombstone wins. Remove-wins keeps an un-assignment from resurrecting;
 *    a device re-activating its own membership writes its row again and
 *    propagates the full row, which then wins on the next merge.
 * 2. Concurrent add on one device and remove on the other resolve to **active**
 *    (add-wins), a direct consequence of the active-iff rule above.
 *
 * Deeper observed-remove guarantees are transport concerns and stay frozen with
 * Gruppo C (see the §5.4 v3.0 note).
 */
object OrSet {
    /** True iff the pair has at least one non-tombstoned row. */
    fun active(
        memberships: Collection<Membership>,
        entryId: String,
        collectionId: String,
    ): Boolean =
        memberships.any {
            it.entryId == entryId && it.collectionId == collectionId && !it.tombstone
        }

    /**
     * Union of both devices' rows. When the same key appears on both sides,
     * the tombstone wins (see the class KDoc) — the outcome is deterministic
     * and identical on both devices.
     */
    fun union(
        local: Set<Membership>,
        remote: Set<Membership>,
    ): Set<Membership> {
        val merged =
            (remote + local).groupBy {
                Triple(it.entryId, it.collectionId, it.assignedBy)
            }
        return merged.values
            .map { rows ->
                if (rows.size == 1) {
                    rows.single()
                } else {
                    rows.firstOrNull { it.tombstone } ?: rows.first()
                }
            }.toSet()
    }
}
