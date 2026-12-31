package com.qello.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.qello.data.di.UserPreferences
import com.qello.domain.model.AppVersion
import com.qello.domain.model.DeviceCredential
import com.qello.domain.model.UserAccount
import com.qello.domain.model.VersionPolicy
import com.qello.domain.model.Withdrawal
import com.qello.domain.result.AppError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

class UserPreferencesDataSource @Inject constructor(
    @UserPreferences private val dataStore: DataStore<Preferences>,
) {
    val userAccount: Flow<UserAccount> = dataStore.data
        .catch { e -> throw if (e is IOException) AppError.Local(e) else e }
        .map { preferences ->
            UserAccount(
                installationId = preferences[Keys.INSTALLATION_ID],
                userId = preferences[Keys.USER_ID],
                nickname = preferences[Keys.NICKNAME],
                withdrawal = if (preferences[Keys.WITHDRAWAL_PENDING] == true) {
                    Withdrawal(scheduledDeletionAt = preferences[Keys.SCHEDULED_DELETION_AT])
                } else {
                    null
                },
            )
        }

    suspend fun getOrCreateInstallationId(): String {
        val preferences = editPreferences { preferences ->
            if (preferences[Keys.INSTALLATION_ID].isNullOrBlank()) {
                preferences[Keys.INSTALLATION_ID] = createInstallationId()
            }
        }
        return checkNotNull(preferences[Keys.INSTALLATION_ID])
    }

    suspend fun saveAccount(
        nickname: String,
        userId: String,
        deviceSecret: String,
    ) {
        editPreferences { preferences ->
            preferences[Keys.USER_ID] = userId
            preferences[Keys.NICKNAME] = nickname
            preferences[Keys.DEVICE_SECRET] = deviceSecret
        }
    }

    suspend fun updateNickname(nickname: String) {
        editPreferences { preferences -> preferences[Keys.NICKNAME] = nickname }
    }

    suspend fun getDeviceCredential(): DeviceCredential? {
        val preferences = readPreferences()
        val installationId = preferences[Keys.INSTALLATION_ID] ?: return null
        val deviceSecret = preferences[Keys.DEVICE_SECRET] ?: return null
        return DeviceCredential(installationId, deviceSecret)
    }

    suspend fun getAccessToken(): String? = readPreferences()[Keys.ACCESS_TOKEN]

    /**
     * 재발급한 토큰과 함께 받은 계정 상태를 저장한다.
     * 재발급 응답에는 삭제 예정 시각이 없으므로, 유예 중이면 저장해 둔 시각을 그대로 둔다.
     */
    suspend fun saveReissuedToken(accessToken: String, isWithdrawalPending: Boolean) {
        editPreferences { preferences ->
            preferences[Keys.ACCESS_TOKEN] = accessToken
            if (isWithdrawalPending) {
                preferences[Keys.WITHDRAWAL_PENDING] = true
            } else {
                preferences.removeWithdrawal()
            }
        }
    }

    suspend fun saveWithdrawal(scheduledDeletionAt: String?) {
        editPreferences { preferences ->
            preferences.removeWithdrawal()
            preferences[Keys.WITHDRAWAL_PENDING] = true
            scheduledDeletionAt?.let { preferences[Keys.SCHEDULED_DELETION_AT] = it }
        }
    }

    suspend fun clearWithdrawal() {
        editPreferences { preferences -> preferences.removeWithdrawal() }
    }

    suspend fun getFid(): String? = readPreferences()[Keys.FID]

    /** Firebase가 준 최신 FID. 계정이 아니라 기기의 값이라 [clearAccount]에서 지우지 않는다. */
    suspend fun saveFid(fid: String) {
        editPreferences { preferences -> preferences[Keys.FID] = fid }
    }

    suspend fun getRegisteredFid(): String? = readPreferences()[Keys.REGISTERED_FID]

    /** 서버에 푸시 기기로 등록을 마친 FID. */
    suspend fun saveRegisteredFid(fid: String) {
        editPreferences { preferences -> preferences[Keys.REGISTERED_FID] = fid }
    }

    suspend fun clearRegisteredFid() {
        editPreferences { preferences -> preferences.remove(Keys.REGISTERED_FID) }
    }

    suspend fun getHiddenNoticeIds(): Set<Long> =
        readPreferences()[Keys.HIDDEN_NOTICE_IDS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    /** [다시 보지 않기]를 누른 공지. 계정이 아니라 기기의 값이라 [clearAccount]에서 지우지 않는다. */
    suspend fun addHiddenNoticeId(noticeId: Long) {
        editPreferences { preferences ->
            preferences[Keys.HIDDEN_NOTICE_IDS] = preferences[Keys.HIDDEN_NOTICE_IDS].orEmpty() + noticeId.toString()
        }
    }

    suspend fun getVersionPolicy(): VersionPolicy? {
        val preferences = readPreferences()
        return VersionPolicy(
            minimumSupported = preferences[Keys.MINIMUM_SUPPORTED_VERSION]?.let(AppVersion::parseOrNull) ?: return null,
            latest = preferences[Keys.LATEST_VERSION]?.let(AppVersion::parseOrNull) ?: return null,
            storeUrl = preferences[Keys.STORE_URL] ?: return null,
        )
    }

    /** 마지막으로 받은 버전 정책. 계정이 아니라 앱의 값이라 [clearAccount]에서 지우지 않는다. */
    suspend fun saveVersionPolicy(policy: VersionPolicy) {
        editPreferences { preferences ->
            preferences[Keys.MINIMUM_SUPPORTED_VERSION] = policy.minimumSupported.toString()
            preferences[Keys.LATEST_VERSION] = policy.latest.toString()
            preferences[Keys.STORE_URL] = policy.storeUrl
        }
    }

    suspend fun clearVersionPolicy() {
        editPreferences { preferences ->
            preferences.remove(Keys.MINIMUM_SUPPORTED_VERSION)
            preferences.remove(Keys.LATEST_VERSION)
            preferences.remove(Keys.STORE_URL)
        }
    }

    suspend fun clearAccount() {
        editPreferences { preferences ->
            preferences.remove(Keys.INSTALLATION_ID)
            preferences.remove(Keys.USER_ID)
            preferences.remove(Keys.NICKNAME)
            preferences.remove(Keys.DEVICE_SECRET)
            preferences.remove(Keys.ACCESS_TOKEN)
            preferences.remove(Keys.REGISTERED_FID)
            preferences.removeWithdrawal()
        }
    }

    private fun MutablePreferences.removeWithdrawal() {
        remove(Keys.WITHDRAWAL_PENDING)
        remove(Keys.SCHEDULED_DELETION_AT)
    }

    private suspend fun readPreferences(): Preferences = try {
        dataStore.data.first()
    } catch (e: IOException) {
        throw AppError.Local(e)
    }

    private suspend fun editPreferences(transform: suspend (MutablePreferences) -> Unit): Preferences = try {
        dataStore.edit(transform)
    } catch (e: IOException) {
        throw AppError.Local(e)
    }

    private fun createInstallationId(): String =
        UUID.randomUUID().toString().replace("-", "")

    private object Keys {
        val INSTALLATION_ID = stringPreferencesKey("installationId")
        val USER_ID = stringPreferencesKey("userId")
        val NICKNAME = stringPreferencesKey("nickname")
        val DEVICE_SECRET = stringPreferencesKey("deviceSecret")
        val ACCESS_TOKEN = stringPreferencesKey("accessToken")
        val WITHDRAWAL_PENDING = booleanPreferencesKey("withdrawalPending")
        val SCHEDULED_DELETION_AT = stringPreferencesKey("scheduledDeletionAt")
        val FID = stringPreferencesKey("fid")
        val REGISTERED_FID = stringPreferencesKey("registeredFid")
        val HIDDEN_NOTICE_IDS = stringSetPreferencesKey("hiddenNoticeIds")
        val MINIMUM_SUPPORTED_VERSION = stringPreferencesKey("minimumSupportedVersion")
        val LATEST_VERSION = stringPreferencesKey("latestVersion")
        val STORE_URL = stringPreferencesKey("storeUrl")
    }
}
