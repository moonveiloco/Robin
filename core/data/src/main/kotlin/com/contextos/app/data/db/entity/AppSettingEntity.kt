package com.contextos.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.contextos.app.model.SyncState

/** SPECS.md §5.0.8 + sync columns §5.1 (key/value store, MAIN_DEVICE-governed overrides §5.2). */
@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey
    @ColumnInfo(name = "key")
    val key: String,
    @ColumnInfo(name = "value")
    val value: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "sync_state", defaultValue = "'LOCAL'")
    val syncState: SyncState = SyncState.LOCAL,
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
    @ColumnInfo(name = "created_by")
    val createdBy: String,
)
