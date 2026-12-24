package com.qello.presentation.screen.login.nickname

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.TermsAgreement
import com.qello.domain.repository.MediaRepository
import com.qello.domain.repository.ProfileRepository
import com.qello.domain.repository.TermsRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.domain.validation.NicknameValidator
import com.qello.presentation.mapper.isNicknameError
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.model.AgreementItem
import com.qello.presentation.model.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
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
import javax.inject.Inject

@HiltViewModel
class NicknameViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val userAccountRepository: UserAccountRepository,
    private val mediaRepository: MediaRepository,
    private val profileRepository: ProfileRepository,
    private val termsRepository: TermsRepository,
) : ViewModel(){
    private val nickname = savedStateHandle.getStateFlow(KEY_NICKNAME, "")

    private val profileImageUri = MutableStateFlow<String?>(null)

    private val nicknameError = MutableStateFlow<UiMessage?>(null)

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
            nicknameError.value = error.toUiMessage()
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
        val agreedItems = termsSheet.value.agreedItems
        if (!termsSheet.value.isAllAgreed || isSubmitting.value) return

        termsSheet.update { it.copy(isVisible = false) }

        termsRepository.getAgreements()
            .asResult()
            .onEach { result ->
                when (result) {
                    is AppResult.Loading -> isSubmitting.value = true

                    is AppResult.Success -> signUp(
                        trimmedNickname = nickname.value.trim(),
                        agreements = result.data,
                        ageOver14Confirmed = AgreementItem.AGE_OVER_14 in agreedItems,
                    )

                    is AppResult.Error -> {
                        isSubmitting.value = false
                        _sideEffect.send(NicknameSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun signUp(
        trimmedNickname: String,
        agreements: List<TermsAgreement>,
        ageOver14Confirmed: Boolean,
    ) {
        viewModelScope.launch {
            isSubmitting.value = true

            val isRegistered = try {
                userAccountRepository.createAccount(trimmedNickname, agreements, ageOver14Confirmed)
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
        if (error.isNicknameError()) {
            nicknameError.value = error.toUiMessage()
        } else {
            _sideEffect.send(NicknameSideEffect.ShowSnackbar(error.toUiMessage()))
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
