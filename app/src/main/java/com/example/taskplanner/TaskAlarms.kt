package com.example.taskplanner

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

class TaskAlarms(context: Context) {
    private val app = context.applicationContext
    private val alarms = requireNotNull(app.getSystemService(AlarmManager::class.java))
    private val notifications = requireNotNull(app.getSystemService(NotificationManager::class.java))

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL, app.getString(R.string.alarm_channel_name), NotificationManager.IMPORTANCE_HIGH
        )
        channel.description = app.getString(R.string.alarm_channel_description)
        notifications.createNotificationChannel(channel)
    }

    fun replace(task: Task) {
        if (task.id <= 0) return
        notifications.cancel(task.id)
        restore(task)
    }

    fun cancel(id: Int) {
        cancelAlarm(id)
        notifications.cancel(id)
    }

    private fun cancelAlarm(id: Int) {
        // Extras не участвуют в сравнении PendingIntent. Ключом служит ID строки в Room.
        val existing = PendingIntent.getBroadcast(
            app, id, Intent(app, TaskAlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarms.cancel(existing)
        existing.cancel()
    }

    // Перестраиваем расписание после изменения часов, не убирая уже показанные уведомления.
    internal fun restore(task: Task) {
        cancelAlarm(task.id)
        if (task.isDone) return
        val trigger = triggerMillis(task) ?: return
        if (trigger <= System.currentTimeMillis()) return

        val intent = Intent(app, TaskAlarmReceiver::class.java)
            .putExtra(EXTRA_ID, task.id)
            .putExtra(EXTRA_TRIGGER, trigger)
        val operation = PendingIntent.getBroadcast(app, task.id, intent, FLAGS)
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                try {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
                    return
                } catch (_: SecurityException) {
                    // Доступ к точным сигналам могли отозвать во время планирования.
                }
            }
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
        } catch (e: IllegalStateException) {
            // Лимит системных сигналов не должен мешать сохранению самой задачи.
            Log.w(TAG, "Достигнут лимит напоминаний для приложения", e)
        }
    }

    internal fun notifyIfDue(task: Task, expected: Long) {
        // Старый сигнал мог попасть в очередь до переноса или выполнения задачи.
        if (task.isDone || triggerMillis(task) != expected || expected > System.currentTimeMillis()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (!notifications.areNotificationsEnabled()) return

        val openDay = Intent(app, MainActivity::class.java)
            .putExtra("date", task.date)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val content = PendingIntent.getActivity(app, task.id, openDay, FLAGS)
        val notification = NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.alarm_calendar)
            .setContentTitle(task.title)
            .setContentText(app.getString(R.string.alarm_schedule, task.date, task.time))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(content)
            .setAutoCancel(true)
            .build()
        notifications.notify(task.id, notification)
    }

    private fun triggerMillis(task: Task): Long? = try {
        val selected = LocalDateTime.parse("${task.date} ${task.time}", DATE_TIME)
        selected.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    } catch (_: DateTimeException) {
        null
    }

    internal companion object {
        const val EXTRA_ID = "task_id"
        const val EXTRA_TRIGGER = "scheduled_at"
        const val TAG = "TaskAlarms"
        private const val CHANNEL = "task_reminders"
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        private val DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT)
    }
}
