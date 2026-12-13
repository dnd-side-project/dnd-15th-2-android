package com.qello.data.remote.model.auth

import kotlinx.serialization.Serializable

@Serializable
data class TermsAgreementRequest(
    val termsType: String,
    val termsVersion: String,
)
