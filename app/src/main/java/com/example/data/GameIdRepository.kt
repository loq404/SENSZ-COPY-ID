package com.example.data

import com.example.util.IdParser
import kotlinx.coroutines.flow.Flow

class GameIdRepository(private val dao: GameIdDao) {

    val entriesFlow: Flow<List<GameIdEntity>> = dao.observeAll()

    suspend fun getAllOnce(): List<GameIdEntity> = dao.getAllOnce()

    suspend fun addSingle(rawLine: String): Boolean {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return false
        val nextOrder = dao.getMaxSortOrder() + 1
        dao.insert(GameIdEntity(rawText = trimmed, sortOrder = nextOrder))
        return true
    }

    suspend fun importLines(rawContent: String, replaceExisting: Boolean): Int {
        val lines = IdParser.parseLines(rawContent)
        if (lines.isEmpty()) return 0
        if (replaceExisting) {
            val entities = lines.mapIndexed { index, text ->
                GameIdEntity(rawText = text, sortOrder = index)
            }
            dao.replaceAll(entities)
        } else {
            val baseOrder = dao.getMaxSortOrder() + 1
            val entities = lines.mapIndexed { index, text ->
                GameIdEntity(rawText = text, sortOrder = baseOrder + index)
            }
            dao.insertAll(entities)
        }
        return lines.size
    }

    suspend fun updateEntry(entity: GameIdEntity, newText: String): Boolean {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return false
        dao.update(entity.copy(rawText = trimmed))
        return true
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }

    fun exportToTxt(entries: List<GameIdEntity>): String {
        return entries.joinToString(separator = "\n") { it.rawText }
    }
}
