package com.qello.data.mapper

import com.qello.data.remote.model.app.NoticeResponse
import com.qello.data.remote.model.app.VersionPolicyResponse
import com.qello.domain.model.AppVersion
import com.qello.domain.model.Notice
import com.qello.domain.model.VersionPolicy

internal fun VersionPolicyResponse.toDomain(): VersionPolicy? {
    val minimumSupported = AppVersion.parseOrNull(minimumSupportedVersion) ?: return null
    val latest = AppVersion.parseOrNull(latestVersion) ?: return null
    return VersionPolicy(
        minimumSupported = minimumSupported,
        latest = latest,
        storeUrl = storeUrl,
    )
}

internal fun NoticeResponse.toDomain(): Notice = Notice(
    id = id,
    title = title,
    body = body,
    linkUrl = linkUrl,
)
