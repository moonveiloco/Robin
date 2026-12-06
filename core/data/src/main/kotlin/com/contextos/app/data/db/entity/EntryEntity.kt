package com.contextos.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.contextos.app.model.FiledBy
import com.contextos.app.model.InferenceState
import com.contextos.app.model.SyncState
import com.contextos.app.model.VersionVector

/**
 * SPECS.md §5.0.1 + sync columns §5.1 (`entries` is one of the three tables that
 * carries `version_vector`). `inference_state` has no SQL default: the repository
 * decides the initial state (`SKIPPED` in MVP, `GUEST` in guest mode — PLAN.md D2).
 */
@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "screenshot_path")
    val screenshotPath: String?,
    @ColumnInfo(name = "screenshot_cropped", defaultValue = "0")
    val screenshotCropped: Boolean = false,
    @ColumnInfo(name = "user_text")
    val userText: String?,
    @ColumnInfo(name = "stt_transcript")
    val sttTranscript: String?,
    @ColumnInfo(name = "audio_path")
    val audioPath: String?,
    @ColumnInfo(name = "ai_response")
    val aiResponse: String?,
    @ColumnInfo(name = "ai_model")
    val aiModel: String?,
    @ColumnInfo(name = "app_context")
    val appContext: String?,
    @ColumnInfo(name = "inference_state")
    val inferenceState: InferenceState,
    @ColumnInfo(name = "retry_count", defaultValue = "0")
    val retryCount: Int = 0,
    @ColumnInfo(name = "is_guest", defaultValue = "0")
    val isGuest: Boolean = false,
    @ColumnInfo(name = "filed_by", defaultValue = "'USER'")
    val filedBy: FiledBy = FiledBy.USER,
    @ColumnInfo(name = "sync_state", defaultValue = "'LOCAL'")
    val syncState: SyncState = SyncState.LOCAL,
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
    @ColumnInfo(name = "created_by")
    val createdBy: String,
    @ColumnInfo(name = "version_vector", defaultValue = """'{"phone":0,"desktop":0}'""")
    val versionVector: VersionVector = VersionVector.DEFAULT,
)
