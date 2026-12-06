package com.contextos.app.ui.journal

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.db.entity.CollectionEntity
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.data.db.entity.NoteEntity
import com.contextos.app.data.repository.CollectionRepository
import com.contextos.app.data.repository.EntryRepository
import com.contextos.app.data.repository.NoteRepository
import com.contextos.app.model.InferenceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * ViewModel invariants under Robolectric (PLAN.md Fase 4 test list).
 * Room emits on its own executor (outside the test scheduler), so the tests
 * poll real state with a timeout instead of assuming synchronous delivery.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = android.app.Application::class)
class JournalViewModelsTest {
    private lateinit var db: ContextDatabase
    private lateinit var entries: EntryRepository
    private lateinit var notes: NoteRepository
    private lateinit var collections: CollectionRepository

    private val mainDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ContextDatabase::class.java).build()
        entries = EntryRepository(db, now = { 1L })
        notes = NoteRepository(db, now = { 1L })
        collections = CollectionRepository(db, now = { 1L })
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun journalFiltersEntriesByNotesAndErrors() =
        runBlocking<Unit> {
            val plain = entries.create(entry("plain"))
            val noted = entries.create(entry("has note"))
            val broken = entries.create(entry("broken"))
            notes.create(note(body = "n", linked = noted.id))
            entries.casInferenceState(broken.id, InferenceState.SKIPPED, InferenceState.ERROR_PERMANENT)

            val viewModel = JournalViewModel(entries, notes)
            withTimeout(5_000) { viewModel.items.first { it.size == 3 } }
            assertTrue(viewModel.items.value.any { it.entry.id == plain.id })

            viewModel.setFilter(JournalFilter.NOTES)
            withTimeout(5_000) { viewModel.items.first { it.size == 1 } }
            assertEquals(listOf(noted.id), viewModel.items.value.map { it.entry.id })

            viewModel.setFilter(JournalFilter.ERRORS)
            withTimeout(5_000) { viewModel.items.first { it.size == 1 } }
            assertEquals(listOf(broken.id), viewModel.items.value.map { it.entry.id })

            viewModel.setFilter(JournalFilter.ALL)
            withTimeout(5_000) { viewModel.items.first { it.size == 3 } }
        }

    @Test
    fun journalCreateEntryPersistsWithSkippedState() =
        runBlocking<Unit> {
            val viewModel = JournalViewModel(entries, notes)
            viewModel.createEntry("nuova voce")
            viewModel.createEntry("   ")

            withTimeout(5_000) { viewModel.items.first { it.isNotEmpty() } }
            val stored = db.entryDao().getAll()
            assertEquals(1, stored.size)
            assertEquals("nuova voce", stored.single().userText)
            assertEquals(InferenceState.SKIPPED, stored.single().inferenceState)
        }

    @Test
    fun entryDetailPromotesToNoteAndTombstonesMembership() =
        runBlocking<Unit> {
            val created = entries.create(entry("promotable"))
            val collection = collections.create(collection("c"))
            val viewModel =
                EntryDetailViewModel(
                    SavedStateHandle(mapOf("entryId" to created.id)),
                    entries,
                    notes,
                    collections,
                )
            withTimeout(5_000) { viewModel.state.first { it != null } }

            viewModel.promoteToNote()
            viewModel.assignTo(collection.id)
            viewModel.removeFrom(collection.id)

            withTimeout(5_000) {
                while (db.noteDao().getAll().isEmpty()) delay(10)
            }
            val note = db.noteDao().getAll().single()
            assertEquals(created.id, note.linkedEntryId)
            assertEquals(created.userText, note.body)

            withTimeout(5_000) {
                while (db.entryCollectionXrefDao().rowsForEntry(created.id).none { it.tombstone }) delay(10)
            }
            val membership = db.entryCollectionXrefDao().rowsForEntry(created.id).single()
            assertTrue(membership.tombstone)
        }

    @Test
    fun entryDetailForMissingEntryHasNullState() =
        runBlocking<Unit> {
            val viewModel =
                EntryDetailViewModel(
                    SavedStateHandle(mapOf("entryId" to "missing")),
                    entries,
                    notes,
                    collections,
                )
            delay(100)

            assertNull(viewModel.state.value)
        }

    private fun entry(text: String) =
        EntryEntity(
            id = "",
            createdAt = 0,
            screenshotPath = null,
            userText = text,
            sttTranscript = null,
            audioPath = null,
            aiResponse = null,
            aiModel = null,
            appContext = null,
            inferenceState = InferenceState.SKIPPED,
            lastModified = 0,
            createdBy = "",
        )

    private fun note(
        body: String,
        linked: String,
    ) = NoteEntity(
        id = "",
        createdAt = 0,
        updatedAt = 0,
        title = null,
        body = body,
        linkedEntryId = linked,
        lastModified = 0,
        createdBy = "",
    )

    private fun collection(name: String) =
        CollectionEntity(
            id = "",
            name = name,
            description = null,
            aiContextHint = null,
            color = null,
            icon = null,
            createdAt = 0,
            nudgeSchedule = null,
            lastModified = 0,
            createdBy = "",
        )
}
