package com.devansh.cadence.util

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ISO_DATE: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

fun todayString(): String = LocalDate.now().format(ISO_DATE)

fun currentMonthPrefix(): String = YearMonth.now().toString() // yyyy-MM

fun formatDisplayDate(isoDate: String): String = try {
    val date = LocalDate.parse(isoDate, ISO_DATE)
    val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    val month = date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    "$dayOfWeek, $month ${date.dayOfMonth}"
} catch (e: Exception) {
    isoDate
}
