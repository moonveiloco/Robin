package com.contextos.app.diagnostics

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.nio.file.Files
import kotlin.io.path.readText

class RotatingFileSinkTest :
    FunSpec({
        val directory = Files.createTempDirectory("robin-log-test")

        afterTest { Files.walk(directory).sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) } }

        test("appends under the size limit without rotating") {
            val sink = RotatingFileSink(directory, "test.log", maxFileBytes = 1024)

            repeat(5) { sink.append("line $it") }

            sink.readAll() shouldHaveSize (5)
            directory.resolve("test.log").readText() shouldContain "line 4"
        }

        test("rotates when the size limit is hit and keeps only maxFiles") {
            val sink = RotatingFileSink(directory, "test.log", maxFileBytes = 64, maxFiles = 2)
            val filler = "x".repeat(60)

            repeat(6) { sink.append("line$it $filler") }

            val files = Files.list(directory).filter { it.fileName.toString().startsWith("test.log") }.toList()
            files.size shouldBe 2
            val all = sink.readAll().joinToString("\n")
            all shouldContain "line5"
            all shouldNotContain "line0"
        }

        test("readAll orders oldest to newest across rotations") {
            val sink = RotatingFileSink(directory, "test.log", maxFileBytes = 40, maxFiles = 3)
            sink.append("first")
            sink.append("second")
            sink.append("third") // first rolls to .1

            sink.readAll().firstOrNull { it.contains("first") } shouldBe "first"
            sink.readAll().last() shouldContain "third"
        }
    })
