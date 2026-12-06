package com.contextos.app.diagnostics

import java.io.IOException
import java.nio.file.Path

/**
 * The in-app developer log (PLAN.md Fase 4, §7.1 developer section):
 * - OFF by default — while disabled nothing is buffered or written;
 * - when ON, every line is scrubbed by [Redactor], kept in a [RingBuffer] for
 *   the in-app viewer and appended to a [RotatingFileSink] in app-private
 *   storage for export via SAF;
 * - log only events, states and errors — never entry content or keys (the
 *   redactor is the last line of defense, not a license to log secrets).
 */
object Logger {
    private const val BUFFER_CAPACITY = 200

    private val buffer = RingBuffer<LogLine>(BUFFER_CAPACITY)

    @Volatile
    private var sink: RotatingFileSink? = null

    fun isEnabled(): Boolean = sink != null

    fun enable(logDirectory: Path) {
        synchronized(this) {
            sink = RotatingFileSink(logDirectory, baseName = BASE_NAME)
        }
    }

    fun disable() {
        synchronized(this) {
            sink = null
        }
        synchronized(buffer) {
            buffer.clear()
        }
    }

    fun log(
        level: LogLevel,
        tag: String,
        message: String,
    ) {
        val sink = this.sink ?: return
        val line = LogLine(System.currentTimeMillis(), level, tag, message)
        buffer.add(line)
        try {
            sink.append(line.format())
        } catch (ignored: IOException) {
            // A failing diagnostic sink must never take the app down.
        }
    }

    fun snapshot(): List<LogLine> = buffer.snapshot()

    /** Full content of the on-disk log, oldest → newest; empty while disabled. */
    fun export(): String {
        val sink = this.sink ?: return ""
        return try {
            sink.readAll().joinToString("\n")
        } catch (ignored: IOException) {
            ""
        }
    }

    private const val BASE_NAME = "robin-dev.log"
}
