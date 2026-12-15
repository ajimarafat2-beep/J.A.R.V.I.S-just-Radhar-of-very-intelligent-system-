package com.example.agent

import android.content.Context
import com.example.data.SmartReminderEntity
import com.example.queue.JarvisLocalDatabase
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface ReminderSaveResult {
    data class Saved(val reminder: SmartReminderEntity, val message: String) : ReminderSaveResult
    data class ConflictNeedsConfirmation(
        val proposedTitle: String,
        val proposedDueAtMillis: Long,
        val conflictingDeadlines: List<SmartReminderEntity>,
        val butlerWarning: String
    ) : ReminderSaveResult
}

/**
 * Context-Aware Smart Reminders & Proactive Schedule Advisor.
 * Evaluates upcoming exams, critical deadlines, and high-priority reminders before
 * confirming casual plans (e.g. movies, gaming, outings), in classic Stark butler style.
 */
class SmartReminderAdvisor(context: Context) {

    private val dao = JarvisLocalDatabase.getInstance(context.applicationContext).smartReminderDao()

    fun observeReminders(): Flow<List<SmartReminderEntity>> = dao.observeAll()

    suspend fun evaluateAndSaveReminder(
        title: String,
        dueAtMillis: Long,
        isExamOrDeadline: Boolean,
        priority: Int = if (isExamOrDeadline) 2 else 1,
        addressName: String = "Sir",
        forceConfirm: Boolean = false
    ): ReminderSaveResult {
        val cleanTitle = title.trim().ifBlank { "Untitled Reminder" }
        val now = System.currentTimeMillis()
        val windowEnd = now + 48L * 60L * 60L * 1000L

        if (!forceConfirm && !isExamOrDeadline) {
            val upcoming = dao.getUpcoming(now)
            val conflicts = upcoming.filter { item ->
                (item.isExamOrDeadline || item.priority >= 2) &&
                    item.dueAtMillis in now..windowEnd
            }
            if (conflicts.isNotEmpty()) {
                val top = conflicts.first()
                val hoursLeft = ((top.dueAtMillis - now) / (1000L * 60L * 60L)).coerceAtLeast(1L)
                val dateFmt = SimpleDateFormat("EEE, h:mm a", Locale.US).format(Date(top.dueAtMillis))
                val warning = "Hold on, $addressName — your \"${top.title}\" is coming up in ~$hoursLeft hour(s) ($dateFmt). " +
                    "Are you certain you want me to schedule \"$cleanTitle\" right now?"
                return ReminderSaveResult.ConflictNeedsConfirmation(
                    proposedTitle = cleanTitle,
                    proposedDueAtMillis = dueAtMillis,
                    conflictingDeadlines = conflicts,
                    butlerWarning = warning
                )
            }
        }

        val entity = SmartReminderEntity(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            dueAtMillis = dueAtMillis,
            priority = priority.coerceIn(0, 2),
            isExamOrDeadline = isExamOrDeadline,
            confirmed = true,
            createdAtMillis = now
        )
        dao.upsert(entity)
        val timeText = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US).format(Date(dueAtMillis))
        val msg = if (isExamOrDeadline) {
            "Locked in high-priority deadline \"$cleanTitle\" for $timeText, $addressName. I'll guard your schedule around it."
        } else {
            "Reminder scheduled: \"$cleanTitle\" ($timeText), $addressName."
        }
        return ReminderSaveResult.Saved(entity, msg)
    }

    suspend fun getUpcomingOnce(): List<SmartReminderEntity> {
        return dao.getUpcoming(System.currentTimeMillis())
    }

    suspend fun deleteReminder(id: String) {
        dao.deleteById(id)
    }

    companion object {
        fun looksLikeCasualReminder(text: String): Boolean {
            return Regex(
                "(movie|cinema|ticket|game|gaming|party|hangout|concert|match|সিনেমা|মুভি|টিকিট|খেলা|পার্টি|আড্ডা)",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(text)
        }

        fun looksLikeExamOrDeadline(text: String): Boolean {
            return Regex(
                "(exam|test|quiz|deadline|submission|assignment|interview|meeting|flight|doctor|পরীক্ষা|ডেডলাইন|অ্যাসাইনমেন্ট|ইন্টারভিউ)",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(text)
        }
    }
}
