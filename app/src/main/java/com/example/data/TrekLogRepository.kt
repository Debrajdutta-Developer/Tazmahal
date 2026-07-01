package com.example.data

import kotlinx.coroutines.flow.Flow

class TrekLogRepository(private val trekLogDao: TrekLogDao) {
    val allLogs: Flow<List<TrekLog>> = trekLogDao.getAllLogs()

    suspend fun insert(log: TrekLog) {
        trekLogDao.insertLog(log)
    }

    suspend fun deleteById(id: Int) {
        trekLogDao.deleteLogById(id)
    }

    suspend fun clearAll() {
        trekLogDao.clearAllLogs()
    }
}
