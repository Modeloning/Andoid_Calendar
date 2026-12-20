package com.example.taskplanner

data class Task(
    val id: Int,
    val title: String,
    val description: String,
    val date: String,
    val time: String = "",
    val isDone: Boolean = false
) {
    val dateAndTime: String
        get() = if (time.isBlank()) date else "$date · $time"
}
