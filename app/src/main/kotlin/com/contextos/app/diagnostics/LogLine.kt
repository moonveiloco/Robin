package com.contextos.app.diagnostics

/** Severity of a developer log line (PLAN.md Fase 4). */
enum class LogLevel {
    DEBUG,
    INFO,
    WARN,
    ERROR,
}

/**
 * One developer log line. The API is event-shaped by design: a [LogLine] has a
 * fixed set of whitelisted fields — there is no free-text channel where entry
 * content (user text, transcripts, screenshot data) or SQLCipher keys could
 * travel. [Redactor] still scrubs every message centrally before it reaches a
 * sink, as the last line of defense.
 */
data class LogLine(
    val ts: Long,
    val level: LogLevel,
    val tag: String,
    val message: String,
) {
    /** `ts | level | tag | message` — nothing else ever leaves the app. */
    fun format(): String = "$ts | ${level.name} | $tag | ${Redactor.scrub(message)}"
}
