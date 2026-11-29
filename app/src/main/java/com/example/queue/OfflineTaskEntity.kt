package com.example.queue

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.agent.MemoryEntity
import com.example.agent.RoutineEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

object TaskStatus {
    const val PENDING_NETWORK = "PENDING_NETWORK"
    const val RUNNING = "RUNNING"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
    const val CANCELLED = "CANCELLED"
}

object TaskType {
    const val WEB_SEARCH = "WEB_SEARCH"
    const val WEB_CONNECT = "WEB_CONNECT"
    const val WEBSITE_AUDIT = "WEBSITE_AUDIT"
    const val AI_QUERY = "AI_QUERY"
    const val WEB_BUILD = "WEB_BUILD"
    const val APP_DISCOVERY = "APP_DISCOVERY"
    const val PRICE_FINDER = "PRICE_FINDER"
    const val OFFLINE_ACTION = "OFFLINE_ACTION"
}

object TaskPriority {
    const val LOW = 0
    const val NORMAL = 1
    const val HIGH = 2

    fun label(priority: Int): String = when (priority) {
        HIGH -> "HIGH"
        LOW -> "LOW"
        else -> "NORMAL"
    }
}

@Entity(tableName = "offline_tasks")
data class OfflineTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val prompt: String,
    val taskType: String,
    val targetValue: String,
    val status: String = TaskStatus.PENDING_NETWORK,
    val priority: Int = TaskPriority.NORMAL,
    val intentName: String = "UNKNOWN",
    val confidence: Float = 0f,
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val resultSummary: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null,
    // P1-4 — LangGraph-style checkpoint: the last completed step of a
    // multi-step task, so a resume after the network returns continues
    // from here instead of starting over.
    val checkpointStep: String = "",
    val completedSteps: Int = 0,
    val totalSteps: Int = 0
)

/**
 * B30 — chat persistence. One row per chat message. Chat history stays on
 * the phone (Room) and is never uploaded anywhere.
 */
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val sender: String,
    val text: String,
    val timestampMillis: Long,
    val engineRoute: String,
    val isError: Boolean = false,
    // Grounding links stored as a Moshi JSON string.
    val groundingLinksJson: String = "",
    // Agent plan steps stored as a Moshi JSON string (List<String>).
    val agentStepsJson: String = ""
)

/** One row per conversation in the history list. */
data class ConversationSummary(
    val conversationId: String,
    val title: String,
    val lastTimestamp: Long,
    val messageCount: Int
)

@Dao
interface ChatMessageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: ChatMessageEntity)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestampMillis ASC")
    suspend fun getMessagesByConversation(conversationId: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestampMillis ASC")
    fun observeMessagesByConversation(conversationId: String): Flow<List<ChatMessageEntity>>

    @Query(
        """
        SELECT conversationId,
            COALESCE((SELECT text FROM chat_messages m2
                      WHERE m2.conversationId = chat_messages.conversationId
                        AND m2.sender = 'USER'
                      ORDER BY m2.timestampMillis ASC LIMIT 1),
                     (SELECT text FROM chat_messages m3
                      WHERE m3.conversationId = chat_messages.conversationId
                      ORDER BY m3.timestampMillis ASC LIMIT 1), '') AS title,
            MAX(timestampMillis) AS lastTimestamp,
            COUNT(*) AS messageCount
        FROM chat_messages
        GROUP BY conversationId
        ORDER BY lastTimestamp DESC
        """
    )
    fun observeConversations(): Flow<List<ConversationSummary>>

    @Query("SELECT conversationId FROM chat_messages ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLatestConversationId(): String?

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun deleteConversation(conversationId: String)

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId AND timestampMillis > :timestampMillis")
    suspend fun deleteMessagesAfter(conversationId: String, timestampMillis: Long)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessageById(id: String)

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()
}

/**
 * P1-13 — reminders / todos. Same local database, never uploaded.
 * remindAtMillis is the wall-clock time the user asked to be reminded.
 */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val text: String,
    val remindAtMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val isRecurring: Boolean = false
)

@Dao
interface ReminderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Query("SELECT * FROM reminders ORDER BY remindAtMillis ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isCompleted = 0 ORDER BY remindAtMillis ASC")
    suspend fun getPendingReminders(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE isCompleted = 0 AND remindAtMillis <= :upToMillis ORDER BY remindAtMillis ASC")
    suspend fun getDueReminders(upToMillis: Long): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: String): ReminderEntity?

    @Query("UPDATE reminders SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: String, completed: Boolean)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: String)
}

/** Moshi JSON helpers for the JSON-string columns of [ChatMessageEntity]. */
data class StoredGroundingLink(val title: String, val url: String)

object ChatMessageJson {
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val linksAdapter = moshi.adapter<List<StoredGroundingLink>>(
        Types.newParameterizedType(List::class.java, StoredGroundingLink::class.java)
    )
    private val stepsAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )

    fun encodeLinks(links: List<Pair<String, String>>): String =
        runCatching { linksAdapter.toJson(links.map { StoredGroundingLink(it.first, it.second) }) }.getOrDefault("")

    fun decodeLinks(json: String): List<Pair<String, String>> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            linksAdapter.fromJson(json).orEmpty().map { it.title to it.url }
        }.getOrDefault(emptyList())
    }

    fun encodeSteps(steps: List<String>): String =
        runCatching { stepsAdapter.toJson(steps) }.getOrDefault("")

    fun decodeSteps(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return runCatching { stepsAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
    }
}

@Dao
interface OfflineTaskDao {
    @Query(
        """
        SELECT * FROM offline_tasks
        ORDER BY
            CASE WHEN status IN ('PENDING_NETWORK', 'RUNNING') THEN 0 ELSE 1 END,
            priority DESC,
            createdAtMillis DESC
        """
    )
    fun observeAllTasks(): Flow<List<OfflineTaskEntity>>

    @Query("SELECT * FROM offline_tasks WHERE status = :status ORDER BY priority DESC, createdAtMillis ASC")
    suspend fun getTasksByStatus(status: String): List<OfflineTaskEntity>

    @Query("SELECT * FROM offline_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): OfflineTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: OfflineTaskEntity): Long

    @Update
    suspend fun updateTask(task: OfflineTaskEntity)

    @Query("DELETE FROM offline_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM offline_tasks WHERE status = :completedStatus")
    suspend fun clearTasksByStatus(completedStatus: String = TaskStatus.COMPLETED)
}

/**
 * Migration 2 -> 3 (B30 / P1-13 / P2-6 / P2-17): creates the chat history,
 * reminders, memories and routines tables, and adds the P1-4 checkpoint
 * columns to the existing queue table. Old data is kept — no table is
 * dropped here. Deliberately no fallbackToDestructiveMigration: wiping the
 * database on a future version bump would delete the user's chat history.
 */
val MIGRATION_2_3: Migration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chat_messages` (
                `id` TEXT NOT NULL,
                `conversationId` TEXT NOT NULL,
                `sender` TEXT NOT NULL,
                `text` TEXT NOT NULL,
                `timestampMillis` INTEGER NOT NULL,
                `engineRoute` TEXT NOT NULL,
                `isError` INTEGER NOT NULL,
                `groundingLinksJson` TEXT NOT NULL,
                `agentStepsJson` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_conversationId` ON `chat_messages` (`conversationId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `reminders` (
                `id` TEXT NOT NULL,
                `text` TEXT NOT NULL,
                `remindAtMillis` INTEGER NOT NULL,
                `createdAtMillis` INTEGER NOT NULL,
                `isCompleted` INTEGER NOT NULL,
                `isRecurring` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `memories` (
                `id` TEXT NOT NULL,
                `fact` TEXT NOT NULL,
                `createdAtMillis` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `routines` (
                `id` TEXT NOT NULL,
                `trigger` TEXT NOT NULL,
                `action` TEXT NOT NULL,
                `enabled` INTEGER NOT NULL,
                `hourOfDay` INTEGER NOT NULL,
                `minute` INTEGER NOT NULL,
                `lastRunDay` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("ALTER TABLE `offline_tasks` ADD COLUMN `checkpointStep` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `offline_tasks` ADD COLUMN `completedSteps` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `offline_tasks` ADD COLUMN `totalSteps` INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(
    entities = [
        OfflineTaskEntity::class,
        ChatMessageEntity::class,
        ReminderEntity::class,
        MemoryEntity::class,
        RoutineEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class JarvisLocalDatabase : RoomDatabase() {
    abstract fun offlineTaskDao(): OfflineTaskDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun reminderDao(): ReminderDao
    abstract fun memoryDao(): com.example.agent.MemoryDao
    abstract fun routineDao(): com.example.agent.RoutineDao

    companion object {
        @Volatile
        private var INSTANCE: JarvisLocalDatabase? = null

        fun getInstance(context: Context): JarvisLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisLocalDatabase::class.java,
                    "jarvis_offline_core.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
