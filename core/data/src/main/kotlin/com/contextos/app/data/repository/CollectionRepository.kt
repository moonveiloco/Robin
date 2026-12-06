package com.contextos.app.data.repository

import androidx.room.withTransaction
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.db.dao.CollectionDao
import com.contextos.app.data.db.dao.EntryCollectionXrefDao
import com.contextos.app.data.db.entity.CollectionEntity
import com.contextos.app.data.db.entity.EntryCollectionXrefEntity
import com.contextos.app.model.SyncState
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Single write point for `collections` and the OR-Set membership
 * (`entry_collection_xref`, §5.0.3 / §10.7):
 *
 * - membership add/remove are UPSERT + tombstone writes on the caller's own tag
 *   row — a DELETE is never issued on the xref table;
 * - deleting a collection tombstones all its active memberships first (§10.7:
 *   entries are never deleted, they fall to "Uncategorized"), then removes the
 *   collection row itself.
 *
 * Collections merge by `last_modified` (§5.2): no vector clock here.
 */
class CollectionRepository(
    private val db: ContextDatabase,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao: CollectionDao = db.collectionDao()

    private val xrefDao: EntryCollectionXrefDao = db.entryCollectionXrefDao()

    suspend fun create(collection: CollectionEntity): CollectionEntity {
        val ts = now()
        val withDefaults =
            collection.copy(
                id = collection.id.ifBlank { UUID.randomUUID().toString() },
                createdAt = if (collection.createdAt == 0L) ts else collection.createdAt,
                syncState = SyncState.LOCAL,
                lastModified = ts,
                createdBy = DEVICE_TAG,
            )
        dao.insert(withDefaults)
        return withDefaults
    }

    suspend fun update(candidate: CollectionEntity) {
        dao.update(
            candidate.copy(
                lastModified = now(),
                syncState = SyncState.MODIFIED,
            ),
        )
    }

    /** §10.7 — tombstone memberships, then drop the collection row. Entries survive. */
    suspend fun delete(collectionId: String) {
        db.withTransaction {
            xrefDao.tombstoneForCollection(collectionId, now(), SyncState.MODIFIED)
            dao.deleteRow(collectionId)
        }
    }

    /** Adds (or re-activates) the caller's own membership row for the pair. */
    suspend fun assign(
        entryId: String,
        collectionId: String,
    ) {
        xrefDao.upsert(membership(entryId, collectionId, tombstone = false))
    }

    /** Removes membership by tombstoning the caller's own row for the pair (§5.0.3). */
    suspend fun unassign(
        entryId: String,
        collectionId: String,
    ) {
        xrefDao.upsert(membership(entryId, collectionId, tombstone = true))
    }

    fun observeAll(): Flow<List<CollectionEntity>> = dao.observeAll()

    suspend fun getById(id: String): CollectionEntity? = dao.getById(id)

    /** Membership rows of one entry, for the detail screen chips. */
    fun membershipsFor(entryId: String) = xrefDao.observeForEntry(entryId)

    /** Membership rows of one collection, for the detail screen. */
    fun membershipsForCollection(collectionId: String) = xrefDao.observeForCollection(collectionId)

    private fun membership(
        entryId: String,
        collectionId: String,
        tombstone: Boolean,
    ): EntryCollectionXrefEntity {
        val ts = now()
        return EntryCollectionXrefEntity(
            entryId = entryId,
            collectionId = collectionId,
            assignedAt = ts,
            assignedBy = DEVICE_TAG,
            tombstone = tombstone,
            syncState = SyncState.MODIFIED,
            lastModified = ts,
        )
    }
}
