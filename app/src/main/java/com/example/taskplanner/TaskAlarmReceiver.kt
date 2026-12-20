package com.example.taskplanner

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(TaskAlarms.EXTRA_ID, 0)
        val expected = intent.getLongExtra(TaskAlarms.EXTRA_TRIGGER, 0L)
        if (id <= 0 || expected <= 0) return
        val app = context.applicationContext
        runInBackground {
            val task = TaskRepository(app).findTask(id) ?: return@runInBackground
            TaskAlarms(app).notifyIfDue(task, expected)
        }
    }
}

class RestoreTaskAlarmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val accessGranted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!accessGranted && intent.action !in setOf(
                Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED
            )
        ) return

        val app = context.applicationContext
        runInBackground {
            val alarms = TaskAlarms(app)
            TaskRepository(app).snapshot().forEach(alarms::restore)
        }
    }
}

// Читаем Room вне главного потока и держим процесс активным до завершения обработки.
private fun BroadcastReceiver.runInBackground(block: suspend () -> Unit) {
    val result = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TaskAlarms.TAG, "Не удалось обработать напоминание", e)
        } finally {
            result.finish()
        }
    }
}
