package com.qello.domain.repository

import com.qello.domain.model.TermsAgreement
import com.qello.domain.model.UserAccount
import kotlinx.coroutines.flow.Flow

interface UserAccountRepository {
    val userAccount: Flow<UserAccount>

    fun createAccount(
        nickname: String,
        agreements: List<TermsAgreement>,
        ageOver14Confirmed: Boolean,
    ): Flow<Unit>

    fun isRegistered(): Flow<Boolean>

    fun clearAccount(): Flow<Unit>

    /** 탈퇴를 요청한다. 성공하면 [userAccount]에 유예 상태가 담긴다. 철회에 필요한 기기 정보는 지우지 않는다. */
    fun requestWithdrawal(): Flow<Unit>

    /** 탈퇴를 철회한다. 성공하면 [userAccount]에서 유예 상태가 사라진다. */
    fun cancelWithdrawal(): Flow<Unit>
}
