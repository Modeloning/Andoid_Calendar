package com.example.taskplanner

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit

class PlannerSettings(context: Context) {
    private val prefs = context.getSharedPreferences("planner", Context.MODE_PRIVATE)

    val dark get() = prefs.getBoolean("dark", false)
    val order get() = TaskOrder.entries.firstOrNull { it.name == prefs.getString("order", null) } ?: TaskOrder.TIME

    fun save(dark: Boolean, order: TaskOrder) {
        prefs.edit {
            putBoolean("dark", dark)
            putString("order", order.name)
        }
        applyTheme()
    }

    fun applyTheme() {
        val mode = if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
