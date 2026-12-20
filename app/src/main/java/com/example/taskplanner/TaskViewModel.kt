package com.example.taskplanner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TaskRepository(application)
    val tasks = repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val busy = MutableStateFlow(false)
    private val complete = MutableStateFlow(false)
    private val failed = MutableStateFlow(false)
    val saving = busy.asStateFlow()
    val saved = complete.asStateFlow()
    val saveError = failed.asStateFlow()

    suspend fun findTask(id: Int) = repository.findTask(id)
    fun addTask(task: Task) = write { repository.add(task) }
    fun updateTask(task: Task) = write { repository.update(task) }
    fun deleteTask(task: Task) = write { repository.delete(task) }

    private fun write(action: suspend () -> Unit) {
        viewModelScope.launch {
            busy.value = true
            complete.value = false
            failed.value = false
            try {
                action()
                complete.value = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed.value = true
            } finally {
                busy.value = false
            }
        }
    }
}
