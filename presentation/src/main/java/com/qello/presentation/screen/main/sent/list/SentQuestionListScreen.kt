package com.qello.presentation.screen.main.sent.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.bottombar.HomeBottomBarTab
import com.qello.presentation.designsystem.component.bottombar.QelloBottomBarScaffold
import com.qello.presentation.designsystem.component.button.QelloIconButton
import com.qello.presentation.designsystem.component.image.QelloQuestionCard
import com.qello.presentation.designsystem.component.loading.QelloLoadingOverlay
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.model.asString

@Composable
fun SentQuestionListScreen(
    onItemClick: (Int) -> Unit,
    onNavigateToReceivedQuestion: () -> Unit,
    onNavigateToNotification: () -> Unit,
    onNavigateToQuestionSuggestList: () -> Unit,
    onNavigateHome: () -> Unit,
    showSnackbar: suspend (message: String) -> Unit,
    viewModel: SentQuestionListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current

    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is SentQuestionListSideEffect.ShowSnackbar -> showSnackbar(effect.message.asString(resources))
            }
        }
    }

    QelloBottomBarScaffold(
        selectedTab = HomeBottomBarTab.SENT,
        onTabClick = { tab ->
            if (tab == HomeBottomBarTab.RECEIVED) onNavigateToReceivedQuestion()
        },
        onCenterClick = onNavigateHome,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(QelloTheme.gradient.backgroundDefault),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QelloTheme.spacing.spacing20)
                        .padding(top = QelloTheme.spacing.spacing24, bottom = QelloTheme.spacing.spacing8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QelloText(
                        text = "보낸 질문",
                        style = QelloTheme.typography.heading2,
                        color = QelloTheme.colors.label.strong,
                        modifier = Modifier.weight(1f),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing12)) {
                        QelloIconButton(
                            painter = painterResource(R.drawable.ic_bell),
                            onClick = onNavigateToNotification,
                        )

                        QelloIconButton(
                            painter = painterResource(R.drawable.ic_hamburgerbar),
                            onClick = onNavigateToQuestionSuggestList,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(QelloTheme.colors.background.normalStrong),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QelloTheme.spacing.spacing20, vertical = QelloTheme.spacing.spacing12),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = viewModel::onAnsweredOnlyToggled,
                        ),
                    ) {
                        QelloText(
                            text = "답변 온 질문만 보기",
                            style = QelloTheme.typography.caption2,
                            color = if (uiState.answeredOnly) QelloTheme.colors.label.strong else QelloTheme.colors.label.assistive,
                        )

                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = if (uiState.answeredOnly) QelloTheme.colors.label.strong else QelloTheme.colors.label.assistive,
                            modifier = Modifier.size(width = 18.dp, height = 12.dp),
                        )
                    }
                }

                if (uiState.cards.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(bottom = 102.dp + 37.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            uiState.isEndReached -> EmptyMessage()
                            uiState.isLoadFailed -> LoadRetry(onRetryClick = viewModel::onRetryClick)
                            !uiState.isLoading -> CircularProgressIndicator(color = QelloTheme.colors.label.assistive)
                        }
                    }
                } else {
                    val listState = rememberLazyListState()

                    // LazyColumn은 보고 있던 카드에 위치를 맞춘다. 맨 위를 보고 있었다면 새로 추가된 카드가 보이게 한다.
                    DisposableEffect(uiState.cards.first().postId) {
                        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                            listState.requestScrollToItem(0)
                        }
                        onDispose { }
                    }

                    LaunchedEffect(listState, uiState.cards.size) {
                        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                            .collect { lastVisibleIndex ->
                                if (lastVisibleIndex != null && lastVisibleIndex >= uiState.cards.size - 3) {
                                    viewModel.loadMore()
                                }
                            }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.padding(bottom = QelloTheme.spacing.spacing72),
                        contentPadding = PaddingValues(
                            start = QelloTheme.spacing.spacing20,
                            end = QelloTheme.spacing.spacing20,
                            top = QelloTheme.spacing.spacing16,
                            bottom = QelloTheme.spacing.spacing64,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(uiState.cards, key = { it.postId }) { card ->
                            QelloQuestionCard(
                                title = card.questionText,
                                photo = card.media.firstOrNull(),
                                location = card.coarseRegionCode.orEmpty(),
                                timeText = stringResource(R.string.sent_question_time, card.localTimeLabel),
                                commentCount = card.answerCount.toInt(),
                                likeCount = card.reactionCount.toInt(),
                                postedAt = card.postedAtLabel,
                                distance = null,
                                badgeText = if (card.unreadAnswerCount > 0) "새로운 답변 ${card.unreadAnswerCount}개" else null,
                                onClick = { onItemClick(card.postId.toInt()) },
                                onMoreClick = {},
                                showMoreButton = false,
                            )
                        }

                        if (uiState.isLoadFailed) {
                            item {
                                LoadRetry(
                                    onRetryClick = viewModel::onRetryClick,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        if (uiState.isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = QelloTheme.spacing.spacing16),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = QelloTheme.colors.label.assistive)
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.isLoading) {
                QelloLoadingOverlay()
            }
        }
    }
}

@Composable
private fun EmptyMessage() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            painter = painterResource(R.drawable.ic_message),
            contentDescription = null,
            tint = QelloTheme.colors.label.assistive,
            modifier = Modifier.size(width = 65.dp, height = 51.2.dp),
        )

        Spacer(Modifier.height(QelloTheme.spacing.spacing20))

        QelloText(
            text = "보낸 질문이 없어요",
            style = QelloTheme.typography.caption2,
            color = QelloTheme.colors.label.assistive,
            modifier = Modifier.padding(horizontal = QelloTheme.spacing.spacing20),
        )
    }
}

@Composable
private fun LoadRetry(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        QelloText(
            text = stringResource(R.string.sent_list_load_error),
            style = QelloTheme.typography.caption2,
            color = QelloTheme.colors.label.assistive,
        )

        QelloText(
            text = stringResource(R.string.sent_list_load_retry),
            style = QelloTheme.typography.caption2,
            color = QelloTheme.colors.primary.normal,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onRetryClick)
                .padding(QelloTheme.spacing.spacing12),
        )
    }
}
