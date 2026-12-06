package com.contextos.app.diagnostics

/**
 * Central redaction (PLAN.md Fase 4): every message passes through here before
 * reaching the ring buffer or the file sink. Rules:
 *
 * 1. values of secret-shaped `key=value` pairs are masked (passphrase, password,
 *    secret, token, api key) — protects SQLCipher passphrases and wrapped key
 *    material that could end up in an error message;
 * 2. messages longer than [MAX_MESSAGE_CHARS] are truncated, so a mistaken
 *    free-text payload cannot dump entry content into a log file;
 * 3. event ids (UUIDs, short status codes) survive untouched, keeping the log
 *    useful for the Fase 5–6 device debugging.
 */
object Redactor {
    const val MAX_MESSAGE_CHARS = 200

    private val sensitiveKeyPattern =
        Regex(
            pattern = "(?i)(passphrase|password|secret|token|api[_-]?key|key)\\s*[=:]\\s*\\S+",
        )

    private const val MASK = "key=[REDACTED]"

    private const val TRUNCATION_MARKER = "…[truncated]"

    fun scrub(message: String): String {
        val masked = sensitiveKeyPattern.replace(message, MASK)
        return if (masked.length <= MAX_MESSAGE_CHARS) {
            masked
        } else {
            masked.take(MAX_MESSAGE_CHARS) + TRUNCATION_MARKER
        }
    }
}
