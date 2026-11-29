package com.qello.presentation.screen.main.notification

sealed interface NotificationDestination {
    data object ReceivedQuestionList : NotificationDestination

    data object SentQuestionList : NotificationDestination

    data object ReportHistory : NotificationDestination

    data object QuestionSuggestList : NotificationDestination

    data object QuestionCompose : NotificationDestination

    data object Home : NotificationDestination
}
