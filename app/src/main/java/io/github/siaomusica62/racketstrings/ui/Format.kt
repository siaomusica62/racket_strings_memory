package io.github.siaomusica62.racketstrings.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")

fun formatDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dateFormatter)

fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

/** 50.0 → "50"、49.5 → "49.5" */
fun formatTension(value: Double?): String = when {
    value == null -> ""
    value % 1.0 == 0.0 -> value.toLong().toString()
    else -> value.toString()
}
