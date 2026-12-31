package com.qello.presentation.screen.main.question.compose

import app.cash.turbine.test
import com.qello.domain.model.MediaAsset
import com.qello.domain.repository.MediaRepository
import com.qello.domain.repository.QuestionRepository
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionComposeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val mediaRepository = mockk<MediaRepository>()
    private val questionRepository = mockk<QuestionRepository> {
        coEvery { getRecommendedQuestions() } returns emptyList()
    }

    private fun TestScope.createViewModel(): QuestionComposeViewModel = QuestionComposeViewModel(
        mediaRepository = mediaRepository,
        questionRepository = questionRepository,
    ).also { viewModel ->
        viewModel.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
    }

    /** 테스트가 원하는 시점에 업로드 결과를 정할 수 있게 한다. */
    private fun stubUpload(uri: String): CompletableDeferred<MediaAsset> {
        val upload = CompletableDeferred<MediaAsset>()
        every { mediaRepository.uploadImage(uri) } returns flow { emit(upload.await()) }
        return upload
    }

    @Test
    fun `글만 작성해도 다음 단계로 갈 수 있다`() = runTest {
        val viewModel = createViewModel()
        assertFalse(viewModel.uiState.value.canProceed)

        viewModel.onContentChanged("   ")
        assertFalse(viewModel.uiState.value.canProceed)

        viewModel.onContentChanged("본문")
        assertTrue(viewModel.uiState.value.canProceed)
    }

    @Test
    fun `사진 업로드가 끝나야 다음 단계로 갈 수 있다`() = runTest {
        val upload = stubUpload(PHOTO)
        val viewModel = createViewModel()

        viewModel.onPhotoPicked(PHOTO)
        assertFalse(viewModel.uiState.value.canProceed)

        upload.complete(MediaAsset(mediaId = 1L, isReady = true))
        assertTrue(viewModel.uiState.value.canProceed)
        assertEquals(1L, viewModel.uiState.value.uploadedMediaId)
    }

    @Test
    fun `글이 있어도 사진 업로드 중에는 다음 단계로 갈 수 없다`() = runTest {
        stubUpload(PHOTO)
        val viewModel = createViewModel()
        viewModel.onContentChanged("본문")

        viewModel.onPhotoPicked(PHOTO)

        assertFalse(viewModel.uiState.value.canProceed)
    }

    @Test
    fun `업로드에 실패하면 사진을 지우고 오류를 안내한다`() = runTest {
        val upload = stubUpload(PHOTO)
        val viewModel = createViewModel()
        viewModel.onPhotoPicked(PHOTO)

        viewModel.sideEffect.test {
            upload.completeExceptionally(AppError.Network(IOException()))
            assertEquals(snackbar(R.string.error_network), awaitItem())
        }

        assertPhotoCleared(viewModel)
    }

    @Test
    fun `거절된 사진은 지우고 성공 대신 거절을 안내한다`() = runTest {
        val upload = stubUpload(PHOTO)
        val viewModel = createViewModel()
        viewModel.onPhotoPicked(PHOTO)

        viewModel.sideEffect.test {
            upload.complete(MediaAsset(mediaId = 1L, isReady = false))
            assertEquals(snackbar(R.string.question_compose_photo_rejected), awaitItem())
        }

        assertPhotoCleared(viewModel)
    }

    @Test
    fun `실패한 뒤 다시 고른 정상 사진으로 진행할 수 있다`() = runTest {
        val failed = stubUpload(PHOTO)
        val viewModel = createViewModel()
        viewModel.onPhotoPicked(PHOTO)
        failed.completeExceptionally(AppError.Network(IOException()))

        val retried = stubUpload(PHOTO)
        viewModel.onPhotoPicked(PHOTO)
        retried.complete(MediaAsset(mediaId = 2L, isReady = true))

        assertTrue(viewModel.uiState.value.canProceed)
        assertEquals(2L, viewModel.uiState.value.uploadedMediaId)
    }

    @Test
    fun `사진을 다시 고르면 이전 업로드 성공이 새 사진을 덮지 않는다`() = runTest {
        val previous = stubUpload(PHOTO)
        val latest = stubUpload(OTHER_PHOTO)
        val viewModel = createViewModel()
        viewModel.onPhotoPicked(PHOTO)
        viewModel.onPhotoPicked(OTHER_PHOTO)

        previous.complete(MediaAsset(mediaId = 1L, isReady = true))
        with(viewModel.uiState.value) {
            assertNull(uploadedMediaId)
            assertTrue(isUploadingPhoto)
            assertFalse(canProceed)
        }

        latest.complete(MediaAsset(mediaId = 2L, isReady = true))
        assertEquals(2L, viewModel.uiState.value.uploadedMediaId)
    }

    @Test
    fun `사진을 다시 고르면 이전 업로드 실패가 새 사진을 지우지 않는다`() = runTest {
        val previous = stubUpload(PHOTO)
        stubUpload(OTHER_PHOTO)
        val viewModel = createViewModel()
        viewModel.onPhotoPicked(PHOTO)
        viewModel.onPhotoPicked(OTHER_PHOTO)

        previous.completeExceptionally(AppError.Network(IOException()))

        assertEquals(OTHER_PHOTO, viewModel.uiState.value.photoUri)
        assertTrue(viewModel.uiState.value.isUploadingPhoto)
    }

    private fun assertPhotoCleared(viewModel: QuestionComposeViewModel) = with(viewModel.uiState.value) {
        assertNull(photoUri)
        assertNull(uploadedMediaId)
        assertFalse(isUploadingPhoto)
        assertFalse(canProceed)
    }

    private fun snackbar(messageRes: Int) = QuestionComposeSideEffect.ShowSnackbar(UiMessage.Resource(messageRes))

    private companion object {
        const val PHOTO = "content://photo/1"
        const val OTHER_PHOTO = "content://photo/2"
    }
}
