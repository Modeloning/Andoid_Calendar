package com.example.taskplanner

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: TaskDao

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = db.taskDao()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    // Ошибка подписки должна завершить тест по тайм-ауту, а не повесить весь запуск.
    private fun dbTest(block: suspend CoroutineScope.() -> Unit) = runBlocking {
        withTimeout(15_000L, block)
    }

    private suspend fun insert(date: String, time: String, done: Boolean = false): Task {
        val task = Task(
            title = "Практика",
            description = "Проверить отчёт",
            date = date,
            time = time,
            isDone = done
        )
        val id = dao.insertTask(task).toInt()
        assertTrue(id > 0)
        return task.copy(id = id)
    }

    @Test
    fun identicalTasksHaveIndependentIdsAndCrudOperations() = dbTest {
        val first = insert("05.02.2027", "08:30")
        val second = insert("05.02.2027", "08:30")
        assertTrue(first.id != second.id)
        assertEquals(first, dao.find(first.id))
        assertEquals(listOf(first, second), dao.observeTasks().first())

        val edited = first.copy(title = "Защита", description = "Показать приложение", isDone = true)
        assertEquals(1, dao.updateTask(edited))
        assertEquals(edited, dao.find(first.id))
        assertEquals(second, dao.find(second.id))

        dao.deleteTask(edited)
        assertNull(dao.find(first.id))
        assertEquals(0, dao.updateTask(edited))
        assertEquals(listOf(second), dao.observeTasks().first())
    }

    @Test
    fun observeDayUsesTheFullDateAndOrdersByTimeThenId() = dbTest {
        val day = "05.02.2027"
        val evening = insert(day, "19:00")
        val firstAtNine = insert(day, "09:15", done = true)
        val secondAtNine = insert(day, "09:15")
        val morning = insert(day, "07:30")
        insert("05.02.2026", "06:00")
        insert("05.03.2027", "06:00")
        insert("06.02.2027", "06:00")

        assertEquals(
            listOf(morning, firstAtNine, secondAtNine, evening),
            dao.observeDay(day).first()
        )
        assertTrue(dao.observeDay("04.02.2027").first().isEmpty())
    }

    @Test
    fun markedDatesAreDistinctAndRemainUntilTheLastTaskOfADayIsDeleted() = dbTest {
        val first = insert("05.02.2027", "09:30")
        val last = insert("05.02.2027", "12:00", done = true)
        insert("21.02.2027", "07:30")
        insert("05.02.2026", "12:00")
        insert("05.03.2027", "12:00")

        val bothDays = listOf("05.02.2027", "21.02.2027")
        assertEquals(bothDays, dao.markedDates("02.2027").first().sorted())
        assertEquals(listOf("05.02.2026"), dao.markedDates("02.2026").first())
        dao.deleteTask(first)
        assertEquals(bothDays, dao.markedDates("02.2027").first().sorted())
        dao.deleteTask(last)
        assertEquals(listOf("21.02.2027"), dao.markedDates("02.2027").first())
    }

    @Test
    fun activeDayAndMonthFlowsReactToWritesWithoutResubscribing() = dbTest {
        val day = "28.02.2027"
        val tomorrow = "01.03.2027"
        val tasks = dao.observeDay(day).distinctUntilChanged().produceIn(this)
        val february = dao.markedDates("02.2027").distinctUntilChanged().produceIn(this)
        val march = dao.markedDates("03.2027").distinctUntilChanged().produceIn(this)
        try {
            // Получаем первые значения до записи, когда все три подписки уже активны.
            assertTrue(tasks.receive().isEmpty())
            assertTrue(february.receive().isEmpty())
            assertTrue(march.receive().isEmpty())

            val task = insert(day, "15:00")
            assertEquals(listOf(task), tasks.receive())
            assertEquals(listOf(day), february.receive())

            val done = task.copy(isDone = true)
            assertEquals(1, dao.updateTask(done))
            assertEquals(listOf(done), tasks.receive())

            val moved = done.copy(date = tomorrow)
            assertEquals(1, dao.updateTask(moved))
            assertTrue(tasks.receive().isEmpty())
            assertTrue(february.receive().isEmpty())
            assertEquals(listOf(tomorrow), march.receive())
            assertEquals(listOf(moved), dao.observeDay(tomorrow).first())

            dao.deleteTask(moved)
            assertTrue(march.receive().isEmpty())
        } finally {
            tasks.cancel()
            february.cancel()
            march.cancel()
        }
    }
}
