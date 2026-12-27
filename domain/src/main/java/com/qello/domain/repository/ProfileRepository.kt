package com.qello.domain.repository

import com.qello.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    val profile: Flow<UserProfile>

    fun refreshProfileIfStale(): Flow<Unit>

    fun updateNickname(nickname: String): Flow<Unit>

    fun updateProfileImage(mediaId: Long): Flow<Unit>

    fun resetProfileImage(): Flow<Unit>
}
