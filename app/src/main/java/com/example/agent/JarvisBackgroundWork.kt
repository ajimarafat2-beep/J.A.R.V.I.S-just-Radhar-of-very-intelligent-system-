package com.example.agent

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.connector.UniversalConnector
import com.example.queue.OfflineTaskManager
import kotlinx.coroutines.delay
import java.time.Duration
import java.util.Calendar

/**
 * Slice C — background work (P3-2 / P2-13).
 *
 * Package is exactly `com.example.agent` (shared contract — Slice B calls
 * these methods, and the parent replaces its reflection with direct calls
 * at merge). The public functions are `@JvmStatic` so Slice B's current
 * reflective `Method.invoke(null, …)` also works until that swap lands.
 *
 * - [enqueuePendingTasks]: run the offline queue's pending tasks now (needs
 *   network; no-op when offline — the queue flushes itself on reconnect).
 * - [scheduleDaily]: run [JarvisRoutineWorker] every day at hour:minute
 *   (morning briefing, routines).
 * - [cancelDaily]: stop the daily run (morning briefing switched off).
 */
object JarvisBackgroundWork {

    const val WORK_PENDING = "jarvis_pending_tasks"
    const val WORK_DAILY = "jarvis_daily_routine"
    const val KEY_TASK = "task"
    const val TASK_MORNING_BRIEFING = "morning_briefing"

    const val PREFS_BACKGROUND = "jarvis_background"
    const val KEY_DUE_ITEMS = "due_items"
    const val KEY_DUE_AT = "due_at"
    const val KEY_DUE_TASK = "due_task"
    const val CHANNEL_ROUTINES = "jarvis_routines"
    const val NOTIF_ROUTINE_ID = 3101

    @JvmStatic
    fun enqueuePendingTasks(context: Context) {
        runCatching {
            val request = OneTimeWorkRequestBuilder<JarvisRoutineWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(WORK_PENDING, ExistingWorkPolicy.KEEP, request)
        }
    }

    @JvmStatic
    fun scheduleDaily(context: Context, hour: Int, minute: Int, task: String) {
        runCatching {
            val now = Calendar.getInstance()
            val next = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
            }
            val initialDelay = next.timeInMillis - now.timeInMillis
            val input = Data.Builder().putString(KEY_TASK, task).build()
            val request = PeriodicWorkRequestBuilder<JarvisRoutineWorker>(Duration.ofHours(24))
                .setInitialDelay(Duration.ofMillis(initialDelay))
                .setInputData(input)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK_DAILY, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }

    @JvmStatic
    fun cancelDaily(context: Context) {
        runCatching {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_DAILY)
        }
    }
}

/**
 * The worker behind both jobs. Every run:
 * 1. Asks Slice B's [RoutineEngine.checkDue] which routines are due now.
 * 2. Remembers the due items (and the scheduled task, e.g. the morning
 *    briefing) in SharedPreferences and posts one plain notification, so
 *    the user sees the result when they next look at the phone.
 * 3. Flushes the offline task queue's pending tasks.
 *
 * The worker never invents work and never touches another person's data —
 * it only runs what the user scheduled or queued on this phone.
 */
class JarvisRoutineWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val task = inputData.getString(JarvisBackgroundWork.KEY_TASK).orEmpty()

        val due = runCatching {
            RoutineEngine(context).checkDue(context)
        }.getOrDefault(emptyList())

        if (due.isNotEmpty() || task.isNotBlank()) {
            storeDue(context, due, task)
            postDueNotification(context, due, task)
        }

        runCatching {
            val manager = OfflineTaskManager(
                context,
                UniversalConnector(context),
                onExecuteQueuedAiTask = null,
                onTaskAutoCompleted = {}
            )
            try {
                manager.triggerPendingFlush()
                // Give the flush a moment to start its network tasks before
                // the worker (and the manager's scope) goes away.
                delay(5_000L)
            } finally {
                manager.release()
            }
        }
        return Result.success()
    }

    private fun storeDue(context: Context, due: List<String>, task: String) {
        runCatching {
            context.getSharedPreferences(JarvisBackgroundWork.PREFS_BACKGROUND, Context.MODE_PRIVATE)
                .edit()
                .putString(JarvisBackgroundWork.KEY_DUE_ITEMS, due.joinToString("\n"))
                .putLong(JarvisBackgroundWork.KEY_DUE_AT, System.currentTimeMillis())
                .putString(JarvisBackgroundWork.KEY_DUE_TASK, task)
                .apply()
        }
    }

    private fun postDueNotification(context: Context, due: List<String>, task: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) return
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    JarvisBackgroundWork.CHANNEL_ROUTINES,
                    "Jarvis routines",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(channel)
            }
            val text = when {
                task == JarvisBackgroundWork.TASK_MORNING_BRIEFING ->
                    "Good morning, Sir — your briefing is ready. Open Jarvis to hear it."
                due.isNotEmpty() ->
                    if (due.size == 1) "Routine due, Sir: ${due.first()}"
                    else "${due.size} routines due, Sir: ${due.first()}"
                else -> return
            }
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pending = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = Notification.Builder(context, JarvisBackgroundWork.CHANNEL_ROUTINES)
                .setContentTitle("J.A.R.V.I.S")
                .setContentText(text)
                .setSmallIcon(context.applicationInfo.icon)
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            nm.notify(JarvisBackgroundWork.NOTIF_ROUTINE_ID, notification)
        }
    }
}
