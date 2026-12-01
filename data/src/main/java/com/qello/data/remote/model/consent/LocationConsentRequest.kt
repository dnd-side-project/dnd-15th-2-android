package com.qello.data.remote.model.consent

import kotlinx.serialization.Serializable

@Serializable
data class LocationConsentRequest(
    val termsVersion: String,
)
