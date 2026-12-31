package com.qello.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppNavKey : NavKey {
    @Serializable
    data object Splash : AppNavKey

    /** 탈퇴 유예 중. 다른 기능은 서버가 막으므로 철회만 할 수 있는 이 화면에 머문다. */
    @Serializable
    data object WithdrawalPending : AppNavKey
}
