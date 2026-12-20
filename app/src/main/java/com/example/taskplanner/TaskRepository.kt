package com.example.taskplanner

import android.content.Context
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.map

class TaskRepository(context: Context) {
    private val dao = AppDatabase.getDatabase(context).taskDao()

    val tasks = dao.observeTasks()
    fun tasksOn(date: LocalDate) = dao.observeDay(date.format(PlannerDates.stored))
    fun marksIn(month: YearMonth) = dao.markedDates(month.format(PlannerDates.monthKey))
        .map { values -> values.mapNotNull(PlannerDates::parse).toSet() }
    suspend fun findTask(id: Int) = dao.find(id)
    suspend fun add(task: Task) = dao.insertTask(task)
    suspend fun update(task: Task) = check(dao.updateTask(task) == 1)
    suspend fun delete(task: Task) = dao.deleteTask(task)
}
