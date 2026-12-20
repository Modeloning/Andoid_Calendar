package com.example.taskplanner

import android.app.Application
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PlannerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PlannerSettings(this).applyTheme()
        val alarms = TaskAlarms(this)
        alarms.createChannel()
        // В версии до этапа 7 записи уже могли существовать без напоминаний.
        val preferences = getSharedPreferences("planner", MODE_PRIVATE)
        if (!preferences.getBoolean("alarms_initialized", false)) {
            CoroutineScope(Dispatchers.IO).launch {
                TaskRepository(this@PlannerApp).snapshot().forEach(alarms::restore)
                preferences.edit { putBoolean("alarms_initialized", true) }
            }
        }
    }
}
