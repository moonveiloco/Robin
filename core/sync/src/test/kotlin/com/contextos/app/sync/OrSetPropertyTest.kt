package com.contextos.app.sync

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.of
import io.kotest.property.arbitrary.set
import io.kotest.property.checkAll

private const val MAX_ROWS = 10

private const val MAX_OPS = 15

private val entryIds: Arb<String> = Arb.of(listOf("e1", "e2", "e3"))

private val collectionIds: Arb<String> = Arb.of(listOf("c1", "c2", "c3"))

private val assignedBys: Arb<String> = Arb.of(listOf("phone", "desktop"))

private val memberships: Arb<Membership> =
    Arb.bind(entryIds, collectionIds, assignedBys, Arb.boolean()) { entry, collection, by, tombstone ->
        Membership(entry, collection, by, tombstone)
    }

private val membershipSets: Arb<Set<Membership>> = Arb.set(memberships, 0..MAX_ROWS)

private data class Op(
    val byPhone: Boolean,
    val entry: String,
    val collection: String,
    val add: Boolean,
)

private val ops: Arb<Op> =
    Arb.bind(Arb.boolean(), entryIds, collectionIds, Arb.boolean()) { byPhone, entry, collection, add ->
        Op(byPhone, entry, collection, add)
    }

/** Applies the ops performed by one replica: each device only writes its own tag row. */
private fun replicaState(
    ops: List<Op>,
    byPhone: Boolean,
): Set<Membership> {
    val tag = if (byPhone) "phone" else "desktop"
    val rows = mutableMapOf<Pair<String, String>, Boolean>()
    ops.filter { it.byPhone == byPhone }.forEach { op ->
        rows[op.entry to op.collection] = !op.add
    }
    return rows.map { (pair, tombstone) -> Membership(pair.first, pair.second, tag, tombstone) }.toSet()
}

class OrSetPropertyTest :
    FunSpec({
        test("union is commutative") {
            checkAll(membershipSets, membershipSets) { a, b ->
                OrSet.union(a, b) shouldBe OrSet.union(b, a)
            }
        }

        test("union is idempotent: re-merging a synced state changes nothing") {
            checkAll(membershipSets, membershipSets) { a, b ->
                val merged = OrSet.union(a, b)
                OrSet.union(merged, b) shouldBe merged
            }
        }

        test("a pair is active iff it has at least one non-tombstoned row") {
            checkAll(Arb.list(memberships, 0..MAX_ROWS), entryIds, collectionIds) { rows, entry, collection ->
                val expected =
                    rows.any {
                        it.entryId == entry && it.collectionId == collection && !it.tombstone
                    }
                OrSet.active(rows, entry, collection) shouldBe expected
            }
        }

        test("a same-tag conflict resolves to the tombstone (remove-wins)") {
            checkAll(entryIds, collectionIds) { entry, collection ->
                val active = Membership(entry, collection, "phone", tombstone = false)
                val removed = Membership(entry, collection, "phone", tombstone = true)
                OrSet.union(setOf(active), setOf(removed)) shouldBe setOf(removed)
            }
        }

        test("both replicas converge to the same state after a merge, and it is stable") {
            checkAll(Arb.list(ops, 0..MAX_OPS)) { ops ->
                val phone = replicaState(ops, byPhone = true)
                val desktop = replicaState(ops, byPhone = false)
                val phoneMerged = OrSet.union(phone, desktop)
                val desktopMerged = OrSet.union(desktop, phone)
                phoneMerged shouldBe desktopMerged
                OrSet.union(phoneMerged, desktop) shouldBe phoneMerged
            }
        }
    })
