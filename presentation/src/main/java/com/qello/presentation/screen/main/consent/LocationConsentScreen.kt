package com.qello.presentation.screen.main.consent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloBackButton
import com.qello.presentation.designsystem.component.button.QelloLargeButton
import com.qello.presentation.designsystem.component.loading.QelloLoadingOverlay
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
fun LocationConsentRoute(
    onClose: () -> Unit,
    showSnackbar: suspend (message: String) -> Unit,
    viewModel: LocationConsentViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                LocationConsentSideEffect.Close -> onClose()
                is LocationConsentSideEffect.ShowSnackbar -> showSnackbar(resources.getString(effect.message))
            }
        }
    }

    LocationConsentScreen(
        uiState = uiState,
        onClose = onClose,
        onAgreeClick = viewModel::onAgreeClick,
    )
}

@Composable
fun LocationConsentScreen(
    uiState: LocationConsentUiState,
    onClose: () -> Unit,
    onAgreeClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QelloTheme.colors.background.normalDefault),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = QelloTheme.spacing.spacing18,
                    vertical = QelloTheme.spacing.spacing36,
                ),
        ) {
            QelloBackButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterStart))
            QelloText(
                text = stringResource(R.string.location_consent_title),
                style = QelloTheme.typography.heading2.copy(textAlign = TextAlign.Center),
                color = QelloTheme.colors.label.strong,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = QelloTheme.iconSize.size48 + QelloTheme.spacing.spacing16),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = QelloTheme.spacing.spacing20),
        ) {
            QelloText(
                text = stringResource(R.string.location_consent_description),
                style = QelloTheme.typography.body2,
                color = QelloTheme.colors.label.neutral,
            )
            Spacer(Modifier.height(QelloTheme.spacing.spacing24))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        QelloTheme.colors.background.normalStrong,
                        RoundedCornerShape(QelloTheme.radius.radius16),
                    )
                    .padding(QelloTheme.spacing.spacing20),
            ) {
                QelloText(
                    text = stringResource(R.string.app_info_terms_location),
                    style = QelloTheme.typography.body1,
                    color = QelloTheme.colors.label.strong,
                )
                Spacer(Modifier.height(QelloTheme.spacing.spacing16))
                QelloText(
                    text = stringResource(R.string.app_info_terms_placeholder),
                    style = QelloTheme.typography.body2,
                    color = QelloTheme.colors.label.neutral,
                )
            }
            Spacer(Modifier.height(QelloTheme.spacing.spacing16))
            val termsVersion = uiState.termsVersion
            if (termsVersion != null) {
                QelloText(
                    text = stringResource(R.string.location_consent_version, termsVersion),
                    style = QelloTheme.typography.caption2,
                    color = QelloTheme.colors.label.assistive,
                )
            } else if (!uiState.isLoading) {
                QelloText(
                    text = stringResource(R.string.location_consent_not_published),
                    style = QelloTheme.typography.caption2,
                    color = QelloTheme.colors.label.assistive,
                )
            }
            Spacer(Modifier.height(QelloTheme.spacing.spacing24))
        }

        val agreeText = stringResource(R.string.location_consent_agree)
        QelloLargeButton(
            text = agreeText,
            modifier = Modifier
                .padding(
                    start = QelloTheme.spacing.spacing20,
                    end = QelloTheme.spacing.spacing20,
                    top = QelloTheme.spacing.spacing16,
                    bottom = QelloTheme.spacing.spacing24,
                )
                .alpha(if (uiState.canAgree) 1f else 0.4f)
                .clearAndSetSemantics {
                    contentDescription = agreeText
                    role = Role.Button
                    if (uiState.canAgree) {
                        onClick {
                            onAgreeClick()
                            true
                        }
                    } else {
                        disabled()
                    }
                },
            onClick = { if (uiState.canAgree) onAgreeClick() },
        )
    }

    if (uiState.isLoading) {
        QelloLoadingOverlay()
    }
}
