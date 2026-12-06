package com.contextos.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.contextos.app.data.db.entity.ToolCallEntity

/**
 * Create-only rows (§5.0.5): rows are immutable except for the `[MUTABLE: phone]`
 * fields, which only move forward — the WHERE guards below enforce it.
 */
@Dao
interface ToolCallDao {
    @Insert
    suspend fun insert(toolCall: ToolCallEntity)

    @Query("SELECT * FROM tool_calls WHERE id = :id")
    suspend fun getById(id: String): ToolCallEntity?

    @Query("SELECT * FROM tool_calls ORDER BY called_at DESC")
    suspend fun getAll(): List<ToolCallEntity>

    @Query(
        "UPDATE tool_calls SET approved_by_user = :approved, approved_at = :at " +
            "WHERE id = :id AND approved_by_user IS NULL",
    )
    suspend fun recordApproval(
        id: String,
        approved: Boolean,
        at: Long,
    ): Int

    @Query(
        "UPDATE tool_calls SET execution_ok = :ok, error_message = :error " +
            "WHERE id = :id AND approved_at IS NOT NULL AND execution_ok = 0 AND error_message IS NULL",
    )
    suspend fun recordExecution(
        id: String,
        ok: Boolean,
        error: String?,
    ): Int
}
