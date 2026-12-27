package com.qello.presentation.screen.main.setting.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.UserProfile
import com.qello.domain.repository.MediaRepository
import com.qello.domain.repository.ProfileRepository
import com.qello.domain.result.AppError
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.domain.validation.NicknameValidator
import com.qello.presentation.R
import com.qello.presentation.mapper.isNicknameError
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.model.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ProfileEditViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val profileRepository: ProfileRepository,
    private val mediaRepository: MediaRepository,
) : ViewModel() {
    private val nicknameInput = savedStateHandle.getStateFlow<String?>(KEY_NICKNAME, null)

    private val pickedImageUri = MutableStateFlow<String?>(null)

    private val nicknameError = MutableStateFlow<UiMessage?>(null)

    private val isLoading = MutableStateFlow(false)

    private var uploadedMediaId: Long? = null

    val uiState: StateFlow<ProfileEditUiState> = combine(
        profileRepository.profile
            .map<UserProfile, UserProfile?> { it }
            .onStart { emit(null) },
        nicknameInput,
        pickedImageUri,
        nicknameError,
        isLoading,
    ) { profile, nicknameInput, pickedImageUri, nicknameError, isLoading ->
        ProfileEditUiState(
            isProfileLoaded = profile != null,
            currentNickname = profile?.nickname.orEmpty(),
            currentImageUrl = profile?.profileImageUrl,
            nicknameInput = nicknameInput ?: profile?.nickname.orEmpty(),
            pickedImageUri = pickedImageUri,
            nicknameError = nicknameError,
            isLoading = isLoading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ProfileEditUiState(),
    )

    private val _sideEffect = Channel<ProfileEditSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<ProfileEditSideEffect> = _sideEffect.receiveAsFlow()

    init {
        loadProfile()
    }

    fun onNicknameChanged(nickname: String) {
        savedStateHandle[KEY_NICKNAME] = nickname
        nicknameError.value = null
    }

    fun onProfileImagePicked(uri: String) {
        pickedImageUri.value = uri
        uploadedMediaId = null
    }

    fun onSaveClick() {
        val state = uiState.value
        if (!state.canSave) return

        val newNickname = state.nicknameInput.trim().takeIf { state.isNicknameChanged }
        newNickname?.let { nickname ->
            NicknameValidator.validate(nickname)?.let { error ->
                nicknameError.value = error.toUiMessage()
                return
            }
        }

        saveNickname(nickname = newNickname, imageUri = state.pickedImageUri)
    }

    private fun loadProfile() {
        profileRepository.refreshProfileIfStale()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoading.value = true

                    is AppResult.Success -> isLoading.value = false

                    is AppResult.Error -> {
                        isLoading.value = false
                        _sideEffect.send(ProfileEditSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun saveNickname(nickname: String?, imageUri: String?) {
        if (nickname == null) {
            saveImage(imageUri)
            return
        }

        profileRepository.updateNickname(nickname)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoading.value = true

                    is AppResult.Success -> {
                        savedStateHandle[KEY_NICKNAME] = null
                        saveImage(imageUri)
                    }

                    is AppResult.Error -> {
                        isLoading.value = false
                        handleNicknameError(result.error)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    /** 이미 올려 둔 사진이 있으면 다시 올리지 않고 바로 프로필에 반영한다. */
    private fun saveImage(imageUri: String?) {
        if (imageUri == null) {
            finishSave()
            return
        }

        uploadedMediaId?.let { mediaId ->
            applyImage(mediaId)
            return
        }

        mediaRepository.uploadImage(imageUri)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoading.value = true

                    is AppResult.Success -> {
                        val mediaAsset = result.data
                        if (mediaAsset.isReady) {
                            uploadedMediaId = mediaAsset.mediaId
                            applyImage(mediaAsset.mediaId)
                        } else {
                            isLoading.value = false
                            _sideEffect.send(ProfileEditSideEffect.ShowSnackbar(UiMessage.Resource(R.string.profile_edit_image_rejected)))
                        }
                    }

                    is AppResult.Error -> showSaveError(result.error)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun applyImage(mediaId: Long) {
        profileRepository.resetProfileImage()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoading.value = true
                    is AppResult.Success -> updateImage(mediaId)
                    is AppResult.Error -> showSaveError(result.error)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun updateImage(mediaId: Long) {
        profileRepository.updateProfileImage(mediaId)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        pickedImageUri.value = null
                        uploadedMediaId = null
                        finishSave()
                    }

                    is AppResult.Error -> showSaveError(result.error)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun finishSave() {
        isLoading.value = false
        _sideEffect.trySend(ProfileEditSideEffect.ShowSnackbar(UiMessage.Resource(R.string.profile_edit_success)))
    }

    private suspend fun showSaveError(error: AppError) {
        isLoading.value = false
        _sideEffect.send(ProfileEditSideEffect.ShowSnackbar(error.toUiMessage()))
    }

    private suspend fun handleNicknameError(error: AppError) {
        if (error.isNicknameError()) {
            nicknameError.value = error.toUiMessage()
        } else {
            _sideEffect.send(ProfileEditSideEffect.ShowSnackbar(error.toUiMessage()))
        }
    }

    private companion object {
        const val KEY_NICKNAME = "nickname"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
