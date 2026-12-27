package com.qello.data.remote.model.app

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppBootstrapResponse(
    val terms: CurrentTermsResponse,
    val versionPolicy: VersionPolicyResponse? = null,
    val notices: List<NoticeResponse> = emptyList(),
)

@Serializable
data class VersionPolicyResponse(
    val minimumSupportedVersion: String,
    val latestVersion: String,
    val storeUrl: String,
)

/** 지금 보여줄 팝업 공지. 서버가 보여줄 순서대로 준다. */
@Serializable
data class NoticeResponse(
    val id: Long,
    val title: String,
    val body: String,
    val linkUrl: String? = null,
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
