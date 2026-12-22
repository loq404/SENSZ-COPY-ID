package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_ids")
data class GameIdEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawText: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
