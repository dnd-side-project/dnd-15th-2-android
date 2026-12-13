package com.qello.presentation.screen.login.nickname

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.MediaRepository
import com.qello.domain.repository.ProfileRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.domain.validation.NicknameError
import com.qello.domain.validation.NicknameValidator
import com.qello.presentation.mapper.toMessageRes
import com.qello.presentation.model.AgreementItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class NicknameViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val userAccountRepository: UserAccountRepository,
    private val mediaRepository: MediaRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel(){
    private val nickname = savedStateHandle.getStateFlow(KEY_NICKNAME, "")

    private val profileImageUri = MutableStateFlow<String?>(null)

    private val nicknameError = MutableStateFlow<NicknameError?>(null)

    private val isSubmitting = MutableStateFlow(false)

    private val termsSheet = MutableStateFlow(TermsSheetState())

    val uiState: StateFlow<NicknameUiState> = combine(
        nickname,
        profileImageUri,
        nicknameError,
        isSubmitting,
        termsSheet,
    ) { nickname, profileImageUri, nicknameError, isSubmitting, termsSheet ->
        NicknameUiState(
            nickname = nickname,
            profileImageUri = profileImageUri,
            nicknameError = nicknameError,
            isSubmitting = isSubmitting,
            isTermsSheetVisible = termsSheet.isVisible,
            agreedItems = termsSheet.agreedItems,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = NicknameUiState(),
    )

    private val _sideEffect = Channel<NicknameSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<NicknameSideEffect> = _sideEffect.receiveAsFlow()

    fun onNicknameChanged(nickname: String) {
        savedStateHandle[KEY_NICKNAME] = nickname
        nicknameError.value = null
    }

    fun onProfileImagePicked(uri: String) {
        profileImageUri.value = uri
    }

    fun onSignUpClick() {
        val trimmedNickname = nickname.value.trim()

        NicknameValidator.validate(trimmedNickname)?.let { error ->
            nicknameError.value = error
            return
        }

        termsSheet.update { it.copy(isVisible = true) }
    }

    fun onAgreementToggle(item: AgreementItem) {
        termsSheet.update { sheet ->
            val agreedItems = if (item in sheet.agreedItems) sheet.agreedItems - item else sheet.agreedItems + item
            sheet.copy(agreedItems = agreedItems)
        }
    }

    fun onAgreementToggleAll() {
        termsSheet.update { sheet ->
            sheet.copy(agreedItems = if (sheet.isAllAgreed) emptySet() else AgreementItem.entries.toSet())
        }
    }

    /** 시트만 닫고 체크는 남겨 둔다. */
    fun onTermsSheetDismiss() {
        termsSheet.update { it.copy(isVisible = false) }
    }

    fun onAgreeAndSignUpClick() {
        if (!termsSheet.value.isAllAgreed || isSubmitting.value) return

        termsSheet.update { it.copy(isVisible = false) }
        signUp(nickname.value.trim())
    }

    private fun signUp(trimmedNickname: String) {
        viewModelScope.launch {
            isSubmitting.value = true

            val isRegistered = try {
                userAccountRepository.createAccount(trimmedNickname)
                true
            } catch (error: AppError) {
                handleSignUpError(error)
                false
            }

            if (isRegistered) {
                profileImageUri.value?.let { imageUri -> registerProfileImage(imageUri) }
                isSubmitting.value = false
                _sideEffect.send(NicknameSideEffect.NavigateToWelcome(trimmedNickname))
            } else {
                isSubmitting.value = false
            }
        }
    }

    private suspend fun registerProfileImage(imageUri: String) {
        try {
            val mediaAsset = mediaRepository.uploadImage(imageUri)

            if (!mediaAsset.isReady) {
                Timber.w("가입 후 프로필 사진이 거절됨(REJECTED), mediaId=${mediaAsset.mediaId}")
                return
            }

            profileRepository.updateProfileImage(mediaAsset.mediaId)
        } catch (error: AppError) {
            Timber.w(error, "가입 후 프로필 사진 등록 실패")
        }
    }

    private suspend fun handleSignUpError(error: AppError) {
        val fieldError = error.toNicknameError()
        if (fieldError != null) {
            nicknameError.value = fieldError
        } else {
            _sideEffect.send(NicknameSideEffect.ShowSnackbar(error.toMessageRes()))
        }
    }

    private fun AppError.toNicknameError(): NicknameError? {
        if (this !is AppError.Server) return null
        return when (status) {
            409 -> NicknameError.DUPLICATED
            400 -> NicknameError.INAPPROPRIATE
            else -> null
        }
    }

    private data class TermsSheetState(
        val isVisible: Boolean = false,
        val agreedItems: Set<AgreementItem> = emptySet(),
    ) {
        val isAllAgreed: Boolean get() = agreedItems.containsAll(AgreementItem.entries)
    }

    private companion object {
        const val KEY_NICKNAME = "nickname"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
