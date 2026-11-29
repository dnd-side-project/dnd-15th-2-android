package com.qello.data.repository

import com.qello.data.mapper.toDomain
import com.qello.data.remote.datasource.LocationConsentDataSource
import com.qello.data.remote.model.consent.LocationConsentRequest
import com.qello.domain.model.LocationConsent
import com.qello.domain.repository.LocationConsentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

class LocationConsentRepositoryImpl @Inject constructor(
    private val dataSource: LocationConsentDataSource,
) : LocationConsentRepository {
    private val mutex = Mutex()
    private val _consent = MutableStateFlow<LocationConsent?>(null)
    override val consent: StateFlow<LocationConsent?> = _consent.asStateFlow()

    override suspend fun refresh(): LocationConsent =
        mutex.withLock {
            dataSource.getCurrent().toDomain().also { _consent.value = it }
        }

    override suspend fun agree(termsVersion: String): LocationConsent =
        mutex.withLock {
            dataSource.consent(LocationConsentRequest(termsVersion)).toDomain().also { _consent.value = it }
        }

    override suspend fun withdraw(): LocationConsent =
        mutex.withLock {
            dataSource.withdraw().toDomain().also { _consent.value = it }
        }
}
