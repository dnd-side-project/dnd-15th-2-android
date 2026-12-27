package com.qello.presentation.screen.main.setting.oss

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.domain.model.OpenSourceLibrary
import com.qello.presentation.R
import com.qello.presentation.common.openUriOrLog
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.screen.main.setting.component.SettingDivider
import com.qello.presentation.screen.main.setting.component.SettingLinkRow
import com.qello.presentation.screen.main.setting.component.SettingSubScreenHeader

@Composable
fun OpenSourceLicensesScreen(
    onBack: () -> Unit,
    viewModel: OpenSourceLicensesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    OpenSourceLicensesContent(
        uiState = uiState,
        onBack = onBack,
    )
}

@Composable
private fun OpenSourceLicensesContent(
    uiState: OpenSourceLicensesUiState,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QelloTheme.colors.background.normalStrong),
    ) {
        SettingSubScreenHeader(
            title = stringResource(R.string.open_source_licenses_title),
            onBack = onBack,
        )

        QelloSpacer(QelloTheme.spacing.spacing16)

        when (uiState) {
            OpenSourceLicensesUiState.Loading -> CenteredBox {
                CircularProgressIndicator(color = QelloTheme.colors.label.assistive)
            }

            is OpenSourceLicensesUiState.Success -> LibraryList(libraries = uiState.libraries)

            OpenSourceLicensesUiState.Error -> CenteredBox {
                QelloText(
                    text = stringResource(R.string.open_source_licenses_error),
                    style = QelloTheme.typography.caption2,
                    color = QelloTheme.colors.label.assistive,
                )
            }
        }
    }
}

@Composable
private fun LibraryList(libraries: List<OpenSourceLibrary>) {
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = QelloTheme.spacing.spacing24),
    ) {
        itemsIndexed(
            items = libraries,
            key = { _, library -> library.id },
        ) { index, library ->
            if (index > 0) SettingDivider()

            SettingLinkRow(
                label = library.name,
                caption = library.licenseName,
                onClick = library.url?.let { url -> { uriHandler.openUriOrLog(url) } },
            )
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
