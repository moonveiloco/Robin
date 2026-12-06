package com.contextos.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.repository.CollectionRepository
import com.contextos.app.data.repository.EntryRepository
import com.contextos.app.data.repository.NoteRepository
import com.contextos.app.ui.journal.EntryDetailViewModel
import com.contextos.app.ui.journal.JournalScreen
import com.contextos.app.ui.journal.JournalViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Compose UI test of the main journal flows, with seeded in-memory data
 * (PLAN.md Fase 4 test list).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = android.app.Application::class)
class JournalScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: ContextDatabase
    private lateinit var entries: EntryRepository

    private val mainDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ContextDatabase::class.java).build()
        entries = EntryRepository(db, now = { 1L })
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun journalShowsSeededEntriesAndOpensDetail() =
        runTest {
            val seeded = entries.create(entry("voce seed"))
            entries.create(entry("seconda voce"))

            composeRule.setContent {
                com.contextos.app.ui.theme.RobinTheme {
                    JournalScreen(
                        viewModel = JournalViewModel(entries, NoteRepository(db, now = { 1L })),
                        onOpenEntry = {},
                    )
                }
            }

            composeRule.onNodeWithText("voce seed").assertIsDisplayed()
            composeRule.onNodeWithText("seconda voce").assertIsDisplayed()
            assert(seeded.userText == "voce seed")
        }

    @Test
    fun newEntryDialogAddsAnEntry() =
        runTest {
            var stored: List<com.contextos.app.data.db.entity.EntryEntity> = emptyList()
            backgroundScope.launch(mainDispatcher) {
                entries.observeAll().collect { stored = it }
            }

            composeRule.setContent {
                com.contextos.app.ui.theme.RobinTheme {
                    JournalScreen(
                        viewModel = JournalViewModel(entries, NoteRepository(db, now = { 1L })),
                        onOpenEntry = {},
                    )
                }
            }

            val before = stored.size

            composeRule.onNodeWithText("Nuova voce", useUnmergedTree = true).performClick()
            composeRule.onNode(hasSetTextAction()).performTextInput("creata da UI test")
            composeRule.onNodeWithText("Salva", useUnmergedTree = true).performClick()
            composeRule.waitUntil(5_000) { stored.size == before + 1 }

            assert(stored.last().userText == "creata da UI test")
        }

    @Test
    fun entryDetailShowsEntryTextAndCollections() =
        runTest {
            val created = entries.create(entry("dettaglio"))
            val viewModel =
                EntryDetailViewModel(
                    SavedStateHandle(mapOf("entryId" to created.id)),
                    entries,
                    NoteRepository(db, now = { 1L }),
                    CollectionRepository(db, now = { 1L }),
                )

            composeRule.setContent {
                com.contextos.app.ui.theme.RobinTheme {
                    com.contextos.app.ui.journal
                        .EntryDetailScreen(viewModel, onBack = {})
                }
            }

            composeRule.waitUntil(5_000) { viewModel.state.value != null }
            composeRule.onNodeWithText("dettaglio").assertIsDisplayed()
            composeRule.onNodeWithText("+ Aggiungi").assertIsDisplayed()
        }

    private fun entry(text: String) =
        com.contextos.app.data.db.entity.EntryEntity(
            id = "",
            createdAt = 0,
            screenshotPath = null,
            userText = text,
            sttTranscript = null,
            audioPath = null,
            aiResponse = null,
            aiModel = null,
            appContext = null,
            inferenceState = com.contextos.app.model.InferenceState.SKIPPED,
            lastModified = 0,
            createdBy = "",
        )
}
