package com.qello.presentation.navigation

import com.qello.domain.model.UserAccount
import com.qello.domain.model.Withdrawal
import com.qello.presentation.navigation.login.LoginNavKey
import com.qello.presentation.navigation.main.MainNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WithdrawalRedirectTest {
    private val active = UserAccount(installationId = "installation", userId = "1", nickname = "켈로")
    private val pending = active.copy(withdrawal = Withdrawal("2027-01-30T00:00:00Z"))
    private val deleted = UserAccount(installationId = null, userId = null, nickname = null)

    @Test
    fun `유예 상태가 되면 어느 탭에 있든 유예 화면으로 보낸다`() {
        listOf(MainNavKey.Main, MainNavKey.ReceivedQuestionList, MainNavKey.SentQuestionList).forEach { key ->
            assertEquals(AppNavKey.WithdrawalPending, withdrawalRedirect(key, pending))
        }
    }

    @Test
    fun `철회하면 유예 화면에서 메인으로 보낸다`() {
        assertEquals(MainNavKey.Main, withdrawalRedirect(AppNavKey.WithdrawalPending, active))
    }

    @Test
    fun `계정이 삭제되면 안내를 읽도록 유예 화면에 둔다`() {
        assertNull(withdrawalRedirect(AppNavKey.WithdrawalPending, deleted))
    }

    @Test
    fun `스플래시와 로그인에서는 옮기지 않는다`() {
        assertNull(withdrawalRedirect(AppNavKey.Splash, pending))
        assertNull(withdrawalRedirect(LoginNavKey.Login, pending))
    }

    @Test
    fun `이미 맞는 화면이면 옮기지 않는다`() {
        assertNull(withdrawalRedirect(AppNavKey.WithdrawalPending, pending))
        assertNull(withdrawalRedirect(MainNavKey.Main, active))
    }
}
