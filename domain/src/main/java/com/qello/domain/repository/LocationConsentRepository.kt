package com.qello.domain.repository

import com.qello.domain.model.LocationConsent
import kotlinx.coroutines.flow.StateFlow

interface LocationConsentRepository {
    /** 마지막으로 서버에서 받은 동의 상태. 한 번도 조회하지 않았으면 null. */
    val consent: StateFlow<LocationConsent?>

    suspend fun refresh(): LocationConsent

    suspend fun agree(termsVersion: String): LocationConsent

    suspend fun withdraw(): LocationConsent
}
