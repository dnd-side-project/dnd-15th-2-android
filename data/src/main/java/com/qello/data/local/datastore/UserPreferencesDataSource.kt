package com.qello.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.qello.data.di.UserPreferences
import com.qello.domain.model.DeviceCredential
import com.qello.domain.model.UserAccount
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

    suspend fun saveAccessToken(accessToken: String) {
        editPreferences { preferences -> preferences[Keys.ACCESS_TOKEN] = accessToken }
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

    suspend fun clearAccount() {
        editPreferences { preferences ->
            preferences.remove(Keys.INSTALLATION_ID)
            preferences.remove(Keys.USER_ID)
            preferences.remove(Keys.NICKNAME)
            preferences.remove(Keys.DEVICE_SECRET)
            preferences.remove(Keys.ACCESS_TOKEN)
            preferences.remove(Keys.REGISTERED_FID)
        }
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
        val FID = stringPreferencesKey("fid")
        val REGISTERED_FID = stringPreferencesKey("registeredFid")
        val HIDDEN_NOTICE_IDS = stringSetPreferencesKey("hiddenNoticeIds")
    }
}
