package com.qello.presentation.screen.main.received.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.InboxListing
import com.qello.domain.model.PostRecipientStatus
import com.qello.domain.model.ReportReason
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.InboxRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.mapper.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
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
import javax.inject.Inject

@HiltViewModel
class ReceivedQuestionListViewModel @Inject constructor(
    private val inboxRepository: InboxRepository,
    private val directionRepository: DirectionRepository,
) : ViewModel() {
    private val listing = MutableStateFlow(InboxListing(cards = emptyList(), chips = emptyList()))
    private val selectedSegmentKey = MutableStateFlow<String?>(null)
    private val answeredOnly = MutableStateFlow(false)
    private val isLoading = MutableStateFlow(false)

    val uiState: StateFlow<ReceivedQuestionListUiState> = combine(
        listing,
        selectedSegmentKey,
        answeredOnly,
        isLoading,
    ) { listing, selectedSegmentKey, answeredOnly, isLoading ->
        // 칩은 미답변만 집계한다. 방향을 고른 채 칩이 비어도 '전체'로 돌아갈 수 있어야 한다.
        val showDirectionFilter = listing.chips.isNotEmpty() || selectedSegmentKey != null

        ReceivedQuestionListUiState(
            // 서버는 답변 여부와 관계없이 전체를 돌려주므로 내 수신 상태로 거른다.
            cards = listing.cards
                .filter { (it.status == PostRecipientStatus.ANSWERED) == answeredOnly }
                .map { it.toUiModel() },
            chips = listing.chips,
            selectedSegmentKey = selectedSegmentKey,
            answeredOnly = answeredOnly,
            isLoading = isLoading,
            showDirectionFilter = showDirectionFilter,
            showAnsweredFilter = showDirectionFilter || listing.cards.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ReceivedQuestionListUiState(),
    )

    private val _sideEffect = Channel<ReceivedQuestionListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<ReceivedQuestionListSideEffect> = _sideEffect.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    /** 상세에서 답변하고 돌아온 경우처럼, 화면이 다시 보이면 최신 목록으로 바꾼다. */
    fun onScreenResumed() {
        if (loadJob?.isActive == true) return
        load(isSilent = true)
    }

    fun onSegmentSelected(segmentKey: String?) {
        if (selectedSegmentKey.value == segmentKey) return
        selectedSegmentKey.value = segmentKey
        load()
    }

    fun onAnsweredOnlyToggled() {
        answeredOnly.value = !answeredOnly.value
        load()
    }

    fun onHideSubmit(postRecipientId: Long) {
        // 응답을 기다리지 않고 먼저 목록에서 지운다. 실패하면 목록을 다시 불러와 복원한다.
        listing.value = listing.value.copy(
            cards = listing.value.cards.filterNot { it.postRecipientId == postRecipientId },
        )

        suspend { inboxRepository.skipInboxItem(postRecipientId) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        _sideEffect.send(ReceivedQuestionListSideEffect.PostHidden(postRecipientId))
                    }

                    is AppResult.Error -> {
                        _sideEffect.send(ReceivedQuestionListSideEffect.ShowSnackbar(result.error.toUiMessage()))
                        load()
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onHideUndo(postRecipientId: Long) {
        suspend { inboxRepository.undoSkipInboxItem(postRecipientId) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        load()
                        _sideEffect.send(ReceivedQuestionListSideEffect.HideUndone)
                    }

                    is AppResult.Error -> {
                        _sideEffect.send(ReceivedQuestionListSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onReportSubmit(postId: Long, reasonCode: ReportReason) {
        val detail = if (reasonCode == ReportReason.OTHER) "기타" else null

        suspend { directionRepository.reportPost(postId, reasonCode, detail) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> _sideEffect.send(ReceivedQuestionListSideEffect.ReportSubmitted)

                    is AppResult.Error -> {
                        _sideEffect.send(ReceivedQuestionListSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    /** [isSilent]이면 기존 목록을 그대로 둔 채 조회하고, 실패해도 알리지 않는다. */
    private fun load(isSilent: Boolean = false) {
        val segmentKey = selectedSegmentKey.value

        loadJob?.cancel()
        loadJob = suspend { inboxRepository.getInbox(segmentKey) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoading.value = !isSilent

                    is AppResult.Success -> {
                        isLoading.value = false
                        listing.value = result.data
                    }

                    is AppResult.Error -> {
                        isLoading.value = false
                        if (!isSilent) {
                            _sideEffect.send(ReceivedQuestionListSideEffect.ShowSnackbar(result.error.toUiMessage()))
                        }
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
