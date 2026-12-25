package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedCircuitDao {
    @Query("SELECT * FROM saved_circuits ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SavedCircuitEntity>>

    @Query("SELECT * FROM saved_circuits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedCircuitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedCircuitEntity)

    @Query("DELETE FROM saved_circuits WHERE id = :id")
    suspend fun deleteById(id: String)
}
