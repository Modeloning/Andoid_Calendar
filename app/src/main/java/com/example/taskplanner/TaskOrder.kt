package com.example.taskplanner

import java.text.Collator
import java.time.LocalDate
import java.util.Locale

enum class TaskOrder {
    TIME, TITLE, PENDING;

    fun arrange(tasks: List<Task>, query: String = ""): List<Task> {
        val key = query.trim()
        val byTime = compareBy<Task> { PlannerDates.parse(it.date) ?: LocalDate.MAX }
            .thenBy { it.time }.thenBy { it.id }
        val comparator = when (this) {
            TIME -> byTime
            PENDING -> compareBy<Task> { it.isDone }.then(byTime)
            TITLE -> {
                val ru = Collator.getInstance(Locale.forLanguageTag("ru")).apply {
                    strength = Collator.SECONDARY
                }
                Comparator<Task> { a, b -> ru.compare(a.title, b.title) }.then(byTime)
            }
        }
        return tasks.filter { it.title.contains(key, ignoreCase = true) }.sortedWith(comparator)
    }
}
