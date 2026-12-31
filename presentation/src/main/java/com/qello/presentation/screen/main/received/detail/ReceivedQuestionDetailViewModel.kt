package com.qello.presentation.screen.main.received.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.Answer
import com.qello.domain.model.InboxCard
import com.qello.domain.model.InboxDetail
import com.qello.domain.model.ReportReason
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.InboxRepository
import com.qello.domain.repository.MediaRepository
import com.qello.domain.result.AppError
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.domain.validation.AnswerBody
import com.qello.presentation.R
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.mapper.toUiModel
import com.qello.presentation.model.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ReceivedQuestionDetailViewModel @Inject constructor(
    private val inboxRepository: InboxRepository,
    private val directionRepository: DirectionRepository,
    private val mediaRepository: MediaRepository,
) : ViewModel() {
    private val uiStateFlow = MutableStateFlow(ReceivedQuestionDetailUiState())
    val uiState: StateFlow<ReceivedQuestionDetailUiState> = uiStateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ReceivedQuestionDetailUiState(),
    )

    private val _sideEffect = Channel<ReceivedQuestionDetailSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<ReceivedQuestionDetailSideEffect> = _sideEffect.receiveAsFlow()

    private var loadedPostRecipientId: Long? = null
    private var detail: InboxDetail? = null
    private var answers: List<Answer> = emptyList()

    private var unconfirmedSubmission: AnswerSubmission? = null

    private var photoUploadJob: Job? = null

    private var isScreenResumed = false
    private var remainingPublicationChecks = 0
    private var publicationCheckJob: Job? = null

    fun load(postRecipientId: Long) {
        if (loadedPostRecipientId == postRecipientId) return
        loadedPostRecipientId = postRecipientId

        suspend { inboxRepository.getInboxDetail(postRecipientId) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> uiStateFlow.value = uiStateFlow.value.copy(isLoading = true)

                    is AppResult.Success -> {
                        detail = result.data
                        answers = emptyList()
                        // 조회 중에 접수된 답변의 검토 중 표시는 유지한다
                        uiStateFlow.value = uiStateFlow.value.copy(
                            card = result.data.card.toUiModel(),
                            answers = emptyList(),
                            isLoading = false,
                        )
                        loadAnswers(result.data.card.postId)
                    }

                    is AppResult.Error -> {
                        uiStateFlow.value = uiStateFlow.value.copy(isLoading = false)
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun loadAnswers(postId: Long) {
        suspend { directionRepository.getAnswers(postId) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> setAnswers(result.data)

                    is AppResult.Error -> {
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onAnswerSubmit(bodyText: String) {
        val body = AnswerBody.normalize(bodyText)
        if (body.isEmpty() || AnswerBody.length(body) > AnswerBody.MAX_LENGTH) return
        if (!uiStateFlow.value.canWriteAnswer) return
        val photo = uiStateFlow.value.answerPhoto
        if (photo?.isUploading == true) return
        val postRecipientId = loadedPostRecipientId ?: return

        // 접수됐지만 응답만 받지 못했을 수 있다. 같은 글과 사진은 같은 키로 보내야 서버가 기존 결과를 돌려준다
        val submission = unconfirmedSubmission?.takeIf { it.body == body && it.photo == photo }
            ?: AnswerSubmission(body = body, photo = photo, idempotencyKey = UUID.randomUUID().toString())
        unconfirmedSubmission = submission
        uiStateFlow.value = uiStateFlow.value.copy(isSubmittingAnswer = true)

        suspend {
            inboxRepository.submitAnswer(
                postRecipientId = postRecipientId,
                bodyText = submission.body,
                mediaIds = listOfNotNull(submission.photo?.mediaId),
                idempotencyKey = submission.idempotencyKey,
            )
        }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        unconfirmedSubmission = null
                        onAnswerAccepted(answerId = result.data, submission = submission)
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.AnswerSubmitted)
                    }

                    is AppResult.Error -> {
                        uiStateFlow.value = uiStateFlow.value.copy(isSubmittingAnswer = false)
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun onAnswerAccepted(answerId: Long, submission: AnswerSubmission) {
        uiStateFlow.value = uiStateFlow.value.copy(
            pendingAnswer = PendingAnswerUiModel(
                answerId = answerId,
                bodyText = submission.body,
                photoUri = submission.photo?.uri,
            ),
            answerPhoto = null,
            isSubmittingAnswer = false,
        )
        remainingPublicationChecks = MAX_PUBLICATION_CHECKS
        checkPublicationWhileResumed()
    }

    fun onAnswerPhotoPicked(uri: String) {
        if (!uiStateFlow.value.canWriteAnswer) return

        // 이전 사진의 응답이 늦게 도착해 새 사진의 상태를 덮지 않게 한다
        photoUploadJob?.cancel()
        setAnswerPhoto(AnswerPhotoUiModel(uri))

        photoUploadJob = mediaRepository.uploadImage(uri)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        if (result.data.isReady) {
                            setAnswerPhoto(AnswerPhotoUiModel(uri, result.data.mediaId))
                        } else {
                            discardAnswerPhoto(UiMessage.Resource(R.string.question_compose_photo_rejected))
                        }
                    }

                    is AppResult.Error -> discardAnswerPhoto(result.error.toUiMessage())
                }
            }
            .launchIn(viewModelScope)
    }

    fun onAnswerPhotoRemoved() {
        if (!uiStateFlow.value.canWriteAnswer) return

        photoUploadJob?.cancel()
        setAnswerPhoto(null)
    }

    /** 첨부할 수 없는 사진을 화면에서 지우고 이유를 안내한다. */
    private suspend fun discardAnswerPhoto(message: UiMessage) {
        setAnswerPhoto(null)
        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(message))
    }

    private fun setAnswerPhoto(photo: AnswerPhotoUiModel?) {
        uiStateFlow.value = uiStateFlow.value.copy(answerPhoto = photo)
    }

    fun onScreenResumed() {
        isScreenResumed = true
        checkPublicationWhileResumed()
    }

    fun onScreenPaused() {
        isScreenResumed = false
        publicationCheckJob?.cancel()
    }

    /** 접수는 공개가 아니므로, 화면이 보이는 동안 정해진 횟수만 공개 여부를 확인한다. */
    private fun checkPublicationWhileResumed() {
        val pendingAnswer = uiStateFlow.value.pendingAnswer ?: return
        if (!isScreenResumed || pendingAnswer.isDelayed) return

        publicationCheckJob?.cancel()
        publicationCheckJob = viewModelScope.launch {
            while (remainingPublicationChecks > 0) {
                delay(PUBLICATION_CHECK_INTERVAL_MILLIS)
                remainingPublicationChecks--
                val isPublished = try {
                    applyIfPublished(pendingAnswer.answerId)
                } catch (e: AppError) {
                    // 자동 확인은 다음 차례에 다시 시도하므로 알리지 않는다
                    false
                }
                if (isPublished) return@launch
            }
            setPendingAnswerDelayed(true)
        }
    }

    fun onPendingAnswerRefresh() {
        val pendingAnswer = uiStateFlow.value.pendingAnswer ?: return
        if (!pendingAnswer.isDelayed) return

        setPendingAnswerDelayed(false)
        publicationCheckJob?.cancel()
        publicationCheckJob = viewModelScope.launch {
            try {
                if (!applyIfPublished(pendingAnswer.answerId)) setPendingAnswerDelayed(true)
            } catch (e: AppError) {
                setPendingAnswerDelayed(true)
                _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(e.toUiMessage()))
            }
        }
    }

    /** 내 답변이 공개됐으면 목록과 답변 수를 함께 반영한다. 한쪽만 조회되면 아무것도 바꾸지 않는다. */
    private suspend fun applyIfPublished(answerId: Long): Boolean {
        val card = detail?.card ?: return false
        val latestAnswers = directionRepository.getAnswers(card.postId)
        if (latestAnswers.none { it.answerId == answerId }) return false
        val latestCard = inboxRepository.getInboxDetail(card.postRecipientId).card

        uiStateFlow.value = uiStateFlow.value.copy(pendingAnswer = null)
        setAnswers(latestAnswers)
        // 응답을 기다리는 공감을 덮지 않도록 답변과 관련된 값만 바꾼다
        updateCard { it.copy(status = latestCard.status, answerCount = latestCard.answerCount) }
        return true
    }

    private fun setPendingAnswerDelayed(isDelayed: Boolean) {
        uiStateFlow.value = uiStateFlow.value.copy(
            pendingAnswer = uiStateFlow.value.pendingAnswer?.copy(isDelayed = isDelayed),
        )
    }

    fun onPostHideSubmit() {
        val postRecipientId = loadedPostRecipientId ?: return

        suspend { inboxRepository.skipInboxItem(postRecipientId) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> _sideEffect.send(ReceivedQuestionDetailSideEffect.PostHidden)

                    is AppResult.Error -> {
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onPostHideUndo() {
        val postRecipientId = loadedPostRecipientId ?: return

        suspend { inboxRepository.undoSkipInboxItem(postRecipientId) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> _sideEffect.send(ReceivedQuestionDetailSideEffect.HideUndone)

                    is AppResult.Error -> {
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onPostReportSubmit(reasonCode: ReportReason) {
        val postId = detail?.card?.postId ?: return
        val detail = if (reasonCode == ReportReason.OTHER) "기타" else null

        suspend { directionRepository.reportPost(postId, reasonCode, detail) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> _sideEffect.send(ReceivedQuestionDetailSideEffect.ReportSubmitted)

                    is AppResult.Error -> {
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onAnswerReportSubmit(answerId: Long, reasonCode: ReportReason) {
        val detail = if (reasonCode == ReportReason.OTHER) "기타" else null

        suspend { directionRepository.reportAnswer(answerId, reasonCode, detail) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> _sideEffect.send(ReceivedQuestionDetailSideEffect.ReportSubmitted)

                    is AppResult.Error -> {
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onReactionToggle() {
        val card = detail?.card ?: return
        val wasReacted = card.reactedByMe
        val postId = card.postId

        // 응답을 기다리지 않고 먼저 바꿔서 보여주고, 실패하면 원래 상태로 되돌린다
        updateCard { it.copy(reactedByMe = !wasReacted, reactionCount = card.reactionCount + if (wasReacted) -1 else 1) }

        suspend {
            if (wasReacted) directionRepository.cancelPostReaction(postId) else directionRepository.reactToPost(postId)
        }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        updateCard { it.copy(reactedByMe = result.data.reacted, reactionCount = result.data.reactionCount) }
                    }

                    is AppResult.Error -> {
                        updateCard { it.copy(reactedByMe = wasReacted, reactionCount = card.reactionCount) }
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun updateCard(transform: (InboxCard) -> InboxCard) {
        val detail = detail ?: return
        val card = transform(detail.card)
        this.detail = detail.copy(card = card)
        uiStateFlow.value = uiStateFlow.value.copy(card = card.toUiModel())
    }

    fun onAnswerReactionToggle(answerId: Long) {
        val answer = answers.firstOrNull { it.answerId == answerId } ?: return
        val wasReacted = answer.reactedByMe

        // 응답을 기다리지 않고 먼저 바꿔서 보여주고, 실패하면 원래 상태로 되돌린다
        updateAnswer(answer.copy(reactedByMe = !wasReacted, reactionCount = answer.reactionCount + if (wasReacted) -1 else 1))

        suspend {
            if (wasReacted) directionRepository.cancelAnswerReaction(answerId) else directionRepository.reactToAnswer(answerId)
        }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        updateAnswer(answer.copy(reactedByMe = result.data.reacted, reactionCount = result.data.reactionCount))
                    }

                    is AppResult.Error -> {
                        updateAnswer(answer)
                        _sideEffect.send(ReceivedQuestionDetailSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun updateAnswer(answer: Answer) {
        setAnswers(answers.map { if (it.answerId == answer.answerId) answer else it })
    }

    private fun setAnswers(answers: List<Answer>) {
        this.answers = answers
        uiStateFlow.value = uiStateFlow.value.copy(answers = answers.map { it.toUiModel() })
    }

    /** 접수를 확인하지 못한 전송. */
    private data class AnswerSubmission(
        val body: String,
        val photo: AnswerPhotoUiModel?,
        val idempotencyKey: String,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /** 3초 간격으로 10번, 약 30초 동안 확인한다. */
        const val PUBLICATION_CHECK_INTERVAL_MILLIS = 3_000L
        const val MAX_PUBLICATION_CHECKS = 10
    }
}
