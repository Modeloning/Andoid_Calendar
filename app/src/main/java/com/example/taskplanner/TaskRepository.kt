package com.example.taskplanner

import android.content.Context

class TaskRepository(context: Context) {
    private val dao = AppDatabase.getDatabase(context).taskDao()

    val tasks = dao.observeTasks()
    suspend fun findTask(id: Int) = dao.find(id)
    suspend fun add(task: Task) = dao.insertTask(task)
    suspend fun update(task: Task) = check(dao.updateTask(task) == 1)
    suspend fun delete(task: Task) = dao.deleteTask(task)
}
