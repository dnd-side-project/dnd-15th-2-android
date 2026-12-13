package com.qello.presentation.screen.terms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.domain.model.TermsType
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloBackButton
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloColorPalette
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.model.TermsDetailUiModel
import com.qello.presentation.model.TermsSectionUiModel

@Composable
fun TermsDetailScreen(
    type: TermsType,
    onBack: () -> Unit,
    viewModel: TermsDetailViewModel = hiltViewModel<TermsDetailViewModel, TermsDetailViewModel.Factory>(
        creationCallback = { factory -> factory.create(type) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TermsDetailContent(
        uiState = uiState,
        onBack = onBack,
    )
}

@Composable
private fun TermsDetailContent(
    uiState: TermsDetailUiState,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QelloTheme.colors.background.normalStrong)
            .padding(top = QelloTheme.spacing.spacing36),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(QelloTheme.iconSize.size48)
                .padding(start = QelloTheme.spacing.spacing18),
        ) {
            QelloBackButton(onClick = onBack)
        }

        when (uiState) {
            TermsDetailUiState.Loading -> Unit

            is TermsDetailUiState.Success -> TermsDocumentBody(terms = uiState.terms)

            TermsDetailUiState.Error -> TermsErrorMessage()
        }
    }
}

@Composable
private fun TermsDocumentBody(terms: TermsDetailUiModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = QelloTheme.spacing.spacing20,
                end = QelloTheme.spacing.spacing20,
                top = QelloTheme.spacing.spacing16,
                bottom = QelloTheme.spacing.spacing24,
            ),
    ) {
        QelloText(
            text = stringResource(terms.titleRes),
            style = QelloTheme.typography.heading1,
            color = QelloTheme.colors.label.strong,
        )

        QelloSpacer(QelloTheme.spacing.spacing12)

        EffectiveDateChip(dateLabel = terms.effectiveDateLabel)

        QelloSpacer(QelloTheme.spacing.spacing24)

        HorizontalDivider(
            thickness = QelloTheme.borderWidth.border1,
            color = QelloTheme.colors.line.normal,
        )

        QelloSpacer(QelloTheme.spacing.spacing24)

        Column(verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing20)) {
            terms.sections.forEach { section ->
                TermsSectionItem(section = section)
            }
        }
    }
}

@Composable
private fun EffectiveDateChip(dateLabel: String) {
    val shape = RoundedCornerShape(QelloTheme.radius.radiusFull)

    QelloText(
        text = stringResource(R.string.terms_effective_date, dateLabel),
        style = QelloTheme.typography.caption3,
        color = QelloTheme.colors.label.neutral,
        modifier = Modifier
            .background(QelloColorPalette.Navy20, shape)
            .border(QelloTheme.borderWidth.border1, QelloTheme.colors.line.normal, shape)
            .padding(
                horizontal = QelloTheme.spacing.spacing12,
                vertical = QelloTheme.spacing.spacing4,
            ),
    )
}

@Composable
private fun TermsSectionItem(section: TermsSectionUiModel) {
    Column {
        section.title?.let { title ->
            QelloText(
                text = title,
                style = QelloTheme.typography.body1,
                color = QelloTheme.colors.label.strong,
            )

            QelloSpacer(QelloTheme.spacing.spacing8)
        }

        QelloText(
            text = section.body,
            style = QelloTheme.typography.body2,
            color = QelloTheme.colors.label.neutral,
        )
    }
}

@Composable
private fun TermsErrorMessage() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = QelloTheme.spacing.spacing20),
        contentAlignment = Alignment.Center,
    ) {
        QelloText(
            text = stringResource(R.string.terms_detail_error),
            style = QelloTheme.typography.caption2.copy(textAlign = TextAlign.Center),
            color = QelloTheme.colors.label.assistive,
        )
    }
}
