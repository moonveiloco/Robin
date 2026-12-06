package com.contextos.app.data.repository

import android.content.Context
import androidx.room.Room
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.model.FiledBy
import com.contextos.app.model.InferenceState
import com.contextos.app.model.SyncState
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Repository invariants under Robolectric (PLAN.md Fase 3): vc_bump atomic,
 * CAS semantics, tombstone-only membership. SQLCipher itself is covered by the
 * instrumented tests (Gradle Managed Device `api30`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class EntryRepositoryTest {
    private lateinit var db: ContextDatabase
    private lateinit var repo: EntryRepository

    private var clock = 1_000L

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication() as Context
        db = Room.inMemoryDatabaseBuilder(context, ContextDatabase::class.java).build()
        repo = EntryRepository(db, now = { ++clock })
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun draft(userText: String = "hello") =
        EntryEntity(
            id = "",
            createdAt = 0,
            screenshotPath = null,
            screenshotCropped = false,
            userText = userText,
            sttTranscript = null,
            audioPath = null,
            aiResponse = null,
            aiModel = null,
            appContext = null,
            inferenceState = InferenceState.SKIPPED,
            retryCount = 0,
            isGuest = false,
            filedBy = FiledBy.USER,
            lastModified = 0,
            createdBy = "",
        )

    @Test
    fun createAssignsIdentityClockAndSyncMetadata() =
        runBlocking<Unit> {
            val created = repo.create(draft())

            created.id.isNotBlank() shouldBe true
            created.createdAt shouldBe 1_001
            created.lastModified shouldBe 1_001
            created.createdBy shouldBe "PHONE"
            created.syncState shouldBe SyncState.LOCAL
            created.versionVector.phone shouldBe 1
            repo.count() shouldBe 1
        }

    @Test
    fun updateOnPhoneOwnedFieldBumpsClockAndMarksModified() =
        runBlocking<Unit> {
            val created = repo.create(draft())

            repo.update(created.copy(userText = "edited"))

            val reloaded = repo.getById(created.id)!!
            reloaded.userText shouldBe "edited"
            reloaded.versionVector.phone shouldBe 2
            reloaded.versionVector.desktop shouldBe 0
            reloaded.syncState shouldBe SyncState.MODIFIED
            reloaded.lastModified shouldBe 1_002
        }

    @Test
    fun updateOfDesktopOwnedFieldOnlyDoesNotBump() =
        runBlocking<Unit> {
            val created = repo.create(draft())

            repo.update(created.copy(aiResponse = "desktop says", aiModel = "qwen"))

            val reloaded = repo.getById(created.id)!!
            reloaded.versionVector.phone shouldBe 1
            reloaded.syncState shouldBe SyncState.LOCAL
            reloaded.aiResponse shouldBe "desktop says"
        }

    @Test
    fun casTransitionsAreCompareAndSetAndNeverBump() =
        runBlocking<Unit> {
            val created = repo.create(draft())

            repo.casInferenceState(created.id, InferenceState.SKIPPED, InferenceState.QUEUED) shouldBe true
            repo.casInferenceState(created.id, InferenceState.SKIPPED, InferenceState.QUEUED) shouldBe false

            val reloaded = repo.getById(created.id)!!
            reloaded.inferenceState shouldBe InferenceState.QUEUED
            reloaded.versionVector.phone shouldBe 1
            reloaded.syncState shouldBe SyncState.LOCAL
        }
}
