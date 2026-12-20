package com.example.taskplanner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TaskRepository(application)
    val tasks = repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addTask(task: Task) = viewModelScope.launch { repository.add(task) }
    fun updateTask(task: Task) = viewModelScope.launch { repository.update(task) }
    fun deleteTask(task: Task) = viewModelScope.launch { repository.delete(task) }
}
