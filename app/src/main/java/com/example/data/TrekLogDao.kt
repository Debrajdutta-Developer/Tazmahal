package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrekLogDao {
    @Query("SELECT * FROM trek_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<TrekLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: TrekLog)

    @Query("DELETE FROM trek_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)

    @Query("DELETE FROM trek_logs")
    suspend fun clearAllLogs()
}
