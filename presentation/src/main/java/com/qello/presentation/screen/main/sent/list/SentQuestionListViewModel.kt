package com.qello.presentation.screen.main.sent.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.SentPostCard
import com.qello.domain.model.SentPostCursor
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.SentPostRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.mapper.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class SentQuestionListViewModel @Inject constructor(
    private val sentPostRepository: SentPostRepository,
    directionRepository: DirectionRepository,
) : ViewModel() {
    private val cards = MutableStateFlow(emptyList<SentPostCard>())
    private val answeredOnly = MutableStateFlow(false)
    private val isLoading = MutableStateFlow(false)
    private val isLoadingMore = MutableStateFlow(false)

    private var nextCursor: SentPostCursor? = null
    private var endReached = false

    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var refreshJob: Job? = null
    private var isRefreshing = false
    private var isLoadMoreRequested = false

    val uiState: StateFlow<SentQuestionListUiState> = combine(
        cards,
        answeredOnly,
        isLoading,
        isLoadingMore,
    ) { cards, answeredOnly, isLoading, isLoadingMore ->
        SentQuestionListUiState(
            cards = cards.map { it.toUiModel() },
            answeredOnly = answeredOnly,
            isLoading = isLoading,
            isLoadingMore = isLoadingMore,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SentQuestionListUiState(),
    )

    private val _sideEffect = Channel<SentQuestionListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<SentQuestionListSideEffect> = _sideEffect.receiveAsFlow()

    init {
        load()
        directionRepository.answersReadPostIds
            .onEach { refreshReadCard(it) }
            .launchIn(viewModelScope)
    }

    /** 다른 화면에 있는 동안 도착한 답변과 새로 보낸 질문을 반영한다. 실패해도 기존 목록을 두고 알리지 않는다. */
    fun onScreenResumed() {
        if (loadJob?.isActive == true || refreshJob?.isActive == true) return

        refreshJob = viewModelScope.launch {
            isRefreshing = true
            loadMoreJob?.join()
            try {
                refreshLoadedCards()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.d(e, "보낸 질문 목록 갱신에 실패했습니다")
            }
            isRefreshing = false

            if (isLoadMoreRequested) {
                isLoadMoreRequested = false
                loadMore()
            }
        }
    }

    fun onAnsweredOnlyToggled() {
        answeredOnly.value = !answeredOnly.value
    }

    fun loadMore() {
        // 갱신이 끝나면 커서가 바뀌므로 그 뒤에 이어서 불러온다.
        if (isRefreshing) {
            isLoadMoreRequested = true
            return
        }
        if (isLoading.value || isLoadingMore.value || endReached) return
        val cursor = nextCursor ?: return

        loadMoreJob = suspend { sentPostRepository.getSentPosts(cursor = cursor) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoadingMore.value = true

                    is AppResult.Success -> {
                        isLoadingMore.value = false
                        nextCursor = result.data.nextCursor
                        endReached = result.data.nextCursor == null
                        cards.value = cards.value + result.data.cards
                    }

                    is AppResult.Error -> {
                        isLoadingMore.value = false
                        _sideEffect.send(SentQuestionListSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    /** 이미 불러온 범위를 처음부터 다시 조회해 한 번에 바꾼다. */
    private suspend fun refreshLoadedCards() {
        val loaded = cards.value
        val oldestSubmittedAt = loaded.lastOrNull()?.let { Instant.parse(it.submittedAt) }
        val limit = loaded.size.coerceIn(MIN_REFRESH_LIMIT, MAX_REFRESH_LIMIT)

        var latest = emptyList<SentPostCard>()
        var cursor: SentPostCursor? = null
        do {
            val page = sentPostRepository.getSentPosts(cursor = cursor, limit = limit)
            latest = latest + page.cards
            cursor = page.nextCursor
        } while (cursor != null && oldestSubmittedAt != null && Instant.parse(cursor.submittedAt) > oldestSubmittedAt)

        nextCursor = cursor
        endReached = cursor == null
        cards.value = latest
    }

    /** 답변을 읽은 질문의 카드만 바꿔서 이미 불러온 페이지와 스크롤 위치를 유지한다. */
    private suspend fun refreshReadCard(postId: Long) {
        // 읽기 전에 조회한 목록이 나중에 도착해 배지를 되살리지 않게 한다.
        refreshJob?.join()
        if (cards.value.none { it.postId == postId }) return

        // 읽은 뒤 도착한 답변이 있을 수 있어 서버 값을 쓴다. 조회에 실패하면 읽은 배지만 없앤다.
        val latest = try {
            sentPostRepository.getSentPostDetail(postId).card
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        cards.value = cards.value.map { card ->
            if (card.postId == postId) latest ?: card.copy(unreadAnswerCount = 0) else card
        }
    }

    private fun load() {
        loadJob = suspend { sentPostRepository.getSentPosts() }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoading.value = true

                    is AppResult.Success -> {
                        isLoading.value = false
                        nextCursor = result.data.nextCursor
                        endReached = result.data.nextCursor == null
                        cards.value = result.data.cards
                    }

                    is AppResult.Error -> {
                        isLoading.value = false
                        _sideEffect.send(SentQuestionListSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val MIN_REFRESH_LIMIT = 20

        /** 서버가 한 번에 허용하는 최대 개수 */
        const val MAX_REFRESH_LIMIT = 50
    }
}
