package com.contextos.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.contextos.app.model.SyncState

/**
 * SPECS.md §5.0.5 + sync columns §5.1. Row is CREATE-ONLY (`id` UUID, immutable);
 * the `[MUTABLE: phone]` fields (`approved_by_user`, `approved_at`, `execution_ok`,
 * `error_message`) may only move forward. Desktop-generated at inference time
 * (Gruppo C writes them; the MVP never does).
 */
@Entity(
    tableName = "tool_calls",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entry_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("entry_id"),
    ],
)
data class ToolCallEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "entry_id")
    val entryId: String,
    @ColumnInfo(name = "called_at")
    val calledAt: Long,
    @ColumnInfo(name = "tool_name")
    val toolName: String,
    @ColumnInfo(name = "input_json")
    val inputJson: String,
    @ColumnInfo(name = "validation_ok")
    val validationOk: Boolean,
    @ColumnInfo(name = "requires_approval", defaultValue = "0")
    val requiresApproval: Boolean = false,
    @ColumnInfo(name = "approved_by_user")
    val approvedByUser: Boolean?,
    @ColumnInfo(name = "approved_at")
    val approvedAt: Long?,
    @ColumnInfo(name = "execution_ok")
    val executionOk: Boolean,
    @ColumnInfo(name = "error_message")
    val errorMessage: String?,
    @ColumnInfo(name = "sync_state", defaultValue = "'LOCAL'")
    val syncState: SyncState = SyncState.LOCAL,
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
    @ColumnInfo(name = "created_by")
    val createdBy: String,
)
