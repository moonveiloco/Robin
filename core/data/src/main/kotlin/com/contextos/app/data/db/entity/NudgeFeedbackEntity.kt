package com.contextos.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.contextos.app.model.SyncState
import com.contextos.app.model.VersionVector

/**
 * SPECS.md §5.0.6b — replicated 1:1 from the spec SQL, which is already complete:
 * it uses `updated_by` instead of `created_by` and carries `version_vector`.
 */
@Entity(
    tableName = "nudge_feedback",
    foreignKeys = [
        ForeignKey(
            entity = NudgeResultEntity::class,
            parentColumns = ["id"],
            childColumns = ["nudge_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("nudge_id"),
    ],
)
data class NudgeFeedbackEntity(
    @PrimaryKey
    @ColumnInfo(name = "nudge_id")
    val nudgeId: String,
    @ColumnInfo(name = "was_shown", defaultValue = "0")
    val wasShown: Boolean = false,
    @ColumnInfo(name = "shown_at")
    val shownAt: Long?,
    @ColumnInfo(name = "was_dismissed", defaultValue = "0")
    val wasDismissed: Boolean = false,
    @ColumnInfo(name = "dismissed_at")
    val dismissedAt: Long?,
    @ColumnInfo(name = "updated_by")
    val updatedBy: String,
    @ColumnInfo(name = "version_vector", defaultValue = """'{"phone":0,"desktop":0}'""")
    val versionVector: VersionVector = VersionVector.DEFAULT,
    @ColumnInfo(name = "sync_state", defaultValue = "'LOCAL'")
    val syncState: SyncState = SyncState.LOCAL,
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
)
