package com.qello.presentation.screen.main.setting.terms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.qello.domain.model.TermsType
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloBackButton
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.mapper.toTitleRes
import com.qello.presentation.screen.main.setting.component.SettingCard
import com.qello.presentation.screen.main.setting.component.SettingDivider
import com.qello.presentation.screen.main.setting.component.SettingMenuRow

@Composable
fun TermsPolicyScreen(
    onBack: () -> Unit,
    onTermsClick: (TermsType) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QelloTheme.colors.background.normalStrong),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = QelloTheme.spacing.spacing20,
                    end = QelloTheme.spacing.spacing20,
                    top = QelloTheme.spacing.spacing36,
                    bottom = QelloTheme.spacing.spacing24,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(QelloTheme.iconSize.size48),
                contentAlignment = Alignment.Center,
            ) {
                QelloText(
                    text = stringResource(R.string.terms_policy_title),
                    style = QelloTheme.typography.heading2,
                    color = QelloTheme.colors.label.strong,
                )
            }

            QelloSpacer(QelloTheme.spacing.spacing36)

            SettingCard {
                TermsType.entries.forEachIndexed { index, type ->
                    if (index > 0) SettingDivider()

                    SettingMenuRow(
                        label = stringResource(type.toTitleRes()),
                        onClick = { onTermsClick(type) },
                    )
                }
            }
        }

        QelloBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = QelloTheme.spacing.spacing18, top = QelloTheme.spacing.spacing36),
        )
    }
}
