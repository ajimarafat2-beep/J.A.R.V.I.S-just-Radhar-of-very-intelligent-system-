package com.example.agent

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.queue.JarvisLocalDatabase
import java.util.Calendar
import java.util.UUID
import kotlinx.coroutines.runBlocking

/**
 * P2-17 — routines. A routine is a trigger (what/when) plus the action
 * Jarvis should do. Time-based routines are checked by [RoutineEngine.checkDue],
 * which Slice C's WorkManager worker calls on schedule.
 */
data class Routine(
    val trigger: String,
    val action: String,
    val enabled: Boolean
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val trigger: String,
    val action: String,
    val enabled: Boolean = true,
    // Time of day the routine runs (also parsed from trigger "HH:mm" when present).
    val hourOfDay: Int = 8,
    val minute: Int = 0,
    // yyyy-MM-dd of the last day this routine fired, so it runs once a day.
    val lastRunDay: String = ""
)

@Dao
interface RoutineDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(routine: RoutineEntity)

    @Query("SELECT * FROM routines ORDER BY hourOfDay ASC, minute ASC")
    suspend fun getAllRoutines(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE enabled = 1")
    suspend fun getEnabledRoutines(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    suspend fun getRoutineById(id: String): RoutineEntity?

    @Query("UPDATE routines SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE routines SET lastRunDay = :day WHERE id = :id")
    suspend fun markRun(id: String, day: String)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutineById(id: String)
}

class RoutineEngine(context: Context) {
    private val dao = JarvisLocalDatabase.getInstance(context.applicationContext).routineDao()

    /**
     * Time-based routine check. Returns the list of actions that are due
     * right now (enabled, scheduled for this hour/minute, not yet run
     * today). The caller (Slice C's WorkManager worker) runs each returned
     * action. Due routines are marked as run for today, so they fire once.
     */
    fun checkDue(context: Context): List<String> = runBlocking {
        val now = Calendar.getInstance()
        val today = "%04d-%02d-%02d".format(
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH) + 1,
            now.get(Calendar.DAY_OF_MONTH)
        )
        val due = mutableListOf<String>()
        for (entity in dao.getEnabledRoutines()) {
            val (hour, minute) = timeOf(entity)
            if (entity.lastRunDay == today) continue
            val dueNow = (hour == now.get(Calendar.HOUR_OF_DAY) && minute == now.get(Calendar.MINUTE)) ||
                isOverdueToday(entity, now)
            if (dueNow) {
                due.add(entity.action)
                dao.markRun(entity.id, today)
            }
        }
        due
    }

    /**
     * A routine is also due if its time today already passed but it has not
     * run today yet (e.g. the worker woke late) — within the same day only,
     * so a missed day never fires the next day.
     */
    private fun isOverdueToday(entity: RoutineEntity, now: Calendar): Boolean {
        val (hour, minute) = timeOf(entity)
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val dueMinutes = hour * 60 + minute
        return dueMinutes in 0..<nowMinutes && nowMinutes - dueMinutes <= 60
    }

    /** Trigger "HH:mm" wins when present, otherwise the stored hour/minute. */
    private fun timeOf(entity: RoutineEntity): Pair<Int, Int> {
        val match = Regex("""(\d{1,2}):(\d{2})""").find(entity.trigger)
        if (match != null) {
            val h = match.groupValues[1].toIntOrNull()
            val m = match.groupValues[2].toIntOrNull()
            if (h != null && m != null && h in 0..23 && m in 0..59) return h to m
        }
        return entity.hourOfDay to entity.minute
    }

    suspend fun saveRoutine(trigger: String, action: String, hourOfDay: Int, minute: Int): RoutineEntity? {
        val cleanAction = action.trim()
        if (cleanAction.isBlank() || trigger.isBlank()) return null
        val entity = RoutineEntity(
            trigger = trigger.trim(),
            action = cleanAction,
            enabled = true,
            hourOfDay = hourOfDay.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59)
        )
        dao.upsert(entity)
        return entity
    }

    suspend fun listRoutines(): List<Routine> =
        dao.getAllRoutines().map { Routine(it.trigger, it.action, it.enabled) }

    suspend fun listRoutineEntities(): List<RoutineEntity> = dao.getAllRoutines()

    suspend fun setRoutineEnabled(id: String, enabled: Boolean) {
        dao.setEnabled(id, enabled)
    }

    suspend fun deleteRoutine(id: String) {
        dao.deleteRoutineById(id)
    }
}
