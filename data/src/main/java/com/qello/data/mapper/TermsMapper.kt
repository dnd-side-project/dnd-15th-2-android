package com.qello.data.mapper

import com.qello.data.remote.model.app.CurrentTermsResponse
import com.qello.data.remote.model.app.TermsRevisionResponse
import com.qello.domain.model.Terms
import com.qello.domain.model.TermsType
import com.qello.domain.result.AppError
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeParseException

// 시행일은 한국 날짜로 공지하므로 기기 시간대를 따르지 않는다.
private val koreaZone = ZoneId.of("Asia/Seoul")

internal fun CurrentTermsResponse.toDomain(): List<Terms> = listOfNotNull(
    service?.toDomain(TermsType.SERVICE),
    privacy?.toDomain(TermsType.PRIVACY),
    location?.toDomain(TermsType.LOCATION),
)

private fun TermsRevisionResponse.toDomain(type: TermsType): Terms = Terms(
    type = type,
    version = version,
    effectiveDate = try {
        Instant.parse(effectiveAt).atZone(koreaZone).toLocalDate()
    } catch (e: DateTimeParseException) {
        throw AppError.InvalidResponse(e)
    },
    url = url,
)
