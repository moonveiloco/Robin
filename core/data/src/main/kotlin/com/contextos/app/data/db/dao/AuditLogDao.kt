package com.contextos.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.contextos.app.data.db.entity.AuditLogEntity
import kotlinx.coroutines.flow.Flow

/** Append-only (§5.0.7): rows are written once and never mutated or removed. */
@Dao
interface AuditLogDao {
    @Insert
    suspend fun insert(row: AuditLogEntity)

    @Query("SELECT * FROM audit_log ORDER BY ts DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_log ORDER BY ts DESC, id DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<AuditLogEntity>

    @Query("SELECT COUNT(*) FROM audit_log")
    suspend fun count(): Int
}
