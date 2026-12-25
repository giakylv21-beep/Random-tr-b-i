package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PickHistoryDao {
    @Query("SELECT * FROM pick_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PickHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PickHistoryEntity): Long

    @Update
    suspend fun update(entity: PickHistoryEntity)

    @Query("DELETE FROM pick_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pick_history")
    suspend fun deleteAll()
}
