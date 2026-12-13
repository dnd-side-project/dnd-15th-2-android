package com.qello.presentation.screen.main.notification

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.qello.domain.model.NotificationCard
import com.qello.domain.model.NotificationPreference
import com.qello.domain.model.NotificationTarget
import com.qello.domain.model.NotificationTargetDecision
import com.qello.domain.model.NotificationTargetFallback
import com.qello.domain.model.NotificationTargetKind
import com.qello.domain.model.NotificationTargetState
import com.qello.domain.model.NotificationType
import com.qello.domain.model.NotificationUnreadSignal
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.NotificationItemUiModel
import com.qello.presentation.model.UiMessage
import com.qello.presentation.screen.main.notification.permission.NotificationPermissionResult
import com.qello.presentation.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NotificationViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNotificationRepository()
    private val permissionChecker = FakePermissionChecker()

    private fun createViewModel() = NotificationViewModel(repository, permissionChecker)

    @Test
    fun `처음 열면 알림 점을 끄고 안 읽은 수와 푸시 상태를 불러온다`() = runTest {
        repository.unreadSignal = NotificationUnreadSignal(hasUnseen = true, unreadCount = 5)
        repository.preference = NotificationPreference(pushEnabled = true)
        permissionChecker.notificationEnabled = false

        val push = createViewModel().uiState.value.push

        assertEquals(1, repository.markSeenCount)
        assertTrue(push.isLoaded)
        assertTrue(push.serverEnabled)
        assertFalse(push.permissionGranted)
        assertFalse(push.isOn)
    }

    @Test
    fun `처음 열면 서버의 안 읽은 알림 수를 보여준다`() = runTest {
        repository.unreadSignal = NotificationUnreadSignal(hasUnseen = false, unreadCount = 5)

        assertEquals(5, createViewModel().uiState.value.unreadCount)
    }

    @Test
    fun `요청 중에 토글을 다시 눌러도 서버에는 한 번만 요청한다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.updatePushEnabledGate = gate
        val viewModel = createViewModel()

        viewModel.onPushToggle(false)
        viewModel.onPushToggle(false)
        assertTrue(viewModel.uiState.value.push.isUpdating)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(false), repository.updatePushEnabledCalls)
        assertFalse(viewModel.uiState.value.push.isUpdating)
        assertFalse(viewModel.uiState.value.push.serverEnabled)
    }

    @Test
    fun `권한 없이 켜려고 하면 권한 요청을 보내고 서버는 부르지 않는다`() = runTest {
        repository.preference = NotificationPreference(pushEnabled = false)
        permissionChecker.notificationEnabled = false
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onPushToggle(true)

            assertEquals(NotificationSideEffect.RequestNotificationPermission, awaitItem())
        }
        assertTrue(repository.updatePushEnabledCalls.isEmpty())
    }

    @Test
    fun `권한을 허용했는데 서버 설정이 꺼져 있으면 켜 달라고 요청한다`() = runTest {
        repository.preference = NotificationPreference(pushEnabled = false)
        permissionChecker.notificationEnabled = false
        val viewModel = createViewModel()

        viewModel.onPermissionResult(NotificationPermissionResult.Granted)

        assertEquals(listOf(true), repository.updatePushEnabledCalls)
        assertTrue(viewModel.uiState.value.push.isOn)
    }

    @Test
    fun `권한을 허용했는데 서버 설정이 이미 켜져 있으면 다시 요청하지 않는다`() = runTest {
        repository.preference = NotificationPreference(pushEnabled = true)
        permissionChecker.notificationEnabled = false
        val viewModel = createViewModel()

        viewModel.onPermissionResult(NotificationPermissionResult.Granted)

        assertTrue(repository.updatePushEnabledCalls.isEmpty())
        assertTrue(viewModel.uiState.value.push.isOn)
    }

    @Test
    fun `한 번 거부하면 아무것도 하지 않는다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onPermissionResult(NotificationPermissionResult.Denied)

        assertFalse(viewModel.uiState.value.isPermissionSheetVisible)
        assertTrue(repository.updatePushEnabledCalls.isEmpty())
    }

    @Test
    fun `영구 거부면 시트를 띄우고, 설정으로 이동을 누르면 시트를 닫고 설정을 연다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onPermissionResult(NotificationPermissionResult.PermanentlyDenied)
        assertTrue(viewModel.uiState.value.isPermissionSheetVisible)

        viewModel.sideEffect.test {
            viewModel.onPermissionSheetSettingsClick()

            assertEquals(NotificationSideEffect.OpenNotificationSettings, awaitItem())
        }
        assertFalse(viewModel.uiState.value.isPermissionSheetVisible)
    }

    @Test
    fun `설정에서 돌아오면 바뀐 권한을 다시 읽는다`() = runTest {
        permissionChecker.notificationEnabled = false
        val viewModel = createViewModel()

        permissionChecker.notificationEnabled = true
        viewModel.onPermissionRecheck()

        assertTrue(viewModel.uiState.value.push.permissionGranted)
    }

    @Test
    fun `푸시 설정을 불러오지 못했으면 화면에 돌아올 때 다시 불러온다`() = runTest {
        repository.getPreferenceError = serverError(500)
        val viewModel = createViewModel()
        assertFalse(viewModel.uiState.value.push.isLoaded)

        repository.getPreferenceError = null
        viewModel.onPermissionRecheck()

        assertEquals(2, repository.getPreferenceCount)
        assertTrue(viewModel.uiState.value.push.isLoaded)
        assertFalse(viewModel.uiState.value.push.isLoadFailed)
    }

    @Test
    fun `푸시 설정을 이미 불러왔으면 화면에 돌아와도 다시 요청하지 않는다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onPermissionRecheck()

        assertEquals(1, repository.getPreferenceCount)
    }

    @Test
    fun `푸시 설정 변경이 실패하면 원래 값을 유지하고 스낵바를 띄운다`() = runTest {
        repository.preference = NotificationPreference(pushEnabled = true)
        repository.updatePushEnabledError = serverError(500)
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onPushToggle(false)

            assertEquals(NotificationSideEffect.ShowSnackbar(UiMessage.Resource(R.string.error_request_failed)), awaitItem())
        }
        assertTrue(viewModel.uiState.value.push.serverEnabled)
        assertFalse(viewModel.uiState.value.push.isUpdating)
    }

    @Test
    fun `전체 삭제에 성공하면 안 읽은 수와 필터를 초기화하고 목록을 새로고침한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onUnreadOnlyToggle()
        viewModel.onDeleteAllClick()
        assertTrue(viewModel.uiState.value.isDeleteDialogVisible)

        viewModel.sideEffect.test {
            viewModel.onDeleteConfirm()

            assertEquals(NotificationSideEffect.RefreshNotifications, awaitItem())
        }
        val state = viewModel.uiState.value
        assertEquals(0, state.unreadCount)
        assertFalse(state.isUnreadOnly)
        assertFalse(state.isDeleteDialogVisible)
        assertFalse(state.isDismissing)
    }

    @Test
    fun `전체 삭제가 실패하면 스낵바를 띄우고 상태는 그대로 둔다`() = runTest {
        repository.dismissAllError = serverError(500)
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onDeleteConfirm()

            assertEquals(NotificationSideEffect.ShowSnackbar(UiMessage.Resource(R.string.error_request_failed)), awaitItem())
        }
        assertEquals(3, viewModel.uiState.value.unreadCount)
    }

    @Test
    fun `가리키는 글이 없는 안 읽은 알림을 누르면 읽음 처리하고 바로 이동한다`() = runTest {
        repository.cards = listOf(card(id = 7L, type = NotificationType.REPORT_RESOLVED))
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onNotificationClick(item(id = 7L, type = NotificationType.REPORT_RESOLVED, hasTarget = false))

            assertEquals(NotificationSideEffect.NavigateTo(NotificationDestination.ReportHistory), awaitItem())
        }
        assertEquals(listOf(7L), repository.markReadCalls)
        assertTrue(repository.checkTargetCalls.isEmpty())
        assertEquals(2, viewModel.uiState.value.unreadCount)
    }

    @Test
    fun `읽음 처리 요청이 실패해도 화면은 되돌리지 않고 알리지도 않는다`() = runTest {
        repository.cards = listOf(card(id = 7L, type = NotificationType.REPORT_RESOLVED))
        repository.markReadError = serverError(409)
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onNotificationClick(item(id = 7L, type = NotificationType.REPORT_RESOLVED, hasTarget = false))

            assertEquals(NotificationSideEffect.NavigateTo(NotificationDestination.ReportHistory), awaitItem())
            expectNoEvents()
        }
        assertEquals(2, viewModel.uiState.value.unreadCount)
    }

    @Test
    fun `이미 읽은 알림을 누르면 읽음 요청을 보내지 않는다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onNotificationClick(
            item(id = 7L, type = NotificationType.REPORT_RESOLVED, isUnread = false, hasTarget = false),
        )

        assertTrue(repository.markReadCalls.isEmpty())
        assertEquals(3, viewModel.uiState.value.unreadCount)
    }

    @Test
    fun `갈 수 있는 글이면 알림 종류에 맞는 화면으로 보낸다`() = runTest {
        repository.cards = listOf(card(id = 1L, type = NotificationType.DIRECTION_POST_RECEIVED))
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onNotificationClick(item(id = 1L, type = NotificationType.DIRECTION_POST_RECEIVED, hasTarget = true))

            assertEquals(NotificationSideEffect.NavigateTo(NotificationDestination.ReceivedQuestionList), awaitItem())
        }
        assertEquals(listOf(1L), repository.checkTargetCalls)
        assertFalse(viewModel.uiState.value.isCheckingTarget)
    }

    @Test
    fun `갈 수 없는 글이면 대체 목적지가 있어도 이동하지 않고 이유만 알린다`() = runTest {
        repository.cards = listOf(card(id = 1L, type = NotificationType.ANSWER_RECEIVED))
        repository.targetDecision = NotificationTargetDecision(
            navigable = false,
            reason = NotificationTargetState.GONE,
            target = NotificationTarget(kind = NotificationTargetKind.ANSWER, id = 3L, state = NotificationTargetState.GONE),
            fallback = NotificationTargetFallback.FEED_HOME,
        )
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onNotificationClick(item(id = 1L, type = NotificationType.ANSWER_RECEIVED, hasTarget = true))

            assertEquals(NotificationSideEffect.ShowSnackbar(UiMessage.Resource(R.string.notification_unavailable_gone)), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `추천 질문 알림은 질문 작성 화면으로 보낸다`() = runTest {
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onNotificationClick(
                item(id = 9L, type = NotificationType.QUESTION_RECOMMENDED, isUnread = false, hasTarget = false),
            )

            assertEquals(NotificationSideEffect.NavigateTo(NotificationDestination.QuestionCompose), awaitItem())
        }
    }

    @Test
    fun `목록에 읽음 처리와 안 읽은 알림만 보기가 반영된다`() = runTest {
        repository.cards = listOf(
            card(id = 1L, type = NotificationType.REPORT_RESOLVED, isUnread = true),
            card(id = 2L, type = NotificationType.REPORT_RESOLVED, isUnread = false),
            card(id = 3L, type = NotificationType.REPORT_RESOLVED, isUnread = true),
        )
        val viewModel = createViewModel()

        viewModel.onUnreadOnlyToggle()
        assertEquals(listOf(1L, 3L), viewModel.notifications.asSnapshot().map { it.id })

        viewModel.onNotificationClick(item(id = 1L, type = NotificationType.REPORT_RESOLVED, hasTarget = false))
        assertEquals(listOf(3L), viewModel.notifications.asSnapshot().map { it.id })

        viewModel.onUnreadOnlyToggle()
        val all = viewModel.notifications.asSnapshot()
        assertEquals(listOf(1L, 2L, 3L), all.map { it.id })
        assertFalse(all.first { it.id == 1L }.isUnread)
    }

    private fun card(
        id: Long,
        type: NotificationType,
        isUnread: Boolean = true,
    ) = NotificationCard(
        id = id,
        type = type,
        createdAt = "2026-11-29T00:00:00Z",
        isUnread = isUnread,
        target = NotificationTarget(kind = NotificationTargetKind.NONE, id = null, state = null),
        expiresAt = null,
    )

    private fun item(
        id: Long,
        type: NotificationType,
        isUnread: Boolean = true,
        hasTarget: Boolean,
    ) = NotificationItemUiModel(
        id = id,
        type = type,
        titleRes = 0,
        descriptionRes = 0,
        timeAgo = "",
        isUnread = isUnread,
        hasTarget = hasTarget,
    )

    private fun serverError(status: Int) = AppError.Server(
        status = status,
        code = null,
        field = null,
        reason = null,
        message = null,
    )
}
