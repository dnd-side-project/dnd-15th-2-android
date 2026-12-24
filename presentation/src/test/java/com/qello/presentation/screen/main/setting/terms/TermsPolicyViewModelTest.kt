package com.qello.presentation.screen.main.setting.terms

import com.qello.domain.result.AppError
import com.qello.presentation.screen.terms.FakeTermsRepository
import com.qello.presentation.screen.terms.TermsUiState
import com.qello.presentation.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class TermsPolicyViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeTermsRepository()

    @Test
    fun `조회에 실패하면 에러를 보여주고 다시 시도하면 약관을 보여준다`() {
        repository.error = AppError.Network(IOException())
        val viewModel = TermsPolicyViewModel(repository)
        assertEquals(TermsUiState.Error, viewModel.uiState.value)

        repository.error = null
        viewModel.onRetryClick()

        assertEquals(TermsUiState.Success(repository.terms), viewModel.uiState.value)
    }
}
