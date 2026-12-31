package com.qello.presentation.screen.main.question.compose

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.RecommendedQuestion
import com.qello.domain.repository.MediaRepository
import com.qello.domain.repository.QuestionRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.R
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.model.UiMessage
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
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class QuestionComposeViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val questionRepository: QuestionRepository,
) : ViewModel() {
    private val questions = MutableStateFlow(emptyList<RecommendedQuestion>())
    private val isLoadingQuestions = MutableStateFlow(false)
    private val photoUri = MutableStateFlow<String?>(null)
    private val content = MutableStateFlow("")
    private val isUploadingPhoto = MutableStateFlow(false)
    private val uploadedMediaId = MutableStateFlow<Long?>(null)

    private var uploadJob: Job? = null

    private val questionList = combine(questions, isLoadingQuestions) { questions, isLoading -> questions to isLoading }

    val uiState: StateFlow<QuestionComposeUiState> = combine(
        questionList,
        photoUri,
        content,
        isUploadingPhoto,
        uploadedMediaId,
    ) { (questions, isLoadingQuestions), photoUri, content, isUploadingPhoto, uploadedMediaId ->
        QuestionComposeUiState(
            questions = questions,
            isLoadingQuestions = isLoadingQuestions,
            photoUri = photoUri,
            content = content,
            isUploadingPhoto = isUploadingPhoto,
            uploadedMediaId = uploadedMediaId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = QuestionComposeUiState(),
    )

    private val _sideEffect = Channel<QuestionComposeSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<QuestionComposeSideEffect> = _sideEffect.receiveAsFlow()

    init {
        loadQuestions()
    }

    private fun loadQuestions() {
        suspend { questionRepository.getRecommendedQuestions() }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoadingQuestions.value = true

                    is AppResult.Success -> {
                        isLoadingQuestions.value = false
                        questions.value = result.data
                    }

                    is AppResult.Error -> {
                        isLoadingQuestions.value = false
                        _sideEffect.send(QuestionComposeSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onContentChanged(text: String) {
        content.value = text
    }

    fun onPhotoPicked(uri: String) {
        // 이전 사진의 응답이 늦게 도착해 새 사진의 상태를 덮지 않게 한다
        uploadJob?.cancel()
        uploadedMediaId.value = null
        photoUri.value = uri

        uploadJob = mediaRepository.uploadImage(uri)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isUploadingPhoto.value = true

                    is AppResult.Success -> {
                        val mediaAsset = result.data
                        if (mediaAsset.isReady) {
                            isUploadingPhoto.value = false
                            uploadedMediaId.value = mediaAsset.mediaId
                            Timber.d("이미지 업로드 완료, mediaId=${mediaAsset.mediaId}")
                            _sideEffect.send(
                                QuestionComposeSideEffect.ShowSnackbar(UiMessage.Resource(R.string.question_compose_photo_upload_success)),
                            )
                        } else {
                            Timber.w("질문 사진이 거절됨(REJECTED), mediaId=${mediaAsset.mediaId}")
                            discardPhoto(UiMessage.Resource(R.string.question_compose_photo_rejected))
                        }
                    }

                    is AppResult.Error -> discardPhoto(result.error.toUiMessage())
                }
            }
            .launchIn(viewModelScope)
    }

    /** 첨부할 수 없는 사진을 화면에서 지우고 이유를 안내한다. */
    private suspend fun discardPhoto(message: UiMessage) {
        photoUri.value = null
        uploadedMediaId.value = null
        isUploadingPhoto.value = false
        _sideEffect.send(QuestionComposeSideEffect.ShowSnackbar(message))
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
