package com.contextos.app.di

import java.io.File

/** App-private paths, bound once and injected where needed (no Context in ViewModels). */
class AppPaths(
    val filesDir: File,
) {
    val logsDir: File
        get() = File(filesDir, "logs")
}
