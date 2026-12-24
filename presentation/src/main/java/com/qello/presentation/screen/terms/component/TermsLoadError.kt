package com.qello.presentation.screen.terms.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloSmallButton
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
fun TermsLoadError(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing16),
    ) {
        QelloText(
            text = stringResource(R.string.terms_load_error),
            style = QelloTheme.typography.caption2,
            color = QelloTheme.colors.label.assistive,
        )

        QelloSmallButton(
            text = stringResource(R.string.terms_load_retry),
            colors = QelloTheme.buttonColors.darkButtonColors,
            onClick = onRetry,
        )
    }
}
