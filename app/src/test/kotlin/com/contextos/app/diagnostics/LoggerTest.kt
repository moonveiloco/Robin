package com.contextos.app.diagnostics

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.nio.file.Files

class LoggerTest :
    FunSpec({
        val directory = Files.createTempDirectory("robin-logger-test")

        afterSpec {
            Files.walk(directory).sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
            Logger.disable()
        }

        test("disabled by default: nothing buffered, nothing written") {
            Logger.isEnabled() shouldBe false

            Logger.log(LogLevel.INFO, "TEST", "should not appear")

            Logger.snapshot().shouldBeEmpty()
            Logger.export() shouldBe ""
        }

        test("enabled: lines are buffered, scrubbed and written to file") {
            Logger.enable(directory)
            Logger.isEnabled() shouldBe true

            Logger.log(LogLevel.INFO, "ENTRY", "ENTRY_CREATED id=e1 state=SKIPPED")
            Logger.log(LogLevel.WARN, "DB", "open passphrase=super-secret-value failed? no")
            Logger.log(LogLevel.ERROR, "X", "boom")

            val lines = Logger.snapshot()
            lines shouldHaveSize (3)
            Logger.export() shouldContain "ENTRY_CREATED id=e1 state=SKIPPED"
            Logger.export() shouldNotContain "super-secret-value"
            Logger.export() shouldContain "key=[REDACTED]"
        }

        test("disable stops writing and clears the viewer") {
            Logger.enable(directory)
            Logger.log(LogLevel.INFO, "TEST", "before disable")

            Logger.disable()

            Logger.log(LogLevel.INFO, "TEST", "after disable")
            Logger.snapshot().shouldBeEmpty()
            Logger.isEnabled() shouldBe false
        }
    })
