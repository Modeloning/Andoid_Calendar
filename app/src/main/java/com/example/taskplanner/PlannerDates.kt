package com.example.taskplanner

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

object PlannerDates {
    private val ru = Locale.forLanguageTag("ru")
    val stored = DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)
    val monthKey = DateTimeFormatter.ofPattern("MM.uuuu", Locale.ROOT)
    val heading = DateTimeFormatter.ofPattern("LLLL uuuu", ru)
    val day = DateTimeFormatter.ofPattern("d MMMM", ru)
    val full = DateTimeFormatter.ofPattern("d MMMM uuuu", ru)

    fun parse(text: String?): LocalDate? =
        text?.let { runCatching { LocalDate.parse(it, stored) }.getOrNull() }

    // Колонка 0 — понедельник. Пустые клетки до первого числа не выбираются.
    fun cells(month: YearMonth): List<LocalDate?> {
        val offset = month.atDay(1).dayOfWeek.value - 1
        return List(offset + month.lengthOfMonth()) { index ->
            if (index < offset) null else month.atDay(index - offset + 1)
        }
    }
}
