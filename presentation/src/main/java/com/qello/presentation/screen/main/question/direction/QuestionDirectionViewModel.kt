package com.qello.presentation.screen.main.question.direction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.R
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.model.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class QuestionDirectionViewModel @Inject constructor(
    private val directionRepository: DirectionRepository,
    private val submissionKeys: QuestionSubmissionKeys,
) : ViewModel() {
    private val isSending = MutableStateFlow(false)

    val uiState: StateFlow<QuestionDirectionUiState> = isSending
        .map { QuestionDirectionUiState(isSending = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = QuestionDirectionUiState(),
        )

    private val _sideEffect = Channel<QuestionDirectionSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<QuestionDirectionSideEffect> = _sideEffect.receiveAsFlow()

    fun onSendClick(bodyText: String, mediaId: Long?, approvedQuestionId: Long, segmentKey: String) {
        if (isSending.value) return

        if (bodyText.isBlank() && mediaId == null) {
            _sideEffect.trySend(
                QuestionDirectionSideEffect.ShowSnackbar(UiMessage.Resource(R.string.direction_send_content_required)),
            )
            return
        }

        val submission = QuestionSubmission(
            approvedQuestionId = approvedQuestionId,
            // TODO: 방향 구획 체계가 여러 개 운영되면 실제 활성 스킴 조회로 교체
            schemeId = SCHEME_ID_TEMP,
            segmentKey = segmentKey,
            bodyText = bodyText.ifBlank { null },
            mediaIds = listOfNotNull(mediaId),
        )
        val idempotencyKey = submissionKeys.keyFor(submission)

        suspend {
            directionRepository.submitDirectionPost(
                approvedQuestionId = submission.approvedQuestionId,
                schemeId = submission.schemeId,
                segmentKey = submission.segmentKey,
                bodyText = submission.bodyText,
                mediaIds = submission.mediaIds,
                idempotencyKey = idempotencyKey,
            )
        }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isSending.value = true

                    is AppResult.Success -> {
                        submissionKeys.onConfirmed(submission)
                        _sideEffect.send(QuestionDirectionSideEffect.NavigateToComplete(segmentKey))
                        // 화면 전환(페이드)이 끝나기 전에 로딩 화면을 내리면 이전 화면이 잠깐 비쳐 깜빡이므로, 전환이 끝난 뒤에 내린다
                        delay(NAVIGATION_TRANSITION_MILLIS)
                        isSending.value = false
                    }

                    is AppResult.Error -> {
                        isSending.value = false
                        _sideEffect.send(QuestionDirectionSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val NAVIGATION_TRANSITION_MILLIS = 500L

        // OCTANT 스킴이 서버 DB에 하나만 시드돼 있어 사실상 고정값(V1 마이그레이션 기준)
        const val SCHEME_ID_TEMP = 1L
    }
}
