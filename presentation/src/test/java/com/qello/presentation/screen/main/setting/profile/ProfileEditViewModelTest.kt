package com.qello.presentation.screen.main.setting.profile

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.qello.domain.model.MediaAsset
import com.qello.domain.model.UserProfile
import com.qello.domain.repository.MediaRepository
import com.qello.domain.repository.ProfileRepository
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage
import com.qello.presentation.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileEditViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profileRepository = FakeProfileRepository()
    private val mediaRepository = FakeMediaRepository()

    private fun TestScope.createViewModel() =
        ProfileEditViewModel(SavedStateHandle(), profileRepository, mediaRepository).also { viewModel ->
            viewModel.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        }

    @Test
    fun `사진 교체에 실패하면 기존 사진을 유지하고 오류를 안내한다`() = runTest {
        profileRepository.updateImageError = AppError.Network(IOException())
        val viewModel = createViewModel()
        viewModel.onProfileImagePicked(PICKED_URI)

        viewModel.sideEffect.test {
            viewModel.onSaveClick()
            assertEquals(snackbar(R.string.error_network), awaitItem())
        }

        assertEquals(OLD_IMAGE_URL, profileRepository.profile.value.profileImageUrl)
        assertEquals(PICKED_URI, viewModel.uiState.value.pickedImageUri)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `교체 실패 후 재시도하면 사진을 다시 올리지 않고 적용한다`() = runTest {
        profileRepository.updateImageError = AppError.Network(IOException())
        val viewModel = createViewModel()
        viewModel.onProfileImagePicked(PICKED_URI)
        viewModel.onSaveClick()

        profileRepository.updateImageError = null
        viewModel.onSaveClick()

        assertEquals(1, mediaRepository.uploadCount)
        assertEquals(imageUrl(MEDIA_ID), viewModel.uiState.value.currentImageUrl)
        assertNull(viewModel.uiState.value.pickedImageUri)
    }

    @Test
    fun `사진을 교체할 때 기존 사진 삭제를 요청하지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onProfileImagePicked(PICKED_URI)

        viewModel.sideEffect.test {
            viewModel.onSaveClick()
            assertEquals(snackbar(R.string.profile_edit_success), awaitItem())
        }

        assertEquals(0, profileRepository.resetCount)
        assertEquals(imageUrl(MEDIA_ID), viewModel.uiState.value.currentImageUrl)
    }

    private fun snackbar(messageRes: Int) =
        ProfileEditSideEffect.ShowSnackbar(UiMessage.Resource(messageRes))

    /** 서버처럼 삭제하면 기본 이미지로, 교체에 성공하면 새 이미지로 바뀐다. */
    private class FakeProfileRepository : ProfileRepository {
        override val profile = MutableStateFlow(
            UserProfile(
                userId = 1L,
                nickname = "켈로",
                profileImageUrl = OLD_IMAGE_URL,
                profileImageExpiresAt = "2026-12-31T12:00:00Z",
                usesDefaultProfileImage = false,
            ),
        )
        var updateImageError: AppError? = null
        var resetCount = 0

        override fun refreshProfileIfStale(): Flow<Unit> = flow { emit(Unit) }

        override fun updateNickname(nickname: String): Flow<Unit> = flow {
            profile.value = profile.value.copy(nickname = nickname)
            emit(Unit)
        }

        override fun updateProfileImage(mediaId: Long): Flow<Unit> = flow {
            updateImageError?.let { throw it }
            profile.value = profile.value.copy(profileImageUrl = imageUrl(mediaId), usesDefaultProfileImage = false)
            emit(Unit)
        }

        override fun resetProfileImage(): Flow<Unit> = flow {
            resetCount++
            profile.value = profile.value.copy(profileImageUrl = DEFAULT_IMAGE_URL, usesDefaultProfileImage = true)
            emit(Unit)
        }
    }

    private class FakeMediaRepository : MediaRepository {
        var uploadCount = 0

        override fun uploadImage(imageUri: String): Flow<MediaAsset> = flow {
            uploadCount++
            emit(MediaAsset(mediaId = MEDIA_ID, isReady = true))
        }
    }

    private companion object {
        const val MEDIA_ID = 7L
        const val PICKED_URI = "content://photo/new"
        const val OLD_IMAGE_URL = "https://image.test/old"
        const val DEFAULT_IMAGE_URL = "https://image.test/default"

        fun imageUrl(mediaId: Long) = "https://image.test/$mediaId"
    }
}
