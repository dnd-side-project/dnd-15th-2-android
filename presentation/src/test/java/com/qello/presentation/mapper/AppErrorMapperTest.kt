package com.qello.presentation.mapper

import com.qello.domain.result.AppError
import com.qello.presentation.R
import org.junit.Assert.assertEquals
import org.junit.Test

class AppErrorMapperTest {
    @Test
    fun location_codes_override_status() {
        assertEquals(R.string.error_location_unavailable, server(503, "DIR-APP-008").toMessageRes())
        assertEquals(R.string.error_location_account_restricted, server(403, "DIR-APP-007").toMessageRes())
        assertEquals(R.string.error_location_consent_required, server(403, "DIR-APP-009").toMessageRes())
        assertEquals(R.string.error_location_terms_outdated, server(409, "DIR-APP-010").toMessageRes())
    }

    @Test
    fun other_errors_keep_status_mapping() {
        assertEquals(R.string.error_forbidden, server(403, null).toMessageRes())
        assertEquals(R.string.error_service_unavailable, server(503, "OTHER").toMessageRes())
    }

    private fun server(
        status: Int,
        code: String?,
    ) = AppError.Server(status, code, null, null, null)
}
