package com.contextos.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.contextos.app.data.db.entity.NudgeResultEntity
import kotlinx.coroutines.flow.Flow

/** Desktop-generated, read-only on the phone (§5.0.6). */
@Dao
interface NudgeResultDao {
    @Insert
    suspend fun insert(result: NudgeResultEntity)

    @Query("SELECT * FROM nudge_results WHERE id = :id")
    suspend fun getById(id: String): NudgeResultEntity?

    @Query("SELECT * FROM nudge_results ORDER BY generated_at DESC")
    suspend fun getAll(): List<NudgeResultEntity>

    @Query("SELECT * FROM nudge_results ORDER BY generated_at DESC")
    fun observeAll(): Flow<List<NudgeResultEntity>>
}
