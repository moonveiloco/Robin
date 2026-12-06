package com.contextos.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.model.InferenceState
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Insert
    suspend fun insert(entry: EntryEntity)

    @Update
    suspend fun update(entry: EntryEntity)

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun getById(id: String): EntryEntity?

    @Query("SELECT * FROM entries ORDER BY created_at DESC, id DESC")
    fun observeAll(): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries ORDER BY created_at DESC, id DESC")
    suspend fun getAll(): List<EntryEntity>

    /** §5.5 — compare-and-set on the inference state; returns the affected row count. */
    @Query(
        "UPDATE entries SET inference_state = :newState " +
            "WHERE id = :id AND inference_state = :expected",
    )
    suspend fun casInferenceState(
        id: String,
        expected: InferenceState,
        newState: InferenceState,
    ): Int

    @Query("SELECT COUNT(*) FROM entries")
    suspend fun count(): Int
}
