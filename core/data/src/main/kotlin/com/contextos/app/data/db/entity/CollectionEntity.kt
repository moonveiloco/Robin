package com.contextos.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.contextos.app.model.SyncState

/** SPECS.md §5.0.2 + sync columns §5.1 (no `version_vector`: merge is `last_modified`, §5.2). */
@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "description")
    val description: String?,
    @ColumnInfo(name = "ai_context_hint")
    val aiContextHint: String?,
    @ColumnInfo(name = "color")
    val color: String?,
    @ColumnInfo(name = "icon")
    val icon: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "smart_filing_enabled", defaultValue = "0")
    val smartFilingEnabled: Boolean = false,
    @ColumnInfo(name = "nudge_enabled", defaultValue = "0")
    val nudgeEnabled: Boolean = false,
    @ColumnInfo(name = "nudge_schedule")
    val nudgeSchedule: String?,
    @ColumnInfo(name = "sync_state", defaultValue = "'LOCAL'")
    val syncState: SyncState = SyncState.LOCAL,
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
    @ColumnInfo(name = "created_by")
    val createdBy: String,
)
