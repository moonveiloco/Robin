package com.contextos.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.contextos.app.model.SyncState
import com.contextos.app.model.VersionVector

/** SPECS.md §5.0.4 + §5.1 (`notes` carries `version_vector`). */
@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["linked_entry_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("linked_entry_id"),
    ],
)
data class NoteEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "title")
    val title: String?,
    @ColumnInfo(name = "body")
    val body: String,
    @ColumnInfo(name = "linked_entry_id")
    val linkedEntryId: String?,
    @ColumnInfo(name = "sync_state", defaultValue = "'LOCAL'")
    val syncState: SyncState = SyncState.LOCAL,
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
    @ColumnInfo(name = "created_by")
    val createdBy: String,
    @ColumnInfo(name = "version_vector", defaultValue = """'{"phone":0,"desktop":0}'""")
    val versionVector: VersionVector = VersionVector.DEFAULT,
)
