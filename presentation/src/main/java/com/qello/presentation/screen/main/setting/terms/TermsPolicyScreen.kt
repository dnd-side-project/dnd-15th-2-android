package com.qello.presentation.screen.main.setting.terms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.domain.model.Terms
import com.qello.presentation.R
import com.qello.presentation.common.openUriOrLog
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.mapper.toDateLabel
import com.qello.presentation.mapper.toTitleRes
import com.qello.presentation.screen.main.setting.component.SettingCard
import com.qello.presentation.screen.main.setting.component.SettingDivider
import com.qello.presentation.screen.main.setting.component.SettingLinkRow
import com.qello.presentation.screen.main.setting.component.SettingSubScreenHeader
import com.qello.presentation.screen.terms.TermsUiState
import com.qello.presentation.screen.terms.component.TermsLoadError

@Composable
fun TermsPolicyScreen(
    onBack: () -> Unit,
    viewModel: TermsPolicyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QelloTheme.colors.background.normalStrong),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SettingSubScreenHeader(
            title = stringResource(R.string.terms_policy_title),
            onBack = onBack,
        )

        QelloSpacer(QelloTheme.spacing.spacing36)

        when (val state = uiState) {
            TermsUiState.Loading -> CircularProgressIndicator(color = QelloTheme.colors.label.assistive)

            is TermsUiState.Success -> TermsList(terms = state.terms)

            TermsUiState.Error -> TermsLoadError(onRetry = viewModel::onRetryClick)
        }
    }
}

@Composable
private fun TermsList(terms: List<Terms>) {
    val uriHandler = LocalUriHandler.current

    SettingCard(modifier = Modifier.padding(horizontal = QelloTheme.spacing.spacing20)) {
        terms.forEachIndexed { index, item ->
            if (index > 0) SettingDivider()

            SettingLinkRow(
                label = stringResource(item.type.toTitleRes()),
                caption = stringResource(R.string.terms_effective_date, item.effectiveDate.toDateLabel()),
                onClick = item.url?.let { url -> { uriHandler.openUriOrLog(url) } },
            )
        }
    }
}
