package com.eyecare.app.domain.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val isoTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val isoDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    private val displayDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())
    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val monthDayFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val monthYearFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    private val time12Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val time24Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val clock12Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm:ss a", Locale.getDefault())
    private val clock24Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault())

    fun toIsoDate(date: LocalDate): String = date.format(isoDateFormatter)
    fun parseIsoDate(value: String): LocalDate = LocalDate.parse(value, isoDateFormatter)

    fun toIsoTime(time: LocalTime): String = time.format(isoTimeFormatter)
    fun parseIsoTime(value: String): LocalTime = LocalTime.parse(value, isoTimeFormatter)

    fun toIsoDateTime(dateTime: LocalDateTime): String = dateTime.format(isoDateTimeFormatter)
    fun parseIsoDateTime(value: String): LocalDateTime = LocalDateTime.parse(value, isoDateTimeFormatter)

    fun formatDisplayDate(date: LocalDate): String = date.format(displayDateFormatter)
    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)
    fun formatMonthDay(date: LocalDate): String = date.format(monthDayFormatter)
    fun formatMonthYear(date: LocalDate): String = date.format(monthYearFormatter)

    fun formatTime(time: LocalTime, use24Hour: Boolean): String =
        time.format(if (use24Hour) time24Formatter else time12Formatter)

    fun formatClock(dateTime: LocalDateTime, use24Hour: Boolean): String =
        dateTime.format(if (use24Hour) clock24Formatter else clock12Formatter)

    fun formatDateTime(dateTime: LocalDateTime, use24Hour: Boolean): String =
        "${dateTime.toLocalDate().format(shortDateFormatter)} • ${formatTime(dateTime.toLocalTime(), use24Hour)}"
}
