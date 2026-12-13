package com.qello.presentation.screen.main.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import com.qello.domain.model.NotificationTargetDecision
import com.qello.domain.permission.PermissionChecker
import com.qello.domain.repository.NotificationRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.mapper.toDestination
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.mapper.toUiModel
import com.qello.presentation.mapper.toUnavailableMessageRes
import com.qello.presentation.model.NotificationItemUiModel
import com.qello.presentation.model.UiMessage
import com.qello.presentation.screen.main.notification.permission.NotificationPermissionResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository,
    private val permissionChecker: PermissionChecker,
) : ViewModel() {
    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<NotificationSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<NotificationSideEffect> = _sideEffect.receiveAsFlow()

    private val readIds = MutableStateFlow<Set<Long>>(emptySet())

    val notifications: Flow<PagingData<NotificationItemUiModel>> =
        notificationRepository.getNotifications()
            .map { paging -> paging.map { it.toUiModel(Instant.now()) } }
            .cachedIn(viewModelScope)
            .combine(readIds) { paging, ids ->
                paging.map { item -> if (item.id in ids) item.copy(isUnread = false) else item }
            }
            .combine(_uiState.map { it.isUnreadOnly }.distinctUntilChanged()) { paging, isUnreadOnly ->
                if (isUnreadOnly) paging.filter { it.isUnread } else paging
            }

    init {
        markSeen()
        loadUnreadSignal()
        loadPushState()
    }

    fun onPermissionRecheck() {
        updatePush { it.copy(permissionGranted = permissionChecker.isNotificationEnabled()) }
        if (_uiState.value.push.isLoadFailed) loadPushState()
    }

    fun onPushToggle(checked: Boolean) {
        val push = _uiState.value.push
        if (!push.isLoaded || push.isUpdating) return

        if (checked && !push.permissionGranted) {
            _sideEffect.trySend(NotificationSideEffect.RequestNotificationPermission)
            return
        }
        updatePushEnabled(checked)
    }

    fun onPermissionResult(result: NotificationPermissionResult) {
        when (result) {
            NotificationPermissionResult.Granted -> {
                updatePush { it.copy(permissionGranted = true) }
                if (!_uiState.value.push.serverEnabled) updatePushEnabled(true)
            }

            NotificationPermissionResult.Denied -> Unit

            NotificationPermissionResult.PermanentlyDenied -> _uiState.update { it.copy(isPermissionSheetVisible = true) }
        }
    }

    fun onPermissionSheetSettingsClick() {
        _uiState.update { it.copy(isPermissionSheetVisible = false) }
        _sideEffect.trySend(NotificationSideEffect.OpenNotificationSettings)
    }

    fun onPermissionSheetDismiss() {
        _uiState.update { it.copy(isPermissionSheetVisible = false) }
    }

    fun onUnreadOnlyToggle() {
        _uiState.update { it.copy(isUnreadOnly = !it.isUnreadOnly) }
    }

    fun onDeleteAllClick() {
        _uiState.update { it.copy(isDeleteDialogVisible = true) }
    }

    fun onDeleteDialogDismiss() {
        _uiState.update { it.copy(isDeleteDialogVisible = false) }
    }

    fun onDeleteConfirm() {
        _uiState.update { it.copy(isDeleteDialogVisible = false) }
        if (_uiState.value.isDismissing) return

        notificationRepository.dismissAll()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> _uiState.update { it.copy(isDismissing = true) }

                    is AppResult.Success -> {
                        readIds.value = emptySet()
                        _uiState.update { it.copy(isDismissing = false, unreadCount = 0, isUnreadOnly = false) }
                        _sideEffect.send(NotificationSideEffect.RefreshNotifications)
                    }

                    is AppResult.Error -> {
                        _uiState.update { it.copy(isDismissing = false) }
                        _sideEffect.send(NotificationSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onNotificationClick(item: NotificationItemUiModel) {
        if (_uiState.value.isCheckingTarget) return

        if (item.isUnread && item.id !in readIds.value) markRead(item.id)

        if (!item.hasTarget) {
            item.type.toDestination()?.let { _sideEffect.trySend(NotificationSideEffect.NavigateTo(it)) }
            return
        }

        notificationRepository.checkTarget(item.id)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> _uiState.update { it.copy(isCheckingTarget = true) }

                    is AppResult.Success -> {
                        _uiState.update { it.copy(isCheckingTarget = false) }
                        handleTargetDecision(item, result.data)
                    }

                    is AppResult.Error -> {
                        _uiState.update { it.copy(isCheckingTarget = false) }
                        _sideEffect.send(NotificationSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private suspend fun handleTargetDecision(item: NotificationItemUiModel, decision: NotificationTargetDecision) {
        val event = if (decision.navigable) {
            item.type.toDestination()?.let { NotificationSideEffect.NavigateTo(it) } ?: return
        } else {
            NotificationSideEffect.ShowSnackbar(UiMessage.Resource(decision.reason.toUnavailableMessageRes()))
        }
        _sideEffect.send(event)
    }

    private fun markRead(notificationId: Long) {
        readIds.update { it + notificationId }
        _uiState.update { it.copy(unreadCount = (it.unreadCount - 1).coerceAtLeast(0)) }

        notificationRepository.markRead(notificationId)
            .asResult()
            .launchIn(viewModelScope)
    }

    private fun markSeen() {
        notificationRepository.markSeen()
            .asResult()
            .launchIn(viewModelScope)
    }

    private fun loadUnreadSignal() {
        notificationRepository.getUnreadSignal()
            .asResult()
            .onEach { result ->
                if (result is AppResult.Success) {
                    _uiState.update { it.copy(unreadCount = result.data.unreadCount) }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun loadPushState() {
        notificationRepository.getPreference()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> updatePush { it.copy(isLoadFailed = false) }

                    is AppResult.Success -> updatePush {
                        it.copy(
                            serverEnabled = result.data.pushEnabled,
                            permissionGranted = permissionChecker.isNotificationEnabled(),
                            isLoaded = true,
                        )
                    }

                    is AppResult.Error -> {
                        updatePush {
                            it.copy(permissionGranted = permissionChecker.isNotificationEnabled(), isLoadFailed = true)
                        }
                        _sideEffect.send(NotificationSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun updatePushEnabled(enabled: Boolean) {
        if (_uiState.value.push.isUpdating) return

        notificationRepository.updatePushEnabled(enabled)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> updatePush { it.copy(isUpdating = true) }

                    is AppResult.Success -> updatePush {
                        it.copy(serverEnabled = result.data.pushEnabled, isUpdating = false)
                    }

                    is AppResult.Error -> {
                        updatePush { it.copy(isUpdating = false) }
                        _sideEffect.send(NotificationSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private inline fun updatePush(transform: (NotificationPushUiState) -> NotificationPushUiState) {
        _uiState.update { it.copy(push = transform(it.push)) }
    }
}
