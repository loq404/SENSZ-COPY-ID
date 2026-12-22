package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameIdDao {
    @Query("SELECT * FROM game_ids ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<GameIdEntity>>

    @Query("SELECT * FROM game_ids ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<GameIdEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM game_ids")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: GameIdEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<GameIdEntity>)

    @Update
    suspend fun update(entity: GameIdEntity)

    @Query("DELETE FROM game_ids WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM game_ids")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<GameIdEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }
}
