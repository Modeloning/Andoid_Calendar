package com.example.taskplanner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Agenda(val date: LocalDate, val marks: Set<LocalDate>, val tasks: List<Task>)

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModel(application: Application, private val state: SavedStateHandle) : AndroidViewModel(application) {
    private val repository = TaskRepository(application)
    private val selection = state.getStateFlow("selected", LocalDate.now().toEpochDay())
    val selected: LocalDate get() = LocalDate.ofEpochDay(selection.value)
    private val dates = selection.map(LocalDate::ofEpochDay)

    fun select(date: LocalDate) { state["selected"] = date.toEpochDay() }
    fun shiftMonth(step: Long) = select(selected.plusMonths(step))

    private val markedDates = dates.map { YearMonth.from(it) }.distinctUntilChanged()
        .flatMapLatest(repository::marksIn)
    private val dayTasks = dates.flatMapLatest { day ->
        repository.tasksOn(day).map { day to it }
    }

    val agenda = combine(dayTasks, markedDates) { (day, rows), marks ->
        Agenda(day, marks, rows)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Agenda(selected, emptySet(), emptyList()))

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
