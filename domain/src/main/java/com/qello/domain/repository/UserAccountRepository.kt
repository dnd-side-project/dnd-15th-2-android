package com.qello.domain.repository

import com.qello.domain.model.TermsAgreement
import com.qello.domain.model.UserAccount
import kotlinx.coroutines.flow.Flow

interface UserAccountRepository {
    val userAccount: Flow<UserAccount>

    suspend fun createAccount(
        nickname: String,
        agreements: List<TermsAgreement>,
        ageOver14Confirmed: Boolean,
    )

    suspend fun isRegistered(): Boolean

    suspend fun clearAccount()
}
