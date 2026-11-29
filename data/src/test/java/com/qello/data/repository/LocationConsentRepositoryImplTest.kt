package com.qello.data.repository

import com.qello.data.remote.datasource.LocationConsentDataSource
import com.qello.data.remote.model.consent.LocationConsentRequest
import com.qello.data.remote.model.consent.LocationConsentResponse
import com.qello.domain.model.LocationConsent
import com.qello.domain.result.AppError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class LocationConsentRepositoryImplTest {
    private val dataSource = mockk<LocationConsentDataSource>()
    private val repo = LocationConsentRepositoryImpl(dataSource)

    @Test
    fun consent_is_null_before_any_call() {
        assertNull(repo.consent.value)
    }

    @Test
    fun refresh_updates_cache() = runTest {
        coEvery { dataSource.getCurrent() } returns LocationConsentResponse(false, "dev-v1")

        val result = repo.refresh()

        val expected = LocationConsent(false, "dev-v1")
        assertEquals(expected, result)
        assertEquals(expected, repo.consent.value)
    }

    @Test
    fun agree_sends_given_version_and_updates_cache() = runTest {
        val version = "terms-from-current"
        coEvery { dataSource.consent(LocationConsentRequest(version)) } returns
            LocationConsentResponse(true, version)

        val result = repo.agree(version)

        coVerify(exactly = 1) { dataSource.consent(LocationConsentRequest(version)) }
        val expected = LocationConsent(true, version)
        assertEquals(expected, result)
        assertEquals(expected, repo.consent.value)
    }

    @Test
    fun withdraw_updates_cache_to_not_consented() = runTest {
        coEvery { dataSource.getCurrent() } returns LocationConsentResponse(true, "dev-v1")
        coEvery { dataSource.withdraw() } returns LocationConsentResponse(false)
        repo.refresh()

        val result = repo.withdraw()

        val expected = LocationConsent(false, null)
        assertEquals(expected, result)
        assertEquals(expected, repo.consent.value)
    }

    @Test
    fun failure_propagates_and_keeps_previous_cache() = runTest {
        coEvery { dataSource.getCurrent() } returns LocationConsentResponse(true, "dev-v1")
        val error = AppError.Server(503, "DIR-APP-008", null, null, null)
        coEvery { dataSource.withdraw() } throws error
        repo.refresh()

        val thrown = runCatching { repo.withdraw() }.exceptionOrNull()

        assertSame(error, thrown)
        assertEquals(LocationConsent(true, "dev-v1"), repo.consent.value)
    }
}
