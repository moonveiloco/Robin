package com.contextos.app.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ProtocolTest :
    StringSpec({
        "PROTOCOL_VERSION matches the wire version of SPECS §4" {
            Protocol.PROTOCOL_VERSION shouldBe "2.0"
        }

        "SCHEMA_VERSION matches the logical schema version of SPECS §5.0" {
            Protocol.SCHEMA_VERSION shouldBe "2.0"
        }
    })
