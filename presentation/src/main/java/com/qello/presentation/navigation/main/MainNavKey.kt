package com.qello.presentation.navigation.main

import androidx.navigation3.runtime.NavKey
import com.qello.presentation.screen.main.question.complete.QuestionCompleteType
import kotlinx.serialization.Serializable

@Serializable
sealed interface MainNavKey : NavKey {
    @Serializable
    data object Main : MainNavKey

    @Serializable
    data object QuestionCompose : MainNavKey

    @Serializable
    data class QuestionDirection(
        val bodyText: String,
        val mediaId: Long?,
        val approvedQuestionId: Long,
    ) : MainNavKey

    @Serializable
    data object QuestionSuggestCompose : MainNavKey

    @Serializable
    data object QuestionSuggestList : MainNavKey

    @Serializable
    data class QuestionComplete(
        val type: QuestionCompleteType,
        /** 질문을 보낸 방향. 질문 제안처럼 방향이 없는 완료 화면에서는 null이다. */
        val segmentKey: String? = null,
    ) : MainNavKey

    @Serializable
    data object Notification : MainNavKey

    @Serializable
    data object ReceivedQuestionList : MainNavKey

    @Serializable
    data class ReceivedQuestionDetail(val questionId: Int) : MainNavKey

    @Serializable
    data class ReceivedQuestionShare(val questionId: Int) : MainNavKey

    @Serializable
    data object SentQuestionList : MainNavKey

    @Serializable
    data class SentQuestionDetail(val questionId: Int) : MainNavKey

    @Serializable
    data class SentQuestionShare(val questionId: Int) : MainNavKey

    @Serializable
    data object Setting : MainNavKey

    @Serializable
    data object ProfileEdit : MainNavKey

    @Serializable
    data object ReportHistory : MainNavKey

    @Serializable
    data object TermsPolicy : MainNavKey

    @Serializable
    data object AppInfo : MainNavKey

    @Serializable
    data object Withdrawal : MainNavKey

    @Serializable
    data object OpenSourceLicenses : MainNavKey
}
