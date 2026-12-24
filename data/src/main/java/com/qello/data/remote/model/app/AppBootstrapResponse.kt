package com.qello.data.remote.model.app

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppBootstrapResponse(
    val terms: CurrentTermsResponse,
)

/** 약관별 현재 버전. 시행 중인 버전이 없으면 null이다. */
@Serializable
data class CurrentTermsResponse(
    @SerialName("SERVICE") val service: TermsRevisionResponse? = null,
    @SerialName("PRIVACY") val privacy: TermsRevisionResponse? = null,
    @SerialName("LOCATION") val location: TermsRevisionResponse? = null,
)

@Serializable
data class TermsRevisionResponse(
    val version: String,
    val effectiveAt: String,
    val url: String? = null,
)
