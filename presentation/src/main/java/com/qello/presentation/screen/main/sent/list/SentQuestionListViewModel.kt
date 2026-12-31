package com.qello.presentation.screen.main.sent.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.SentPostCard
import com.qello.domain.model.SentPostCursor
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.SentPostRepository
import com.qello.domain.result.AppError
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    private val status = MutableStateFlow(LoadStatus())

    private var nextCursor: SentPostCursor? = null

    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var refreshJob: Job? = null
    private var isRefreshing = false
    private var isLoadMoreRequested = false

    val uiState: StateFlow<SentQuestionListUiState> = combine(
        cards,
        answeredOnly,
        status,
    ) { cards, answeredOnly, status ->
        SentQuestionListUiState(
            cards = cards.filter { !answeredOnly || it.isAnswered }.map { it.toUiModel() },
            answeredOnly = answeredOnly,
            isLoading = status.isLoading,
            isLoadingMore = status.isLoadingMore,
            isEndReached = status.isEndReached,
            isLoadFailed = status.isFailed,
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

            if (isLoadMoreRequested || needsAnsweredSearch()) {
                isLoadMoreRequested = false
                loadMore()
            }
        }
    }

    fun onAnsweredOnlyToggled() {
        answeredOnly.value = !answeredOnly.value
        if (!needsAnsweredSearch()) return
        if (status.value.isFailed) onRetryClick() else loadMore()
    }

    fun onRetryClick() {
        if (!status.value.isFailed) return

        if (nextCursor != null) {
            status.update { it.copy(isFailed = false) }
            loadMore()
        } else if (!isRefreshing) {
            load()
        }
    }

    fun loadMore() {
        // 갱신이 끝나면 커서가 바뀌므로 그 뒤에 이어서 불러온다.
        if (isRefreshing) {
            isLoadMoreRequested = true
            return
        }
        // 실패한 뒤에는 스크롤 위치만으로 요청을 반복하지 않는다.
        if (status.value.isLoading || status.value.isLoadingMore || status.value.isFailed) return
        if (nextCursor == null) return

        loadMoreJob = viewModelScope.launch {
            status.update { it.copy(isLoadingMore = true) }
            try {
                loadNextPages()
                status.update { it.copy(isLoadingMore = false, isEndReached = nextCursor == null) }
            } catch (e: AppError) {
                status.update { it.copy(isLoadingMore = false, isFailed = true) }
                _sideEffect.send(SentQuestionListSideEffect.ShowSnackbar(e.toUiMessage()))
            }
        }
    }

    /**
     * 다음 페이지를 불러온다. 서버에는 답변 유무 필터가 없으므로, 필터가 켜져 있으면
     * 답변 온 질문이 나오거나 끝에 닿을 때까지 이어서 불러온다.
     */
    private suspend fun loadNextPages() {
        do {
            val page = sentPostRepository.getSentPosts(
                cursor = nextCursor,
                limit = if (answeredOnly.value) MAX_PAGE_LIMIT else DEFAULT_PAGE_LIMIT,
            )
            nextCursor = page.nextCursor
            cards.value = cards.value + page.cards
        } while (answeredOnly.value && page.cards.none { it.isAnswered } && nextCursor != null)
    }

    private fun needsAnsweredSearch() = answeredOnly.value && cards.value.none { it.isAnswered }

    /** 이미 불러온 범위를 처음부터 다시 조회해 한 번에 바꾼다. */
    private suspend fun refreshLoadedCards() {
        val loaded = cards.value
        val oldestSubmittedAt = loaded.lastOrNull()?.let { Instant.parse(it.submittedAt) }
        val limit = loaded.size.coerceIn(DEFAULT_PAGE_LIMIT, MAX_PAGE_LIMIT)

        var latest = emptyList<SentPostCard>()
        var cursor: SentPostCursor? = null
        do {
            val page = sentPostRepository.getSentPosts(cursor = cursor, limit = limit)
            latest = latest + page.cards
            cursor = page.nextCursor
        } while (cursor != null && oldestSubmittedAt != null && Instant.parse(cursor.submittedAt) > oldestSubmittedAt)

        nextCursor = cursor
        cards.value = latest
        status.update { it.copy(isEndReached = cursor == null, isFailed = false) }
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
        loadJob = viewModelScope.launch {
            status.value = LoadStatus(isLoading = true)
            try {
                val page = sentPostRepository.getSentPosts()
                nextCursor = page.nextCursor
                cards.value = page.cards
                status.value = LoadStatus(isEndReached = page.nextCursor == null)
                if (needsAnsweredSearch()) loadMore()
            } catch (e: AppError) {
                status.value = LoadStatus(isFailed = true)
                _sideEffect.send(SentQuestionListSideEffect.ShowSnackbar(e.toUiMessage()))
            }
        }
    }

    private data class LoadStatus(
        val isLoading: Boolean = false,
        val isLoadingMore: Boolean = false,
        val isEndReached: Boolean = false,
        val isFailed: Boolean = false,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val DEFAULT_PAGE_LIMIT = 20

        /** 서버가 한 번에 허용하는 최대 개수 */
        const val MAX_PAGE_LIMIT = 50
    }
}

private val SentPostCard.isAnswered get() = answerCount > 0
