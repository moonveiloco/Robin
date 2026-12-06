package com.contextos.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.contextos.app.data.db.entity.CollectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {
    @Insert
    suspend fun insert(collection: CollectionEntity)

    @Update
    suspend fun update(collection: CollectionEntity)

    @Query("SELECT * FROM collections WHERE id = :id")
    suspend fun getById(id: String): CollectionEntity?

    @Query("SELECT * FROM collections ORDER BY name ASC, id ASC")
    fun observeAll(): Flow<List<CollectionEntity>>

    /** Row-level delete of the collection itself (§10.7); memberships are tombstoned first. */
    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteRow(id: String)

    @Query("SELECT COUNT(*) FROM collections")
    suspend fun count(): Int
}
