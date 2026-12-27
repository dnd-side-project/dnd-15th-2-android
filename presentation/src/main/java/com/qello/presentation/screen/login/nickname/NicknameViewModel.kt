package com.qello.presentation.screen.login.nickname

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.TermsAgreement
import com.qello.domain.model.TermsType
import com.qello.domain.repository.MediaRepository
import com.qello.domain.repository.ProfileRepository
import com.qello.domain.repository.TermsRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.domain.validation.NicknameValidator
import com.qello.presentation.mapper.isNicknameError
import com.qello.presentation.mapper.isTermsVersionMismatch
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.model.AgreementItem
import com.qello.presentation.model.UiMessage
import com.qello.presentation.screen.terms.TermsUiState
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
            terms = termsSheet.terms ?: TermsUiState.Loading,
            agreedItems = termsSheet.agreedItems,
            isTermsUpdated = termsSheet.isTermsUpdated,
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

        openTermsSheet()
    }

    fun onTermsRetryClick() = loadTerms()

    private fun openTermsSheet() {
        termsSheet.update { it.copy(isVisible = true) }
        loadTerms()
    }

    /** 약관을 조회한다. 전에 보여준 약관과 달라졌으면 체크를 해제해 바뀐 약관에 다시 동의받는다. 조회 중이면 다시 시작하지 않는다. */
    private fun loadTerms() {
        if (termsSheet.value.terms == TermsUiState.Loading) return
        termsRepository.getCurrentTerms()
            .asResult()
            .onEach { result ->
                termsSheet.update { sheet ->
                    when (result) {
                        AppResult.Loading -> sheet.copy(terms = TermsUiState.Loading)

                        is AppResult.Success -> {
                            val terms = result.data
                            // 하나라도 시행 중이 아니면 서버가 가입을 받지 않는다.
                            if (terms.map { it.type }.containsAll(TermsType.entries)) {
                                val agreements = terms.map { TermsAgreement(it.type, it.version) }
                                sheet.copy(
                                    terms = TermsUiState.Success(terms),
                                    agreements = agreements,
                                    agreedItems = if (agreements == sheet.agreements) sheet.agreedItems else emptySet(),
                                )
                            } else {
                                sheet.copy(terms = TermsUiState.Error)
                            }
                        }

                        is AppResult.Error -> sheet.copy(terms = TermsUiState.Error)
                    }
                }
            }
            .launchIn(viewModelScope)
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
        val sheet = termsSheet.value
        if (!sheet.canSubmit || isSubmitting.value) return

        termsSheet.update { it.copy(isVisible = false, isTermsUpdated = false) }
        signUp(
            trimmedNickname = nickname.value.trim(),
            agreements = sheet.agreements,
            ageOver14Confirmed = AgreementItem.AGE_OVER_14 in sheet.agreedItems,
        )
    }

    private fun signUp(
        trimmedNickname: String,
        agreements: List<TermsAgreement>,
        ageOver14Confirmed: Boolean,
    ) {
        userAccountRepository.createAccount(trimmedNickname, agreements, ageOver14Confirmed)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isSubmitting.value = true

                    is AppResult.Success -> {
                        val imageUri = profileImageUri.value
                        if (imageUri != null) {
                            uploadProfileImage(imageUri, trimmedNickname)
                        } else {
                            finishSignUp(trimmedNickname)
                        }
                    }

                    is AppResult.Error -> {
                        isSubmitting.value = false
                        handleSignUpError(result.error)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    /** 가입 후 프로필 사진을 올린다. 실패해도 가입은 끝난 상태라 로그만 남기고 넘어간다. */
    private fun uploadProfileImage(imageUri: String, trimmedNickname: String) {
        mediaRepository.uploadImage(imageUri)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        val mediaAsset = result.data
                        if (mediaAsset.isReady) {
                            updateProfileImage(mediaAsset.mediaId, trimmedNickname)
                        } else {
                            Timber.w("가입 후 프로필 사진이 거절됨(REJECTED), mediaId=${mediaAsset.mediaId}")
                            finishSignUp(trimmedNickname)
                        }
                    }

                    is AppResult.Error -> {
                        Timber.w(result.error, "가입 후 프로필 사진 업로드 실패")
                        finishSignUp(trimmedNickname)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun updateProfileImage(mediaId: Long, trimmedNickname: String) {
        profileRepository.updateProfileImage(mediaId)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> finishSignUp(trimmedNickname)

                    is AppResult.Error -> {
                        Timber.w(result.error, "가입 후 프로필 사진 등록 실패")
                        finishSignUp(trimmedNickname)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private suspend fun finishSignUp(trimmedNickname: String) {
        isSubmitting.value = false
        _sideEffect.send(NicknameSideEffect.NavigateToWelcome(trimmedNickname))
    }

    private suspend fun handleSignUpError(error: AppError) {
        if (error.isNicknameError()) {
            nicknameError.value = error.toUiMessage()
        } else if (error.isTermsVersionMismatch()) {
            termsSheet.update { it.copy(agreedItems = emptySet(), isTermsUpdated = true) }
            openTermsSheet()
        } else {
            _sideEffect.send(NicknameSideEffect.ShowSnackbar(error.toUiMessage()))
        }
    }

    private data class TermsSheetState(
        val isVisible: Boolean = false,
        /** 아직 한 번도 조회하지 않았으면 null이다. */
        val terms: TermsUiState? = null,
        /** 마지막으로 화면에 보여준 약관의 버전. 가입 요청에 그대로 보낸다. */
        val agreements: List<TermsAgreement> = emptyList(),
        val agreedItems: Set<AgreementItem> = emptySet(),
        val isTermsUpdated: Boolean = false,
    ) {
        val isAllAgreed: Boolean get() = agreedItems.containsAll(AgreementItem.entries)

        val canSubmit: Boolean get() = isAllAgreed && terms is TermsUiState.Success
    }

    private companion object {
        const val KEY_NICKNAME = "nickname"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
