package com.qello.presentation.push

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.qello.domain.model.NotificationType
import com.qello.domain.permission.PermissionChecker
import com.qello.presentation.R
import com.qello.presentation.navigation.deeplink.QelloDeepLinks
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class QelloPushNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissionChecker: PermissionChecker,
) {
    private val notificationManager = NotificationManagerCompat.from(context)

    fun createChannel() {
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.push_channel_name))
            .setDescription(context.getString(R.string.push_channel_description))
            .build()
        notificationManager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun show(data: Map<String, String>) {
        if (!canNotify()) return

        val payload = PushPayload.from(data)
        val texts = payload.type.pushTexts(hasRemainingTime = payload.hasRemainingTime)
        val body = if (payload.count > 1) {
            context.getString(texts.groupedBody, payload.count)
        } else {
            context.getString(texts.body)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(context.getString(texts.title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(createInboxPendingIntent())
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_BASE + payload.type.ordinal, notification)
    }

    private fun canNotify(): Boolean =
        permissionChecker.isNotificationPermissionGranted() && notificationManager.areNotificationsEnabled()

    private fun createInboxPendingIntent(): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, QelloDeepLinks.NOTIFICATION_INBOX.toUri())
            .setPackage(context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            INBOX_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private data class PushPayload(
        val type: NotificationType,
        val count: Int,
        val hasRemainingTime: Boolean,
    ) {
        companion object {
            fun from(data: Map<String, String>): PushPayload = PushPayload(
                type = NotificationType.entries.firstOrNull { it.name == data[KEY_TYPE] } ?: NotificationType.UNKNOWN,
                count = data[KEY_COUNT]?.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                hasRemainingTime = data[KEY_HAS_REMAINING_TIME] == "true",
            )
        }
    }

    private data class PushTexts(
        @StringRes val title: Int,
        @StringRes val body: Int,
        @StringRes val groupedBody: Int,
    )

    private fun NotificationType.pushTexts(hasRemainingTime: Boolean): PushTexts = when (this) {
        NotificationType.DIRECTION_POST_RECEIVED -> if (hasRemainingTime) {
            PushTexts(
                title = R.string.push_direction_post_received_title,
                body = R.string.push_direction_post_received_body_remaining,
                groupedBody = R.string.push_direction_post_received_body_grouped_remaining,
            )
        } else {
            PushTexts(
                title = R.string.push_direction_post_received_title,
                body = R.string.push_direction_post_received_body,
                groupedBody = R.string.push_direction_post_received_body_grouped,
            )
        }

        NotificationType.ANSWER_RECEIVED -> PushTexts(
            title = R.string.push_answer_received_title,
            body = R.string.push_answer_received_body,
            groupedBody = R.string.push_answer_received_body_grouped,
        )

        NotificationType.ANSWER_REACTED -> PushTexts(
            title = R.string.push_answer_reacted_title,
            body = R.string.push_answer_reacted_body,
            groupedBody = R.string.push_answer_reacted_body_grouped,
        )

        NotificationType.REPORT_RESOLVED -> PushTexts(
            title = R.string.push_report_resolved_title,
            body = R.string.push_report_resolved_body,
            groupedBody = R.string.push_report_resolved_body_grouped,
        )

        NotificationType.QUESTION_PROPOSAL_REVIEWED -> PushTexts(
            title = R.string.push_question_proposal_reviewed_title,
            body = R.string.push_question_proposal_reviewed_body,
            groupedBody = R.string.push_question_proposal_reviewed_body_grouped,
        )

        NotificationType.QUESTION_RECOMMENDED -> PushTexts(
            title = R.string.push_question_recommended_title,
            body = R.string.push_question_recommended_body,
            groupedBody = R.string.push_question_recommended_body_grouped,
        )

        NotificationType.UNKNOWN -> PushTexts(
            title = R.string.push_unknown_title,
            body = R.string.push_unknown_body,
            groupedBody = R.string.push_unknown_body_grouped,
        )
    }

    private companion object {
        const val CHANNEL_ID = "qello_default"
        const val NOTIFICATION_ID_BASE = 1_000
        const val INBOX_REQUEST_CODE = 1_000
        const val KEY_TYPE = "type"
        const val KEY_COUNT = "count"
        const val KEY_HAS_REMAINING_TIME = "hasRemainingTime"
    }
}
