package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.mapper.toDomain
import com.qello.data.mapper.toInstantOrNull
import com.qello.data.remote.datasource.ProfileDataSource
import com.qello.data.remote.model.profile.UpdateNicknameRequest
import com.qello.data.remote.model.profile.UpdateProfileImageRequest
import com.qello.domain.model.UserProfile
import com.qello.domain.repository.ProfileRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import java.time.Instant
import javax.inject.Inject

class ProfileRepositoryImpl @Inject constructor(
    private val profileDataSource: ProfileDataSource,
    private val userPreferencesDataSource: UserPreferencesDataSource,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : ProfileRepository {
    private val cachedProfile = MutableStateFlow<UserProfile?>(null)

    override val profile: Flow<UserProfile> = cachedProfile.filterNotNull()

    override fun refreshProfileIfStale(): Flow<Unit> = flow {
        val current = cachedProfile.value
        if (current == null || current.isImageExpired()) {
            cachedProfile.value = profileDataSource.getMyProfile().toDomain()
        }
        emit(Unit)
    }.flowOn(ioDispatcher)

    override fun updateNickname(nickname: String): Flow<Unit> = flow {
        val updatedNickname = profileDataSource.updateNickname(UpdateNicknameRequest(nickname)).nickname

        cachedProfile.update { it?.copy(nickname = updatedNickname) }
        userPreferencesDataSource.updateNickname(updatedNickname)
        emit(Unit)
    }.flowOn(ioDispatcher)

    override fun updateProfileImage(mediaId: Long): Flow<Unit> = flow {
        cachedProfile.value = profileDataSource.updateProfileImage(UpdateProfileImageRequest(mediaId)).toDomain()
        emit(Unit)
    }.flowOn(ioDispatcher)

    override fun resetProfileImage(): Flow<Unit> = flow {
        cachedProfile.value = profileDataSource.deleteProfileImage().toDomain()
        emit(Unit)
    }.flowOn(ioDispatcher)

    private fun UserProfile.isImageExpired(): Boolean =
        profileImageExpiresAt.toInstantOrNull()
            ?.isBefore(Instant.now().plusSeconds(EXPIRY_MARGIN_SECONDS))
            ?: true

    private companion object {
        // 만료 직전에 받은 주소로 이미지를 그리다 실패하지 않도록 여유를 둔다
        const val EXPIRY_MARGIN_SECONDS = 60L
    }
}
