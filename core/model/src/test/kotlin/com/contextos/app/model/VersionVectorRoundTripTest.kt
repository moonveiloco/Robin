package com.contextos.app.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import kotlinx.serialization.SerializationException

class VersionVectorRoundTripTest :
    FunSpec({
        val json = VersionVector.defaultJson

        test("the zero clock serializes to the exact §5.0.4 column literal") {
            json.encodeToString(VersionVector.serializer(), VersionVector.DEFAULT) shouldBe
                """{"phone":0,"desktop":0}"""
        }

        test("JSON round trip is stable for arbitrary counters") {
            checkAll(Arb.long(), Arb.long()) { phone, desktop ->
                val original = VersionVector(phone, desktop)
                val encoded = json.encodeToString(VersionVector.serializer(), original)
                json.decodeFromString(VersionVector.serializer(), encoded) shouldBe original
            }
        }

        test("unknown keys are rejected (strict wire parsing)") {
            shouldThrow<SerializationException> {
                json.decodeFromString(VersionVector.serializer(), """{"phone":1,"desktop":2,"tablet":3}""")
            }
        }
    })
