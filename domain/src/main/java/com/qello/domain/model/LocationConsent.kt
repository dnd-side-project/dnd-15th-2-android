package com.qello.domain.model

data class LocationConsent(
    val consented: Boolean,
    val currentTermsVersion: String?,
)
