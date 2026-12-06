package app.upnghub.core.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
private val dateTimeFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

fun LocalDate.formatted(): String = format(dateFormat)

fun Instant.formattedDateTime(): String = atZone(ZoneId.systemDefault()).format(dateTimeFormat)

fun Instant.formattedDate(): String = atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormat)
