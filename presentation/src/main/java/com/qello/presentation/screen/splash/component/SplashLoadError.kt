package com.qello.presentation.screen.splash.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloSmallButton
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
internal fun SplashLoadError(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing16),
    ) {
        QelloText(
            text = stringResource(R.string.splash_load_error),
            style = QelloTheme.typography.caption2.copy(textAlign = TextAlign.Center),
            color = QelloTheme.colors.label.assistive,
        )

        QelloSmallButton(
            text = stringResource(R.string.splash_load_retry),
            colors = QelloTheme.buttonColors.darkButtonColors,
            onClick = onRetryClick,
        )
    }
}
