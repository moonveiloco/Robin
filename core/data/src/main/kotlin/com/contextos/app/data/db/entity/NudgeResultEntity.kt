package com.contextos.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.contextos.app.model.SyncState

/**
 * SPECS.md §5.0.6 + sync columns §5.1. Desktop-generated, read-only on the phone.
 * `was_shown` / `was_dismissed` are DEPRECATED (§5.0.6): feedback flows through
 * `nudge_feedback`. Kept in the schema for spec fidelity.
 */
@Entity(
    tableName = "nudge_results",
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collection_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("collection_id"),
    ],
)
data class NudgeResultEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "collection_id")
    val collectionId: String,
    @ColumnInfo(name = "generated_at")
    val generatedAt: Long,
    @ColumnInfo(name = "nudge_text")
    val nudgeText: String,
    @ColumnInfo(name = "nudge_text_hash")
    val nudgeTextHash: String,
    @ColumnInfo(name = "was_shown", defaultValue = "0")
    val wasShown: Boolean = false,
    @ColumnInfo(name = "was_dismissed", defaultValue = "0")
    val wasDismissed: Boolean = false,
    @ColumnInfo(name = "related_entry_ids")
    val relatedEntryIds: String?,
    @ColumnInfo(name = "sync_state", defaultValue = "'LOCAL'")
    val syncState: SyncState = SyncState.LOCAL,
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
    @ColumnInfo(name = "created_by")
    val createdBy: String,
)
