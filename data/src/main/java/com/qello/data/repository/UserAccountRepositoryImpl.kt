package com.qello.data.repository

import com.qello.data.device.DeviceSettingsProvider
import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.mapper.toRequest
import com.qello.data.remote.datasource.AuthDataSource
import com.qello.data.remote.model.auth.RegisterDeviceRequest
import com.qello.domain.model.TermsAgreement
import com.qello.domain.model.UserAccount
import com.qello.domain.repository.UserAccountRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject

class UserAccountRepositoryImpl @Inject constructor(
    private val userPreferencesDataSource: UserPreferencesDataSource,
    private val authDataSource: AuthDataSource,
    private val deviceSettingsProvider: DeviceSettingsProvider,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : UserAccountRepository {

    override val userAccount: Flow<UserAccount> = userPreferencesDataSource.userAccount

    override fun createAccount(
        nickname: String,
        agreements: List<TermsAgreement>,
        ageOver14Confirmed: Boolean,
    ): Flow<Unit> = flow {
        val installationId = userPreferencesDataSource.getOrCreateInstallationId()
        val deviceSettings = deviceSettingsProvider.get()
        val response = authDataSource.registerDevice(
            RegisterDeviceRequest(
                installationId = installationId,
                nickname = nickname,
                platform = "ANDROID",
                timezone = deviceSettings.timezone,
                countryCode = deviceSettings.countryCode,
                locale = deviceSettings.locale,
                agreements = agreements.map { it.toRequest() },
                ageOver14Confirmed = ageOver14Confirmed,
            ),
        )

        withContext(NonCancellable) {
            userPreferencesDataSource.saveAccount(
                userId = response.userId.toString(),
                nickname = nickname,
                deviceSecret = response.deviceSecret,
            )
        }
        emit(Unit)
    }.flowOn(ioDispatcher)

    override fun isRegistered(): Flow<Boolean> = flow {
        emit(userPreferencesDataSource.getDeviceCredential() != null)
    }.flowOn(ioDispatcher)

    override fun clearAccount(): Flow<Unit> = flow {
        userPreferencesDataSource.clearAccount()
        emit(Unit)
    }.flowOn(ioDispatcher)

    // 요청이 서버에 닿은 뒤 화면을 떠나도 서버와 앱의 상태가 어긋나지 않게 끝까지 처리한다
    override fun requestWithdrawal(): Flow<Unit> = flow {
        withContext(NonCancellable) {
            val withdrawal = authDataSource.requestWithdrawal()
            userPreferencesDataSource.saveWithdrawal(withdrawal.scheduledDeletionAt)
        }
        emit(Unit)
    }.flowOn(ioDispatcher)

    override fun cancelWithdrawal(): Flow<Unit> = flow {
        withContext(NonCancellable) {
            authDataSource.cancelWithdrawal()
            userPreferencesDataSource.clearWithdrawal()
        }
        emit(Unit)
    }.flowOn(ioDispatcher)
}
