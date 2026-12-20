package com.example.taskplanner

import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface TaskDao {

    @Insert
    suspend fun insertTask(task: Task): Long

    @Update
    suspend fun updateTask(task: Task): Int

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("SELECT * FROM tasks ORDER BY id")
    fun observeTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun find(id: Int): Task?

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasks(): List<Task>

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY time, id")
    fun observeDay(date: String): Flow<List<Task>>

    // Дата хранится в исходном формате dd.MM.yyyy. Ключ месяца включает год.
    @Query("SELECT DISTINCT date FROM tasks WHERE substr(date, 4) = :month")
    fun markedDates(month: String): Flow<List<String>>

    @Query("SELECT * FROM tasks WHERE date = :date")
    suspend fun getTasksByDate(date: String): List<Task>
}
