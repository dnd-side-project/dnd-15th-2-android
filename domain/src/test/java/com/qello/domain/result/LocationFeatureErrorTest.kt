package com.qello.domain.result

import com.qello.domain.result.LocationFeatureError.ACCOUNT_RESTRICTED
import com.qello.domain.result.LocationFeatureError.CONSENT_REQUIRED
import com.qello.domain.result.LocationFeatureError.FEATURE_DISABLED
import com.qello.domain.result.LocationFeatureError.TERMS_OUTDATED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

class LocationFeatureErrorTest {
    @Test
    fun maps_known_codes() {
        assertEquals(CONSENT_REQUIRED, server(403, "DIR-APP-009").toLocationFeatureError())
        assertEquals(TERMS_OUTDATED, server(409, "DIR-APP-010").toLocationFeatureError())
        assertEquals(FEATURE_DISABLED, server(503, "DIR-APP-008").toLocationFeatureError())
        assertEquals(ACCOUNT_RESTRICTED, server(403, "DIR-APP-007").toLocationFeatureError())
    }

    @Test
    fun unknown_code_or_network_is_null() {
        assertNull(server(403, null).toLocationFeatureError())
        assertNull(server(403, "AUTH-001").toLocationFeatureError())
        assertNull(AppError.Network(IOException()).toLocationFeatureError())
    }

    private fun server(
        status: Int,
        code: String?,
    ) = AppError.Server(status, code, null, null, null)
}
