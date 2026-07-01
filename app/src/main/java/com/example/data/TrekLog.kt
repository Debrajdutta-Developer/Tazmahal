package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trek_logs")
data class TrekLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val locationId: String,
    val locationName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String,
    val rating: Float,
    val feeling: String
)
