package com.contextos.app.diagnostics

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class RingBufferTest :
    FunSpec({
        test("keeps the most recent items, oldest first") {
            val buffer = RingBuffer<Int>(3)
            (1..5).forEach(buffer::add)

            buffer.snapshot() shouldContainExactly listOf(3, 4, 5)
            buffer.size() shouldBe 3
        }

        test("zero capacity never stores anything") {
            val buffer = RingBuffer<Int>(0)
            buffer.add(1)

            buffer.snapshot() shouldContainExactly emptyList()
        }
    })
