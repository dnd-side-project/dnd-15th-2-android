package com.qello.data.mapper

import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

internal fun String.toInstantOrNull(): Instant? =
    parseOrNull(Instant::parse) ?: parseOrNull { OffsetDateTime.parse(it).toInstant() }

private inline fun String.parseOrNull(parse: (String) -> Instant): Instant? = try {
    parse(this)
} catch (e: DateTimeParseException) {
    null
}
