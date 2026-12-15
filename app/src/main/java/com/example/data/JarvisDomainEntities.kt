package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "family_identities")
data class FamilyIdentityEntity(
    @PrimaryKey val id: String,
    val photoPath: String,
    val fullName: String,
    val age: Int,
    val relationship: String,
    val callAs: String,
    val embeddingCsv: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "jarvis_memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val category: String = "FACT",
    val isHighPriority: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "smart_reminders")
data class SmartReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dueAtMillis: Long,
    val priority: Int = 1,
    val isExamOrDeadline: Boolean = false,
    val confirmed: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "security_alerts")
data class SecurityAlertEntity(
    @PrimaryKey val id: String,
    val sourceType: String,
    val senderOrNumber: String,
    val summary: String,
    val riskLevel: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Dao
interface FamilyIdentityDao {
    @Query("SELECT * FROM family_identities ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<FamilyIdentityEntity>>

    @Query("SELECT * FROM family_identities")
    suspend fun getAllOnce(): List<FamilyIdentityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FamilyIdentityEntity)

    @Query("DELETE FROM family_identities WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM jarvis_memories ORDER BY isHighPriority DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM jarvis_memories ORDER BY updatedAtMillis DESC")
    suspend fun getAllOnce(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MemoryEntity)

    @Query("DELETE FROM jarvis_memories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM jarvis_memories")
    suspend fun clearAll()
}

@Dao
interface SmartReminderDao {
    @Query("SELECT * FROM smart_reminders ORDER BY dueAtMillis ASC")
    fun observeAll(): Flow<List<SmartReminderEntity>>

    @Query("SELECT * FROM smart_reminders WHERE dueAtMillis >= :fromMillis ORDER BY dueAtMillis ASC")
    suspend fun getUpcoming(fromMillis: Long): List<SmartReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SmartReminderEntity)

    @Query("DELETE FROM smart_reminders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SecurityAlertDao {
    @Query("SELECT * FROM security_alerts ORDER BY timestampMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<SecurityAlertEntity>>

    @Query("SELECT * FROM security_alerts ORDER BY timestampMillis DESC LIMIT 50")
    suspend fun getRecentOnce(): List<SecurityAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: SecurityAlertEntity)

    @Query("DELETE FROM security_alerts")
    suspend fun clearAll()
}

// Compat accessors for pre-sync screens/engine.
val SmartReminderEntity.text: String get() = title
val SmartReminderEntity.remindAtMillis: Long get() = dueAtMillis
val SmartReminderEntity.isCompleted: Boolean get() = false
