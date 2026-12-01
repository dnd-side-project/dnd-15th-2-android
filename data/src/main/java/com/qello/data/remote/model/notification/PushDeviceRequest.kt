package com.qello.data.remote.model.notification

import kotlinx.serialization.Serializable

/**
 * 푸시 기기 등록·해지 요청
 */
@Serializable
data class PushDeviceRequest(
    val platform: String,
    val fid: String,
)
