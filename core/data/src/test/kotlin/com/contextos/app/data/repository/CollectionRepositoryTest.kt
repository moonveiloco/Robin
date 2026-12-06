package com.contextos.app.data.repository

import android.content.Context
import androidx.room.Room
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.db.entity.CollectionEntity
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.model.FiledBy
import com.contextos.app.model.InferenceState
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
 * OR-Set membership at the persistence layer (§5.0.3) plus §10.7 delete
 * semantics: tombstone writes only, entries never deleted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class CollectionRepositoryTest {
    private lateinit var db: ContextDatabase
    private lateinit var collections: CollectionRepository
    private lateinit var entries: EntryRepository

    private var clock = 2_000L

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication() as Context
        db = Room.inMemoryDatabaseBuilder(context, ContextDatabase::class.java).build()
        collections = CollectionRepository(db, now = { ++clock })
        entries = EntryRepository(db, now = { ++clock })
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun newEntry(): EntryEntity =
        entries.create(
            EntryEntity(
                id = "",
                createdAt = 0,
                screenshotPath = null,
                userText = "e",
                sttTranscript = null,
                audioPath = null,
                aiResponse = null,
                aiModel = null,
                appContext = null,
                inferenceState = InferenceState.SKIPPED,
                lastModified = 0,
                createdBy = "",
            ),
        )

    private fun newCollection(name: String) =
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

    @Test
    fun assignUnassignAndReassignUpsertTheSameTagRow() =
        runBlocking<Unit> {
            val entry = newEntry()
            val collection = collections.create(newCollection("c"))
            val xrefDao = db.entryCollectionXrefDao()

            collections.assign(entry.id, collection.id)

            var rows = xrefDao.rowsForEntry(entry.id)
            rows.size shouldBe 1
            rows.single().tombstone shouldBe false

            collections.unassign(entry.id, collection.id)

            rows = xrefDao.rowsForEntry(entry.id)
            rows.size shouldBe 1
            rows.single().tombstone shouldBe true

            collections.assign(entry.id, collection.id)

            rows = xrefDao.rowsForEntry(entry.id)
            rows.size shouldBe 1
            rows.single().tombstone shouldBe false
        }

    @Test
    fun deleteTombstonesMembershipAndKeepsEntries() =
        runBlocking<Unit> {
            val entry1 = newEntry()
            val entry2 = newEntry()
            val collection = collections.create(newCollection("doomed"))
            collections.assign(entry1.id, collection.id)
            collections.assign(entry2.id, collection.id)

            collections.delete(collection.id)

            collections.getById(collection.id) shouldBe null
            db.collectionDao().count() shouldBe 0
            entries.count() shouldBe 2
            entries.getById(entry1.id)!!.filedBy shouldBe FiledBy.USER
            // §5.0.3 CASCADE: with the collection row gone the tombstoned xref rows
            // are removed by the schema's own FK — no DELETE is issued by the repo.
            db.entryCollectionXrefDao().count() shouldBe 0
        }

    @Test
    fun entriesWithoutActiveMembershipAreUncategorized() =
        runBlocking<Unit> {
            val entry = newEntry()
            val collection = collections.create(newCollection("c"))
            collections.assign(entry.id, collection.id)
            collections.unassign(entry.id, collection.id)

            val hasActiveMembership = db.entryCollectionXrefDao().rowsForEntry(entry.id).any { !it.tombstone }
            hasActiveMembership shouldBe false
            entries.count() shouldBe 1
        }
}
