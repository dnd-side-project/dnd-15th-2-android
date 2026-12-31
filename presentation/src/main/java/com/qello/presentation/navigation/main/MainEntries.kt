package com.qello.presentation.navigation.main

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.qello.presentation.common.CompassDirection
import com.qello.presentation.navigation.Navigator
import com.qello.presentation.screen.main.MainScreen
import com.qello.presentation.screen.main.notification.NotificationDestination
import com.qello.presentation.screen.main.notification.NotificationRoute
import com.qello.presentation.screen.main.question.complete.QuestionCompleteScreen
import com.qello.presentation.screen.main.question.complete.QuestionCompleteType
import com.qello.presentation.screen.main.question.complete.toContent
import com.qello.presentation.screen.main.question.compose.QuestionComposeScreen
import com.qello.presentation.screen.main.question.direction.QuestionDirectionScreen
import com.qello.presentation.screen.main.question.suggest.QuestionSuggestComposeScreen
import com.qello.presentation.screen.main.question.suggest.QuestionSuggestListRoute
import com.qello.presentation.screen.main.received.detail.ReceivedQuestionDetailScreen
import com.qello.presentation.screen.main.received.list.ReceivedQuestionListScreen
import com.qello.presentation.screen.main.received.share.ReceivedQuestionShareScreen
import com.qello.presentation.screen.main.sent.detail.SentQuestionDetailScreen
import com.qello.presentation.screen.main.sent.list.SentQuestionListScreen
import com.qello.presentation.screen.main.sent.share.SentQuestionShareScreen
import com.qello.presentation.screen.main.setting.SettingScreen
import com.qello.presentation.screen.main.setting.info.AppInfoScreen
import com.qello.presentation.screen.main.setting.oss.OpenSourceLicensesScreen
import com.qello.presentation.screen.main.setting.profile.ProfileEditScreen
import com.qello.presentation.screen.main.setting.report.ReportHistoryRoute
import com.qello.presentation.screen.main.setting.terms.TermsPolicyScreen
import com.qello.presentation.screen.main.setting.withdrawal.WithdrawalScreen

fun EntryProviderScope<NavKey>.mainEntries(
    navigator: Navigator,
    showSnackbar: suspend (message: String) -> Unit,
) {
    entry<MainNavKey.Main> {
        MainScreen(
            onNavigateToQuestionCompose = { navigator.navigate(MainNavKey.QuestionCompose) },
            onNavigateToNotification = { navigator.navigate(MainNavKey.Notification) },
            onNavigateToReceivedQuestion = { navigator.navigate(MainNavKey.ReceivedQuestionList) },
            onNavigateToSentQuestion = { navigator.navigate(MainNavKey.SentQuestionList) },
            onNavigateToQuestionSuggestList = { navigator.navigate(MainNavKey.QuestionSuggestList) },
            onNavigateToSetting = { navigator.navigate(MainNavKey.Setting) },
        )
    }

    entry<MainNavKey.QuestionCompose> {
        QuestionComposeScreen(
            onBack = { navigator.goBack() },
            onNext = { bodyText, mediaId, approvedQuestionId ->
                navigator.navigate(
                    MainNavKey.QuestionDirection(
                        bodyText = bodyText,
                        mediaId = mediaId,
                        approvedQuestionId = approvedQuestionId,
                    ),
                )
            },
            onNavigateToSuggest = { navigator.navigate(MainNavKey.QuestionSuggestCompose) },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.QuestionDirection> { key ->
        QuestionDirectionScreen(
            bodyText = key.bodyText,
            mediaId = key.mediaId,
            approvedQuestionId = key.approvedQuestionId,
            onBack = { navigator.goBack() },
            onSendComplete = { segmentKey ->
                navigator.navigate(
                    MainNavKey.QuestionComplete(type = QuestionCompleteType.SEND_QUESTION, segmentKey = segmentKey),
                )
            },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.QuestionSuggestCompose> {
        QuestionSuggestComposeScreen(
            onBack = { navigator.goBack() },
            onSendComplete = {
                navigator.navigate(MainNavKey.QuestionComplete(type = QuestionCompleteType.SUGGEST_QUESTION))
            },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.QuestionSuggestList> {
        QuestionSuggestListRoute(
            onBack = { navigator.goBack() },
            onNavigateToSuggestCompose = { navigator.navigate(MainNavKey.QuestionSuggestCompose) },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.Notification> {
        NotificationRoute(
            onBack = { navigator.goBack() },
            onNavigate = { destination -> navigator.navigate(destination.toNavKey()) },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.ReceivedQuestionList> {
        ReceivedQuestionListScreen(
            onItemClick = { id -> navigator.navigate(MainNavKey.ReceivedQuestionDetail(questionId = id)) },
            onNavigateToSentQuestion = { navigator.navigate(MainNavKey.SentQuestionList) },
            onNavigateToNotification = { navigator.navigate(MainNavKey.Notification) },
            onNavigateToQuestionSuggestList = { navigator.navigate(MainNavKey.QuestionSuggestList) },
            onNavigateHome = { navigator.navigate(MainNavKey.Main) },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.ReceivedQuestionDetail> { key ->
        ReceivedQuestionDetailScreen(
            questionId = key.questionId,
            onBack = { navigator.goBack() },
            onNavigateToShare = { id -> navigator.navigate(MainNavKey.ReceivedQuestionShare(questionId = id)) },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.ReceivedQuestionShare> { key ->
        ReceivedQuestionShareScreen(
            questionId = key.questionId,
            onBack = { navigator.goBack() },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.SentQuestionList> {
        SentQuestionListScreen(
            onItemClick = { id -> navigator.navigate(MainNavKey.SentQuestionDetail(questionId = id)) },
            onNavigateToReceivedQuestion = { navigator.navigate(MainNavKey.ReceivedQuestionList) },
            onNavigateToNotification = { navigator.navigate(MainNavKey.Notification) },
            onNavigateToQuestionSuggestList = { navigator.navigate(MainNavKey.QuestionSuggestList) },
            onNavigateHome = { navigator.navigate(MainNavKey.Main) },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.SentQuestionDetail> { key ->
        SentQuestionDetailScreen(
            questionId = key.questionId,
            onBack = { navigator.goBack() },
            onNavigateToShare = { id -> navigator.navigate(MainNavKey.SentQuestionShare(questionId = id)) },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.SentQuestionShare> { key ->
        SentQuestionShareScreen(
            questionId = key.questionId,
            onBack = { navigator.goBack() },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.QuestionComplete> { key ->
        val content = key.type.toContent(direction = CompassDirection.fromSegmentKey(key.segmentKey))
        // null이면 홈으로 이동한다
        val (primaryDestination, secondaryDestination) = when (key.type) {
            QuestionCompleteType.SEND_QUESTION -> MainNavKey.SentQuestionList to null
            QuestionCompleteType.SUGGEST_QUESTION -> null to MainNavKey.QuestionCompose
        }
        val navigateTo = { destination: MainNavKey? ->
            navigator.popToTopLevelStart()
            destination?.let { navigator.navigate(it) }
            Unit
        }

        QuestionCompleteScreen(
            titleLine1 = content.titleLine1,
            titleLine2 = content.titleLine2,
            caption = content.caption,
            imageRes = content.imageRes,
            primaryButtonText = content.primaryButtonText,
            secondaryButtonText = content.secondaryButtonText,
            onPrimaryClick = { navigateTo(primaryDestination) },
            onSecondaryClick = { navigateTo(secondaryDestination) },
        )
    }

    entry<MainNavKey.Setting> {
        SettingScreen(
            onBack = { navigator.goBack() },
            onNavigateToProfileEdit = { navigator.navigate(MainNavKey.ProfileEdit) },
            onNavigateToNotification = { navigator.navigate(MainNavKey.Notification) },
            onNavigateToQuestionSuggestList = { navigator.navigate(MainNavKey.QuestionSuggestList) },
            onNavigateToReportHistory = { navigator.navigate(MainNavKey.ReportHistory) },
            onNavigateToTermsPolicy = { navigator.navigate(MainNavKey.TermsPolicy) },
            onNavigateToAppInfo = { navigator.navigate(MainNavKey.AppInfo) },
            onNavigateToWithdrawal = { navigator.navigate(MainNavKey.Withdrawal) },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.ProfileEdit> {
        ProfileEditScreen(
            onBack = { navigator.goBack() },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.ReportHistory> {
        ReportHistoryRoute(
            onBack = { navigator.goBack() },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.TermsPolicy> {
        TermsPolicyScreen(
            onBack = { navigator.goBack() },
        )
    }

    entry<MainNavKey.AppInfo> {
        AppInfoScreen(
            onBack = { navigator.goBack() },
            onNavigateToOpenSourceLicenses = { navigator.navigate(MainNavKey.OpenSourceLicenses) },
        )
    }

    entry<MainNavKey.Withdrawal> {
        WithdrawalScreen(
            onBack = { navigator.goBack() },
            showSnackbar = showSnackbar,
        )
    }

    entry<MainNavKey.OpenSourceLicenses> {
        OpenSourceLicensesScreen(onBack = { navigator.goBack() })
    }
}

private fun NotificationDestination.toNavKey(): MainNavKey = when (this) {
    NotificationDestination.ReceivedQuestionList -> MainNavKey.ReceivedQuestionList
    NotificationDestination.SentQuestionList -> MainNavKey.SentQuestionList
    NotificationDestination.ReportHistory -> MainNavKey.ReportHistory
    NotificationDestination.QuestionSuggestList -> MainNavKey.QuestionSuggestList
    NotificationDestination.QuestionCompose -> MainNavKey.QuestionCompose
}
