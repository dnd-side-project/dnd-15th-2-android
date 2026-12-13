package com.qello.presentation.mapper

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val timeWithSecondsFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
private val dateFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")
private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")

internal fun distanceLabel(distanceBand: String?, distanceM: Long?): String {
    distanceBand?.let { return it }
    val meters = distanceM ?: return ""
    return if (meters >= 1000) "${meters / 1000}km" else "${meters}m"
}

internal fun String.toRelativeTimeLabel(now: Instant): String {
    val instant = toInstantOrNull() ?: return ""
    val minutes = ChronoUnit.MINUTES.between(instant, now).coerceAtLeast(0)
    return when {
        minutes < 1 -> "방금 전"
        minutes < 60 -> "${minutes}분 전"
        minutes < 60 * 24 -> "${minutes / 60}시간 전"
        else -> "${minutes / (60 * 24)}일 전"
    }
}

internal fun String.toLocalTimeLabel(): String =
    toInstantOrNull()?.atZone(ZoneId.systemDefault())?.toLocalTime()?.format(timeFormatter).orEmpty()

internal fun String.toPostedAtLabel(): String =
    toInstantOrNull()?.atZone(ZoneId.systemDefault())?.toLocalTime()?.format(timeWithSecondsFormatter).orEmpty()

internal fun String.toDateLabel(): String =
    toInstantOrNull()?.atZone(ZoneId.systemDefault())?.toLocalDate()?.format(dateFormatter).orEmpty()

internal fun LocalDate.toDateLabel(): String = format(dateFormatter)

internal fun String.toDateTimeLabel(): String =
    toInstantOrNull()?.atZone(ZoneId.systemDefault())?.format(dateTimeFormatter).orEmpty()

private fun String.toInstantOrNull(): Instant? =
    parseOrNull(Instant::parse) ?: parseOrNull { OffsetDateTime.parse(it).toInstant() }

private inline fun String.parseOrNull(parse: (String) -> Instant): Instant? = try {
    parse(this)
} catch (e: DateTimeParseException) {
    null
}
