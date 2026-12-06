package com.contextos.app.sync

import com.contextos.app.model.OriginDevice
import com.contextos.app.model.VersionVector
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.of
import io.kotest.property.checkAll

private val clocks: Arb<VersionVector> =
    Arb.bind(Arb.long(), Arb.long()) { phone, desktop -> VersionVector(phone, desktop) }

private val devices: Arb<OriginDevice> =
    Arb.of(listOf(OriginDevice.PHONE, OriginDevice.DESKTOP))

private fun ClockRelation.dominatesOrEqual(): Boolean = this == ClockRelation.DOMINATES || this == ClockRelation.EQUAL

class VectorClockPropertyTest :
    FunSpec({
        test("compare is antisymmetric, and symmetric on EQUAL and CONCURRENT") {
            checkAll(clocks, clocks) { a, b ->
                when (VectorClock.compare(a, b)) {
                    ClockRelation.DOMINATES -> VectorClock.compare(b, a) shouldBe ClockRelation.DOMINATED
                    ClockRelation.DOMINATED -> VectorClock.compare(b, a) shouldBe ClockRelation.DOMINATES
                    ClockRelation.CONCURRENT -> VectorClock.compare(b, a) shouldBe ClockRelation.CONCURRENT
                    ClockRelation.EQUAL -> VectorClock.compare(b, a) shouldBe ClockRelation.EQUAL
                }
            }
        }

        test("bump is monotone and saturates without touching the other counter") {
            checkAll(clocks, devices) { clock, device ->
                val bumped = VectorClock.bump(clock, device)
                VectorClock.compare(bumped, clock).dominatesOrEqual() shouldBe true
                when (device) {
                    OriginDevice.PHONE -> {
                        bumped.desktop shouldBe clock.desktop
                        (bumped.phone == clock.phone || bumped.phone == clock.phone + 1) shouldBe true
                    }
                    OriginDevice.DESKTOP -> {
                        bumped.phone shouldBe clock.phone
                        (bumped.desktop == clock.desktop || bumped.desktop == clock.desktop + 1) shouldBe true
                    }
                }
            }
        }

        test("merge is the component-wise max: commutative, idempotent and monotone") {
            checkAll(clocks, clocks) { a, b ->
                val merged = VectorClock.merge(a, b)
                merged shouldBe VersionVector(maxOf(a.phone, b.phone), maxOf(a.desktop, b.desktop))
                merged shouldBe VectorClock.merge(b, a)
                merged shouldBe VectorClock.merge(merged, b)
                VectorClock.compare(merged, a).dominatesOrEqual() shouldBe true
                VectorClock.compare(merged, b).dominatesOrEqual() shouldBe true
            }
        }

        test("merging a dominating clock returns it unchanged") {
            checkAll(clocks, clocks) { a, b ->
                if (VectorClock.compare(a, b) == ClockRelation.DOMINATES) {
                    VectorClock.merge(a, b) shouldBe a
                }
            }
        }
    })
