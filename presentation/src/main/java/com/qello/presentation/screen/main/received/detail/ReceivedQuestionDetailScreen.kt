package com.qello.presentation.screen.main.received.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.bottomsheet.QelloMoreBottomSheet
import com.qello.presentation.designsystem.component.image.QelloReportBottomSheet
import com.qello.presentation.designsystem.component.bottomsheet.QelloReportCompleteOverlay
import com.qello.presentation.designsystem.component.button.QelloBackButton
import com.qello.presentation.designsystem.component.button.QelloMoreButton
import com.qello.presentation.designsystem.component.button.QelloShareButton
import com.qello.presentation.designsystem.component.image.QelloFeedImage
import com.qello.presentation.designsystem.component.image.QelloCommentItem
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloColorPalette
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.model.asString
import kotlinx.coroutines.launch

/** 목록의 첫 항목은 질문이고, 검토 중인 내 답변이 바로 뒤에 온다. */
private const val PENDING_ANSWER_INDEX = 1

@Composable
fun ReceivedQuestionDetailScreen(
    questionId: Int,
    onBack: () -> Unit,
    onNavigateToShare: (Int) -> Unit,
    showSnackbar: suspend (message: String) -> Unit,
    viewModel: ReceivedQuestionDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val card = uiState.card
    val coroutineScope = rememberCoroutineScope()
    val hideSnackbarHostState = remember { SnackbarHostState() }

    val listState = rememberLazyListState()

    var commentInput by remember { mutableStateOf("") }

    var showPostMoreSheet by remember { mutableStateOf(false) }
    var showPostReportSheet by remember { mutableStateOf(false) }
    var reportAnswerId by remember { mutableStateOf<Long?>(null) }
    var showReportComplete by remember { mutableStateOf(false) }

    LaunchedEffect(questionId) {
        viewModel.load(questionId.toLong())
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        onPauseOrDispose { viewModel.onScreenPaused() }
    }

    // 질문 사진이 길면 답변이 화면 밖에 있으므로, 접수된 답변이 보이게 옮긴다
    LaunchedEffect(uiState.pendingAnswer?.answerId) {
        if (uiState.pendingAnswer != null) listState.animateScrollToItem(PENDING_ANSWER_INDEX)
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is ReceivedQuestionDetailSideEffect.ShowSnackbar -> showSnackbar(effect.message.asString(resources))
                ReceivedQuestionDetailSideEffect.AnswerSubmitted -> commentInput = ""
                ReceivedQuestionDetailSideEffect.ReportSubmitted -> showReportComplete = true

                ReceivedQuestionDetailSideEffect.PostHidden -> {
                    coroutineScope.launch {
                        val result = hideSnackbarHostState.showSnackbar(
                            message = "글을 숨겼어요",
                            actionLabel = "실행취소",
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.onPostHideUndo()
                        } else {
                            onBack()
                        }
                    }
                }

                ReceivedQuestionDetailSideEffect.HideUndone -> {
                    hideSnackbarHostState.showSnackbar(message = "실행취소했어요", duration = SnackbarDuration.Short)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(QelloTheme.gradient.backgroundDefault)
                .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QelloTheme.spacing.spacing20)
                    .padding(top = QelloTheme.spacing.spacing24, bottom = QelloTheme.spacing.spacing28),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QelloBackButton(onClick = onBack)

                Spacer(Modifier.weight(1f))

                Row(horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing16)) {
                    QelloShareButton(onClick = { onNavigateToShare(questionId) })
                    QelloMoreButton(onClick = { showPostMoreSheet = true })
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    bottom = QelloTheme.spacing.spacing20,
                ),
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = QelloTheme.spacing.spacing20 + QelloTheme.spacing.spacing6)) {
                        QelloText(
                            text = card?.questionText.orEmpty(),
                            style = QelloTheme.typography.body1,
                            color = QelloTheme.colors.label.strong,
                        )

                        if (!card?.bodyText.isNullOrBlank()) {
                            QelloText(
                                text = card.bodyText,
                                style = QelloTheme.typography.caption1,
                                color = QelloTheme.colors.label.normal1,
                                modifier = Modifier.padding(top = QelloTheme.spacing.spacing4),
                            )
                        }
                    }

                    card?.media?.firstOrNull()?.let { photo ->
                        QelloFeedImage(
                            photo = photo,
                            modifier = Modifier
                                .padding(horizontal = QelloTheme.spacing.spacing20)
                                .padding(top = QelloTheme.spacing.spacing16)
                                .clip(RoundedCornerShape(QelloTheme.radius.radius20)),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QelloTheme.spacing.spacing20 + QelloTheme.spacing.spacing4)
                            .padding(top = QelloTheme.spacing.spacing12, bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing16)) {
                            DetailStat(iconRes = R.drawable.ic_comment, value = "${card?.answerCount ?: 0}")
                            DetailStat(
                                iconRes = R.drawable.ic_heart,
                                value = "${card?.reactionCount ?: 0}",
                                tint = if (card?.reactedByMe == true) QelloColorPalette.Bule50 else QelloTheme.colors.label.alternative,
                                onClick = viewModel::onReactionToggle,
                            )
                        }

                        DetailStat(iconRes = R.drawable.ic_location, value = card?.distanceLabel.orEmpty())
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(QelloTheme.spacing.spacing4)
                            .background(QelloTheme.colors.background.elevatedStrong),
                    )
                }

                uiState.pendingAnswer?.let { pendingAnswer ->
                    item(key = pendingAnswer.answerId) {
                        PendingAnswerItem(
                            pendingAnswer = pendingAnswer,
                            onRefreshClick = viewModel::onPendingAnswerRefresh,
                            modifier = Modifier
                                .padding(horizontal = QelloTheme.spacing.spacing20)
                                .padding(top = QelloTheme.spacing.spacing12),
                        )
                    }
                }

                itemsIndexed(uiState.answers, key = { _, answer -> answer.answerId }) { index, answer ->
                    QelloCommentItem(
                        username = answer.authorNickname,
                        meta = "${answer.relativeTimeLabel} · ${answer.authorCoarseRegionCode.orEmpty()} · " +
                            answer.distanceLabel,
                        text = answer.bodyText,
                        photo = answer.media.firstOrNull(),
                        likeCount = answer.reactionCount.toInt(),
                        showTranslate = false,
                        liked = answer.reactedByMe,
                        onLikeClick = { viewModel.onAnswerReactionToggle(answer.answerId) },
                        onMoreClick = { reportAnswerId = answer.answerId },
                        onTranslateClick = {},
                        modifier = Modifier
                            .padding(horizontal = QelloTheme.spacing.spacing20)
                            .padding(top = if (index == 0 && uiState.pendingAnswer == null) QelloTheme.spacing.spacing12 else QelloTheme.spacing.spacing20),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QelloTheme.spacing.spacing20, vertical = QelloTheme.spacing.spacing24),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
            ) {
                Box(
                    modifier = Modifier
                        .size(QelloTheme.iconSize.size40)
                        .clip(CircleShape)
                        .background(QelloColorPalette.Navy20)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        tint = QelloTheme.colors.label.assistive,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(QelloTheme.radius.radius20))
                        .background(QelloColorPalette.Navy20)
                        .padding(start = 18.dp, end = QelloTheme.spacing.spacing8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (commentInput.isEmpty()) {
                            QelloText(
                                text = "답변을 보내보세요!",
                                style = QelloTheme.typography.caption1,
                                color = QelloTheme.textFieldColors.label.default,
                            )
                        }

                        BasicTextField(
                            value = commentInput,
                            onValueChange = { commentInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = QelloTheme.typography.body2.copy(color = QelloTheme.textFieldColors.label.active),
                            cursorBrush = SolidColor(QelloTheme.textFieldColors.label.active),
                            singleLine = true,
                        )
                    }

                    if (commentInput.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(QelloColorPalette.Navy10)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { viewModel.onAnswerSubmit(commentInput) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow),
                                contentDescription = null,
                                tint = QelloColorPalette.Neutral100,
                                modifier = Modifier.size(width = 10.dp, height = 15.dp),
                            )
                        }
                    }
                }
            }
        }

        if (showReportComplete) {
            QelloReportCompleteOverlay(onCloseClick = { showReportComplete = false })
        }

        SnackbarHost(
            hostState = hideSnackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = QelloTheme.spacing.spacing20),
        )
    }

    if (showPostMoreSheet) {
        QelloMoreBottomSheet(
            onDismissRequest = { showPostMoreSheet = false },
            onHideClick = {
                viewModel.onPostHideSubmit()
                showPostMoreSheet = false
            },
            onReportClick = {
                showPostMoreSheet = false
                showPostReportSheet = true
            },
        )
    }

    if (showPostReportSheet) {
        QelloReportBottomSheet(
            onDismissRequest = { showPostReportSheet = false },
            onReasonSelected = { reasonCode ->
                viewModel.onPostReportSubmit(reasonCode)
                showPostReportSheet = false
            },
        )
    }

    if (reportAnswerId != null) {
        QelloReportBottomSheet(
            onDismissRequest = { reportAnswerId = null },
            onReasonSelected = { reasonCode ->
                viewModel.onAnswerReportSubmit(reportAnswerId!!, reasonCode)
                reportAnswerId = null
            },
        )
    }
}

@Composable
private fun DetailStat(
    iconRes: Int,
    value: String,
    tint: Color = QelloTheme.colors.label.alternative,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing4),
        modifier = if (onClick != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
        } else {
            Modifier
        },
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(QelloTheme.iconSize.size16),
        )

        QelloText(
            text = value,
            style = QelloTheme.typography.caption3,
            color = QelloTheme.colors.label.assistive,
        )
    }
}

