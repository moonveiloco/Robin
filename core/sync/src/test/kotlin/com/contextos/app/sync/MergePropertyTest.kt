package com.contextos.app.sync

import com.contextos.app.model.FiledBy
import com.contextos.app.model.InferenceState
import com.contextos.app.model.OriginDevice
import com.contextos.app.model.VersionVector
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.of
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val MAX_RETRY = 64

private val clocks: Arb<VersionVector> =
    Arb.bind(Arb.long(), Arb.long()) { phone, desktop -> VersionVector(phone, desktop) }

private val devices: Arb<OriginDevice> =
    Arb.of(listOf(OriginDevice.PHONE, OriginDevice.DESKTOP))

private val maybeString: Arb<String?> =
    arbitrary {
        if (Arb.boolean().next()) null else Arb.string().next()
    }

private val entryFields: Arb<EntryFields> =
    arbitrary {
        EntryFields(
            screenshotPath = maybeString.next(),
            userText = maybeString.next(),
            sttTranscript = maybeString.next(),
            audioPath = maybeString.next(),
            filedBy = Arb.of(FiledBy.entries).next(),
            aiResponse = maybeString.next(),
            aiModel = maybeString.next(),
            inferenceState = Arb.of(InferenceState.entries).next(),
            appContext = maybeString.next(),
            retryCount = Arb.int(0..MAX_RETRY).next(),
        )
    }

private val noteFields: Arb<NoteFields> =
    arbitrary {
        NoteFields(
            title = maybeString.next(),
            body = Arb.string().next(),
            linkedEntryId = maybeString.next(),
            updatedAt = Arb.long().next(),
        )
    }

class MergePropertyTest :
    FunSpec({
        test("entries: owned fields are never touched by the merge") {
            checkAll(entryFields, entryFields, clocks, clocks, devices) { phone, desktop, pc, dc, main ->
                val result = Merge.mergeEntries(phone, pc, desktop, dc, main)
                result.fields.screenshotPath shouldBe phone.screenshotPath
                result.fields.userText shouldBe phone.userText
                result.fields.sttTranscript shouldBe phone.sttTranscript
                result.fields.audioPath shouldBe phone.audioPath
                result.fields.filedBy shouldBe phone.filedBy
                result.fields.aiResponse shouldBe desktop.aiResponse
                result.fields.aiModel shouldBe desktop.aiModel
                result.fields.inferenceState shouldBe desktop.inferenceState
            }
        }

        test("entries: shared fields follow the clock relation, concurrent ties break on MAIN_DEVICE") {
            checkAll(entryFields, entryFields, clocks, clocks, devices) { phone, desktop, pc, dc, main ->
                val result = Merge.mergeEntries(phone, pc, desktop, dc, main)
                when (VectorClock.compare(pc, dc)) {
                    ClockRelation.DOMINATES, ClockRelation.EQUAL -> {
                        result.fields.appContext shouldBe phone.appContext
                        result.fields.retryCount shouldBe phone.retryCount
                        result.conflict shouldBe false
                    }
                    ClockRelation.DOMINATED -> {
                        result.fields.appContext shouldBe desktop.appContext
                        result.fields.retryCount shouldBe desktop.retryCount
                        result.conflict shouldBe false
                    }
                    ClockRelation.CONCURRENT -> {
                        val fromPhone = main == OriginDevice.PHONE
                        result.fields.appContext shouldBe
                            (if (fromPhone) phone.appContext else desktop.appContext)
                        result.fields.retryCount shouldBe
                            (if (fromPhone) phone.retryCount else desktop.retryCount)
                        result.conflict shouldBe true
                    }
                }
            }
        }

        test("notes: title/body always come from the phone, shared fields follow the clock") {
            checkAll(noteFields, noteFields, clocks, clocks, devices) { phone, desktop, pc, dc, main ->
                val result = Merge.mergeNotes(phone, pc, desktop, dc, main)
                result.fields.title shouldBe phone.title
                result.fields.body shouldBe phone.body
                when (VectorClock.compare(pc, dc)) {
                    ClockRelation.DOMINATED -> {
                        result.fields.linkedEntryId shouldBe desktop.linkedEntryId
                        result.fields.updatedAt shouldBe desktop.updatedAt
                        result.conflict shouldBe false
                    }
                    ClockRelation.CONCURRENT -> {
                        val fromPhone = main == OriginDevice.PHONE
                        result.fields.linkedEntryId shouldBe
                            (if (fromPhone) phone.linkedEntryId else desktop.linkedEntryId)
                        result.fields.updatedAt shouldBe
                            (if (fromPhone) phone.updatedAt else desktop.updatedAt)
                        result.conflict shouldBe true
                    }
                    else -> {
                        result.fields.linkedEntryId shouldBe phone.linkedEntryId
                        result.fields.updatedAt shouldBe phone.updatedAt
                        result.conflict shouldBe false
                    }
                }
            }
        }

        test("merge is deterministic: same inputs, same result") {
            checkAll(entryFields, entryFields, clocks, clocks, devices) { phone, desktop, pc, dc, main ->
                val first = Merge.mergeEntries(phone, pc, desktop, dc, main)
                val second = Merge.mergeEntries(phone, pc, desktop, dc, main)
                second shouldBe first
            }
        }
    })
