package com.contextos.app.diagnostics

import java.nio.file.Files
import java.nio.file.Path

/**
 * Size-limited, rotating file sink (PLAN.md Fase 4). Pure on the file system:
 * paths are injected, no Android types. `<baseName>` is the current file; when
 * appending a line would exceed [maxFileBytes] the current file becomes
 * `<baseName>.1`, `.1` → `.2`, … and at most [maxFiles] files (current
 * included) are kept — the oldest is deleted first.
 */
class RotatingFileSink(
    private val directory: Path,
    private val baseName: String,
    private val maxFileBytes: Long = DEFAULT_MAX_FILE_BYTES,
    private val maxFiles: Int = DEFAULT_MAX_FILES,
) {
    init {
        Files.createDirectories(directory)
    }

    private val current: Path
        get() = directory.resolve(baseName)

    @Synchronized
    fun append(line: String) {
        if (needsRotation(line)) rotate()
        Files.write(
            current,
            (line + "\n").toByteArray(),
            java.nio.file.StandardOpenOption.CREATE,
            java.nio.file.StandardOpenOption.APPEND,
        )
    }

    /** Oldest → newest: `.<maxFiles-1>` … `.1`, then the current file. */
    @Synchronized
    fun readAll(): List<String> =
        ((maxFiles - 1) downTo 1)
            .map { index -> directory.resolve("$baseName.$index") }
            .filter { Files.exists(it) }
            .flatMap { path -> Files.readAllLines(path) } + Files.readAllLines(current)

    private fun needsRotation(line: String): Boolean {
        val currentSize = if (Files.exists(current)) Files.size(current) else 0
        return currentSize + line.length + 1 > maxFileBytes
    }

    private fun rotate() {
        if (maxFiles <= 1) {
            Files.deleteIfExists(current)
            return
        }
        Files.deleteIfExists(directory.resolve("$baseName.${maxFiles - 1}"))
        for (index in (maxFiles - 2) downTo 1) {
            val from = directory.resolve("$baseName.$index")
            if (Files.exists(from)) Files.move(from, directory.resolve("$baseName.${index + 1}"))
        }
        if (Files.exists(current)) Files.move(current, directory.resolve("$baseName.1"))
    }

    companion object {
        const val DEFAULT_MAX_FILE_BYTES = 64L * 1024

        const val DEFAULT_MAX_FILES = 3
    }
}
