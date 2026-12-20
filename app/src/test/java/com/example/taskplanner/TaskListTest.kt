package com.example.taskplanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskListTest {
    private val first = Task(42, "Код", "Проверить сборку", "06.10.2026", "13:30")
    private val second = Task(7, "Отчёт", "Добавить схему", "08.10.2026", isDone = true)
    private val tasks = TaskList(listOf(first, second))

    @Test
    fun changesOnlyTaskWithRequestedId() {
        assertEquals(1, tasks.setDone(7, false))
        assertFalse(tasks.items[1].isDone)
        assertEquals(0, tasks.setDone(42, true))
        assertTrue(tasks.items[0].isDone)
        assertFalse(tasks.items[1].isDone)
        assertEquals(first.copy(isDone = true), tasks.byId(42))
    }

    @Test
    fun ignoresUnknownTask() {
        assertNull(tasks.byId(1))
        assertNull(tasks.setDone(1, true))
        assertEquals(listOf(first, second), tasks.items)
    }

    @Test
    fun addedTaskHasUniqueIdAndNoInventedTime() {
        val index = tasks.add("Зачёт", "", "14.10.2026")
        assertEquals(2, index)
        val added = tasks.items[index]
        assertEquals(43, added.id)
        assertFalse(added.isDone)
        assertEquals("14.10.2026", added.dateAndTime)
        assertEquals("06.10.2026 · 13:30", first.dateAndTime)
    }
}
