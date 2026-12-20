package com.example.taskplanner

import org.junit.Assert.*
import org.junit.Test

class TaskOrderTest {
    private val one = Task(1, "Яблоки", "Купить билеты", "31.12.2026", "19:30")
    private val two = Task(2, "Зачёт", "", "01.01.2027", "12:00")
    private val three = Task(3, "билеты в музей", "", "31.12.2026", "08:00", isDone = true)
    private val tasks = listOf(one, two, three)

    @Test fun chronologicalAcrossYears() {
        assertEquals(listOf(three, one, two), TaskOrder.TIME.arrange(tasks))
    }

    @Test fun russianAlphabetIgnoresCase() {
        assertEquals(listOf(three, two, one), TaskOrder.TITLE.arrange(tasks))
    }

    @Test fun pendingSortedByDateThenCompleted() {
        assertEquals(listOf(one, two, three), TaskOrder.PENDING.arrange(tasks))
    }

    @Test fun searchIsByTitleOnly() {
        assertEquals(listOf(three), TaskOrder.TIME.arrange(tasks, "  БИЛЕТЫ  "))
        assertTrue(TaskOrder.TIME.arrange(tasks, "кино").isEmpty())
    }

    @Test fun malformedLegacyDateRemainsAccessible() {
        val old = one.copy(id = 9, date = "не задана")
        assertEquals(old, TaskOrder.TIME.arrange(tasks + old, "ябл").last())
    }
}
