package com.example.agent

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.queue.JarvisLocalDatabase
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * P2-6 — long-term memory. Only facts the user explicitly asked Jarvis to
 * remember ("মনে রেখো...") are stored here, on the phone only.
 */
data class MemoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val fact: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)


class MemoryStore(context: Context) {
    private val dao = JarvisLocalDatabase.getInstance(context.applicationContext).memoryDao()

    val memories: Flow<List<MemoryEntity>> = dao.observeAll().map { list -> list.map { MemoryEntity(id = it.id, fact = it.content, createdAtMillis = it.updatedAtMillis) } }

    /** Save a fact the user asked Jarvis to remember. */
    suspend fun remember(fact: String): MemoryEntity? {
        val clean = fact.trim()
        if (clean.isBlank()) return null
        val entity = MemoryEntity(fact = clean)
        dao.upsert(com.example.data.MemoryEntity(id = entity.id, title = clean.take(60), content = clean))
        return entity
    }

    suspend fun forget(id: String) {
        dao.deleteById(id)
    }

    /**
     * Finds stored memories relevant to [text] by keyword overlap.
     * Returns at most [limit] memories, best overlap first. Only memories
     * the user asked to be remembered are ever stored, so only those can
     * come back here.
     */
    suspend fun findRelevant(text: String, limit: Int = 3): List<MemoryEntity> {
        val promptTokens = tokenize(text)
        if (promptTokens.isEmpty()) return emptyList()
        return dao.getAllOnce().map { MemoryEntity(id = it.id, fact = it.content, createdAtMillis = it.updatedAtMillis) }
            .map { memory ->
                val factTokens = tokenize(memory.fact)
                val overlap = promptTokens.count { it in factTokens } +
                    factTokens.count { it in promptTokens && it.length >= 4 }
                memory to overlap
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    private fun tokenize(text: String): Set<String> =
        text.lowercase()
            .split(Regex("[^\\p{L}0-9]+"))
            .filter { it.length >= 2 }
            .toSet()
}
