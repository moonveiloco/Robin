package com.contextos.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contextos.app.data.db.entity.EntryCollectionXrefEntity
import com.contextos.app.model.SyncState
import kotlinx.coroutines.flow.Flow

/**
 * OR-Set membership DAO (§5.0.3): assignment is an UPSERT of the caller's own
 * tag row, removal writes a tombstone row. No DELETE is ever issued here —
 * row removal happens only via the FK CASCADE when a collection is deleted
 * (§10.7, spec-faithful §5.0.3).
 */
@Dao
interface EntryCollectionXrefDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: EntryCollectionXrefEntity)

    @Query(
        "UPDATE entry_collection_xref SET tombstone = 1, last_modified = :at, " +
            "sync_state = :state WHERE collection_id = :collectionId AND tombstone = 0",
    )
    suspend fun tombstoneForCollection(
        collectionId: String,
        at: Long,
        state: SyncState,
    ): Int

    @Query("SELECT * FROM entry_collection_xref")
    suspend fun getAll(): List<EntryCollectionXrefEntity>

    @Query("SELECT * FROM entry_collection_xref WHERE entry_id = :entryId")
    suspend fun rowsForEntry(entryId: String): List<EntryCollectionXrefEntity>

    @Query("SELECT * FROM entry_collection_xref WHERE entry_id = :entryId")
    fun observeForEntry(entryId: String): Flow<List<EntryCollectionXrefEntity>>

    @Query("SELECT * FROM entry_collection_xref WHERE collection_id = :collectionId")
    fun observeForCollection(collectionId: String): Flow<List<EntryCollectionXrefEntity>>

    @Query("SELECT * FROM entry_collection_xref")
    fun observeAll(): Flow<List<EntryCollectionXrefEntity>>

    @Query("SELECT COUNT(*) FROM entry_collection_xref")
    suspend fun count(): Int
}
