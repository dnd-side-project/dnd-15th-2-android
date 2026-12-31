package com.qello.data.remote.model.auth

import kotlinx.serialization.Serializable

@Serializable
data class WithdrawalResponse(
    val status: String,
    val scheduledDeletionAt: String? = null,
)
