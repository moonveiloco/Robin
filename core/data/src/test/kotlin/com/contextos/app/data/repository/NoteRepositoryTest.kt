package com.contextos.app.data.repository

import android.content.Context
import androidx.room.Room
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.db.entity.NoteEntity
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class NoteRepositoryTest {
    private lateinit var db: ContextDatabase
    private lateinit var repo: NoteRepository

    private var clock = 500L

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication() as Context
        db = Room.inMemoryDatabaseBuilder(context, ContextDatabase::class.java).build()
        repo = NoteRepository(db, now = { ++clock })
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun draft(
        title: String? = "t",
        body: String = "b",
    ) = NoteEntity(
        id = "",
        createdAt = 0,
        updatedAt = 0,
        title = title,
        body = body,
        linkedEntryId = null,
        lastModified = 0,
        createdBy = "",
    )

    @Test
    fun createAssignsIdentityClockAndSyncMetadata() =
        runBlocking<Unit> {
            val created = repo.create(draft())

            created.id.isNotBlank() shouldBe true
            created.createdAt shouldBe 501
            created.updatedAt shouldBe 501
            created.createdBy shouldBe "PHONE"
            created.syncState shouldBe SyncState.LOCAL
            created.versionVector.phone shouldBe 1
            repo.count() shouldBe 1
        }

    @Test
    fun updateBumpsClockAndMarksModified() =
        runBlocking<Unit> {
            val created = repo.create(draft())

            repo.update(created.copy(title = "edited", updatedAt = ++clock))

            val reloaded = repo.getById(created.id)!!
            reloaded.title shouldBe "edited"
            reloaded.versionVector.phone shouldBe 2
            reloaded.syncState shouldBe SyncState.MODIFIED
            reloaded.lastModified shouldBe 503
        }

    @Test
    fun createRequiresUniqueIds() =
        runBlocking<Unit> {
            val note = repo.create(draft())

            val failed = runCatching { repo.create(draft().copy(id = note.id)) }
            failed.isFailure shouldBe true
            repo.count() shouldBe 1
        }
}
