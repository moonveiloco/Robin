package com.contextos.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.contextos.app.model.SyncState

/**
 * CRDT OR-Set membership (SPECS.md §5.0.3): removal writes `tombstone = 1`,
 * never a DELETE. A pair `(entry_id, collection_id)` is active iff at least one
 * non-tombstoned row exists. No `created_by`: `assigned_by` (in the primary key)
 * already identifies the originating device. FK CASCADE is spec-faithful but is
 * a safety net only — the app never hard-deletes (§10.7).
 */
@Entity(
    tableName = "entry_collection_xref",
    primaryKeys = ["entry_id", "collection_id", "assigned_by"],
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entry_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collection_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("entry_id"),
        Index("collection_id"),
    ],
)
data class EntryCollectionXrefEntity(
    @ColumnInfo(name = "entry_id")
    val entryId: String,
    @ColumnInfo(name = "collection_id")
    val collectionId: String,
    @ColumnInfo(name = "assigned_at")
    val assignedAt: Long,
    @ColumnInfo(name = "assigned_by")
    val assignedBy: String,
    @ColumnInfo(name = "tombstone", defaultValue = "0")
    val tombstone: Boolean = false,
    @ColumnInfo(name = "sync_state", defaultValue = "'LOCAL'")
    val syncState: SyncState = SyncState.LOCAL,
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
)
