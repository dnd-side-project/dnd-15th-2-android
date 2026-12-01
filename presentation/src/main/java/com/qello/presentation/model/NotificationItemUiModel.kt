package com.qello.presentation.model

import androidx.annotation.StringRes
import com.qello.domain.model.NotificationType

data class NotificationItemUiModel(
    val id: Long,
    val type: NotificationType,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val timeAgo: String,
    val isUnread: Boolean,
    val hasTarget: Boolean,
)
