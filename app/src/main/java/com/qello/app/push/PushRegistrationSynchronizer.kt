package com.qello.app.push

import com.qello.data.di.ApplicationScope
import com.qello.domain.repository.PushDeviceRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 이 기기의 FID를 서버의 푸시 기기 목록과 맞춘다.
 * 화면이 없는 백그라운드 작업이라 실패는 사용자에게 알리지 않고 로그만 남긴다.
 */
@Singleton
class PushRegistrationSynchronizer @Inject constructor(
    private val userAccountRepository: UserAccountRepository,
    private val pushDeviceRepository: PushDeviceRepository,
    @ApplicationScope private val appScope: CoroutineScope,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        userAccountRepository.userAccount
            // 탈퇴를 요청하면 서버가 푸시 등록을 해지하므로, 철회했을 때 다시 등록한다
            .map { it.userId != null && it.withdrawal == null }
            .distinctUntilChanged()
            .filter { canRegister -> canRegister }
            .flatMapLatest { pushDeviceRepository.syncFid().asResult().logFailure("FID 동기화") }
            .catch { e -> Timber.e(e, "로그인 상태 구독 중 오류") }
            .launchIn(appScope)
    }

    fun onFidRegistered(fid: String) {
        pushDeviceRepository.onFidChanged(fid)
            .asResult()
            .logFailure("FID 등록")
            .launchIn(appScope)
    }

    private fun Flow<AppResult<Unit>>.logFailure(action: String): Flow<AppResult<Unit>> =
        onEach { result ->
            when (result) {
                AppResult.Loading, is AppResult.Success -> Unit
                is AppResult.Error -> Timber.w(result.error, "$action 실패")
            }
        }.catch { e -> Timber.e(e, "$action 중 예상하지 못한 오류") }
}
