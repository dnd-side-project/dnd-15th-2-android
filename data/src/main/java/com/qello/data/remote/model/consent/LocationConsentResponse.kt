package com.qello.data.remote.model.consent

import kotlinx.serialization.Serializable

@Serializable
data class LocationConsentResponse(
    val consented: Boolean,
    val currentTermsVersion: String? = null,
)
