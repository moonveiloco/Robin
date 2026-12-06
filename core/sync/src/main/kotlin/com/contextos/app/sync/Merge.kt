package com.contextos.app.sync

import com.contextos.app.model.FiledBy
import com.contextos.app.model.InferenceState
import com.contextos.app.model.OriginDevice
import com.contextos.app.model.VersionVector

/**
 * The entry fields that participate in field-level merge (SPECS.md §5.4).
 * Ownership map:
 * - phone-owned: `screenshotPath`, `userText`, `sttTranscript`, `audioPath`, `filedBy`
 * - desktop-owned: `aiResponse`, `aiModel`, `inferenceState`
 * - shared (vector clock wins; concurrent → MAIN_DEVICE tie-break): `appContext`, `retryCount`
 *
 * Creation-time immutables (`id`, `createdAt`, `screenshotCropped`, `isGuest`) and the
 * collection membership (OR-Set, see [OrSet]) are not part of the field merge.
 */
data class EntryFields(
    // phone-owned
    val screenshotPath: String?,
    val userText: String?,
    val sttTranscript: String?,
    val audioPath: String?,
    val filedBy: FiledBy,
    // desktop-owned
    val aiResponse: String?,
    val aiModel: String?,
    val inferenceState: InferenceState,
    // shared
    val appContext: String?,
    val retryCount: Int,
)

/**
 * The note fields that participate in field-level merge (SPECS.md §5.4).
 * Ownership map:
 * - phone-owned: `title`, `body` (the desktop does not generate notes autonomously in v2.0)
 * - desktop-owned: none
 * - shared (vector clock wins; concurrent → MAIN_DEVICE tie-break): `linkedEntryId`, `updatedAt`
 */
data class NoteFields(
    // phone-owned
    val title: String?,
    val body: String,
    // shared
    val linkedEntryId: String?,
    val updatedAt: Long,
)

/**
 * Outcome of a deterministic field-level merge. [conflict] is true only when the
 * two clocks were concurrent and the MAIN_DEVICE authority tie-break was applied —
 * the caller logs it to `audit_log` as `CONFLICT` (wiring, not this module).
 */
data class MergeResult<T>(
    val fields: T,
    val conflict: Boolean,
)

private data class SharedResolution(
    val source: OriginDevice,
    val conflict: Boolean,
)

/**
 * Pure field-level merge primitives (SPECS.md §5.4). Parameters are role-typed:
 * `phone` is the current phone replica row, `desktop` the current desktop replica
 * row — both devices call the same function with the same roles, so the result is
 * identical wherever it is computed. Determinism comes from the vector clocks and
 * the MAIN_DEVICE tie-break, never from wall-clock (§5.1).
 *
 * Precedence:
 * 1. Phone-owned fields always come from the phone's replica.
 * 2. Desktop-owned fields always come from the desktop's replica.
 * 3. Shared fields follow the clock relation: dominated clock loses; equal clocks
 *    are assumed divergence-free (the bump policy guarantees it) and resolve to
 *    the phone replica; concurrent clocks tie-break on MAIN_DEVICE authority.
 */
object Merge {
    fun mergeEntries(
        phone: EntryFields,
        phoneClock: VersionVector,
        desktop: EntryFields,
        desktopClock: VersionVector,
        mainDevice: OriginDevice,
    ): MergeResult<EntryFields> {
        val shared = resolveShared(phoneClock, desktopClock, mainDevice)
        val merged =
            EntryFields(
                screenshotPath = phone.screenshotPath,
                userText = phone.userText,
                sttTranscript = phone.sttTranscript,
                audioPath = phone.audioPath,
                filedBy = phone.filedBy,
                aiResponse = desktop.aiResponse,
                aiModel = desktop.aiModel,
                inferenceState = desktop.inferenceState,
                appContext = shared.pick(phone.appContext, desktop.appContext),
                retryCount = shared.pick(phone.retryCount, desktop.retryCount),
            )
        return MergeResult(merged, shared.conflict)
    }

    fun mergeNotes(
        phone: NoteFields,
        phoneClock: VersionVector,
        desktop: NoteFields,
        desktopClock: VersionVector,
        mainDevice: OriginDevice,
    ): MergeResult<NoteFields> {
        val shared = resolveShared(phoneClock, desktopClock, mainDevice)
        val merged =
            NoteFields(
                title = phone.title,
                body = phone.body,
                linkedEntryId = shared.pick(phone.linkedEntryId, desktop.linkedEntryId),
                updatedAt = shared.pick(phone.updatedAt, desktop.updatedAt),
            )
        return MergeResult(merged, shared.conflict)
    }

    private fun resolveShared(
        phoneClock: VersionVector,
        desktopClock: VersionVector,
        mainDevice: OriginDevice,
    ): SharedResolution =
        when (VectorClock.compare(phoneClock, desktopClock)) {
            ClockRelation.EQUAL -> SharedResolution(OriginDevice.PHONE, conflict = false)
            ClockRelation.DOMINATES -> SharedResolution(OriginDevice.PHONE, conflict = false)
            ClockRelation.DOMINATED -> SharedResolution(OriginDevice.DESKTOP, conflict = false)
            ClockRelation.CONCURRENT -> SharedResolution(mainDevice, conflict = true)
        }

    private fun <T> SharedResolution.pick(
        phoneValue: T,
        desktopValue: T,
    ): T = if (source == OriginDevice.PHONE) phoneValue else desktopValue
}
