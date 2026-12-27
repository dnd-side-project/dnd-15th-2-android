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

    suspend fun isRegistered(): Boolean

    suspend fun clearAccount()
}
