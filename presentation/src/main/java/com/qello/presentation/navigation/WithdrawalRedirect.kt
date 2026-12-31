package com.qello.presentation.navigation

import androidx.navigation3.runtime.NavKey
import com.qello.domain.model.UserAccount
import com.qello.presentation.navigation.login.LoginNavKey
import com.qello.presentation.navigation.main.MainNavKey

/**
 * 탈퇴 유예 상태와 지금 화면이 맞지 않으면 옮겨 갈 화면을 돌려준다. 옮길 필요가 없으면 null이다.
 * 스플래시와 로그인은 각자 갈 곳을 정하므로 건드리지 않는다.
 */
internal fun withdrawalRedirect(currentTopLevelKey: NavKey, account: UserAccount): NavKey? {
    val isPending = account.withdrawal != null
    return when (currentTopLevelKey) {
        AppNavKey.Splash, LoginNavKey.Login -> null
        // 계정이 삭제돼 userId가 없으면 기한 경과 안내를 읽도록 그대로 둔다
        AppNavKey.WithdrawalPending -> MainNavKey.Main.takeIf { !isPending && account.userId != null }
        else -> AppNavKey.WithdrawalPending.takeIf { isPending }
    }
}
