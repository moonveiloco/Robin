package com.contextos.app.diagnostics

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class RedactorTest :
    FunSpec({
        test("secret-shaped key=value pairs are masked") {
            Redactor.scrub("opened db with passphrase=s3cr3t-wrapped-blob ok") shouldBe
                "opened db with key=[REDACTED] ok"
            Redactor.scrub("auth token=abcdef1234567890 rejected") shouldBe
                "auth key=[REDACTED] rejected"
        }

        test("event ids and status codes survive") {
            val message = "ENTRY_CREATED id=1d0c9e2a-3b4f-4c5d-8e9f-0a1b2c3d4e5f state=SKIPPED"
            Redactor.scrub(message) shouldBe message
        }

        test("overlong messages are truncated so free text cannot leak") {
            val payload = "user_text=" + "parola ".repeat(80)
            val scrubbed = Redactor.scrub(payload)
            scrubbed.length shouldBe Redactor.MAX_MESSAGE_CHARS + "…[truncated]".length
        }
    })
