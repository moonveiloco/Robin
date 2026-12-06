package com.contextos.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contextos.app.data.db.entity.NudgeFeedbackEntity
import kotlinx.coroutines.flow.Flow

/** Phone-owned feedback rows (§5.0.6b). */
@Dao
interface NudgeFeedbackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(feedback: NudgeFeedbackEntity)

    @Query("SELECT * FROM nudge_feedback WHERE nudge_id = :nudgeId")
    suspend fun getById(nudgeId: String): NudgeFeedbackEntity?

    @Query("SELECT * FROM nudge_feedback")
    fun observeAll(): Flow<List<NudgeFeedbackEntity>>
}
