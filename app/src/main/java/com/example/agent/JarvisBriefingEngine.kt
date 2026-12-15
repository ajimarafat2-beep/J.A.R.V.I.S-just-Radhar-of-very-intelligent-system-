package com.example.agent

import com.example.queue.OfflineTaskEntity
import com.example.data.SmartSmartReminderEntity
import com.example.data.isCompleted
import com.example.data.remindAtMillis
import com.example.data.text
import com.example.queue.TaskStatus
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Briefing engine (M32–M40): pure compilation logic, no UI.
 *
 * NOTE on the shared contract: the real codebase stores task status as a
 * String ([TaskStatus] is an object of String constants, not an enum), so
 * status comparisons here use [TaskStatus.COMPLETED] etc. as Strings.
 */
class JarvisBriefingEngine(private val context: android.content.Context) {

    data class BriefingItem(val title: String, val body: String)

    fun compileOvernightReport(
        tasks: List<OfflineTaskEntity>,
        reminders: List<SmartReminderEntity>,
        messages: List<AgentMessage>
    ): List<BriefingItem> {
        val completed = tasks.filter { it.status == TaskStatus.COMPLETED }
        val pending = tasks.filter {
            it.status == TaskStatus.PENDING_NETWORK || it.status == TaskStatus.RUNNING
        }
        val now = System.currentTimeMillis()
        val dueReminders = reminders.filter { !it.isCompleted && it.remindAtMillis <= now }
        val userMessages = messages.count { it.sender == MessageSender.USER }

        val items = mutableListOf<BriefingItem>()
        items.add(
            BriefingItem(
                title = "Completed overnight",
                body = if (completed.isEmpty()) {
                    "0 tasks completed overnight."
                } else {
                    val first = completed.take(3).joinToString("\n• ", prefix = "• ") { it.prompt }
                    "${completed.size} completed:\n$first"
                }
            )
        )
        items.add(
            BriefingItem(
                title = "Still pending",
                body = if (pending.isEmpty()) {
                    "0 tasks still pending."
                } else {
                    val first = pending.take(3).joinToString("\n• ", prefix = "• ") { it.prompt }
                    "${pending.size} still pending:\n$first"
                }
            )
        )
        items.add(
            BriefingItem(
                title = "Due reminders",
                body = if (dueReminders.isEmpty()) {
                    "No reminders due."
                } else {
                    val first = dueReminders.take(3).joinToString("\n• ", prefix = "• ") { it.text }
                    "${dueReminders.size} due:\n$first"
                }
            )
        )
        items.add(
            BriefingItem(
                title = "Messages",
                body = "$userMessages messages from you."
            )
        )
        return items
    }

    fun compileWakeUpBriefing(
        now: Calendar,
        reminders: List<SmartReminderEntity>,
        news: String?
    ): String {
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 0..4 -> "Good night, Sir"
            in 5..11 -> "Good morning, Sir"
            in 12..16 -> "Good afternoon, Sir"
            in 17..21 -> "Good evening, Sir"
            else -> "Good evening, Sir"
        }
        val dateLine = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
            .format(Date(now.timeInMillis))
        val endOfDay = Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        val dueToday = reminders
            .filter { !it.isCompleted && it.remindAtMillis <= endOfDay }
            .sortedBy { it.remindAtMillis }
            .take(3)
        val sb = StringBuilder()
        sb.append(greeting).append("\n")
        sb.append(dateLine).append("\n")
        sb.append("Today's tasks:\n")
        if (dueToday.isEmpty()) {
            sb.append("Nothing due today, Sir.")
        } else {
            dueToday.forEach { sb.append("• ").append(it.text).append("\n") }
        }
        sb.append("\n")
        if (!news.isNullOrBlank()) {
            sb.append(news.trim())
        } else {
            sb.append("No headlines loaded yet.")
        }
        return sb.toString().trim()
    }

    fun writeWakeUpNotes(tasks: List<String>): Boolean {
        return try {
            val dir = File(context.filesDir, "notes")
            if (!dir.exists() && !dir.mkdirs()) return false
            val dateLine = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
                .format(Date())
            val content = buildString {
                append(dateLine).append("\n")
                tasks.forEach { append(it).append("\n") }
            }
            File(dir, "wake_up.txt").writeText(content)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun compileRecap(messages: List<AgentMessage>, tasks: List<OfflineTaskEntity>): String {
        val completed = tasks.count { it.status == TaskStatus.COMPLETED }
        val running = tasks.count { it.status == TaskStatus.RUNNING }
        val first = tasks.firstOrNull()
        return if (first != null) {
            "Today: ${messages.size} messages, $completed tasks completed, " +
                "$running still running, first task ${first.prompt}."
        } else {
            "Today: ${messages.size} messages, $completed tasks completed, " +
                "$running still running, no tasks yet."
        }
    }

    fun compileSocialBriefing(handle: String, lastStats: String): BriefingItem {
        return BriefingItem(
            title = "Channel briefing",
            body = "Handle $handle. Last known: $lastStats. " +
                "Ask Jarvis to check live stats for the latest numbers."
        )
    }
}
