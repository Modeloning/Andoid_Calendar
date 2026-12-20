package com.example.taskplanner

class TaskList(initial: List<Task>) {
    private val data = initial.toMutableList()
    val items: List<Task> get() = data

    fun byId(id: Int): Task? = data.firstOrNull { it.id == id }

    fun add(title: String, description: String, date: String): Int {
        val id = (data.maxOfOrNull { it.id } ?: 0) + 1
        data.add(Task(id, title, description, date))
        return data.lastIndex
    }

    fun setDone(id: Int, isDone: Boolean): Int? {
        val index = data.indexOfFirst { it.id == id }
        if (index == -1) return null
        data[index] = data[index].copy(isDone = isDone)
        return index
    }
}

// Оба экрана используют один и тот же список до завершения процесса.
val demoTasks = TaskList(
    listOf(
        Task(1, "Подготовить презентацию", "Собрать основные материалы для выступления", "06.10.2026", "13:30"),
        Task(2, "Повторить Kotlin", "Разобрать темы по коллекциям и классам", "07.10.2026", "18:00", isDone = true),
        Task(3, "Закончить практику", "Проверить выполненные задания перед сдачей", "08.10.2026", "15:00"),
        Task(4, "Прочитать статью", "Изучить материал для следующего занятия", "09.10.2026", "20:30", isDone = true),
        Task(5, "Составить план недели", "Записать учебные дела и сроки выполнения", "10.10.2026", "10:00"),
        Task(6, "Вернуть книги", "Сдать учебники в библиотеку", "12.10.2026", "11:00"),
        Task(7, "Обсудить проект", "Распределить задачи в команде", "13.10.2026", "14:30"),
        Task(8, "Написать отчёт", "Описать экраны приложения и переходы между ними", "14.10.2026", "16:00")
    )
)
