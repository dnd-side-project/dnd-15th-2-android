package com.qello.presentation.screen.main.setting.terms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.qello.domain.model.TermsType
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.mapper.toTitleRes
import com.qello.presentation.screen.main.setting.component.SettingCard
import com.qello.presentation.screen.main.setting.component.SettingDivider
import com.qello.presentation.screen.main.setting.component.SettingMenuRow
import com.qello.presentation.screen.main.setting.component.SettingSubScreenHeader

@Composable
fun TermsPolicyScreen(
    onBack: () -> Unit,
    onTermsClick: (TermsType) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QelloTheme.colors.background.normalStrong),
    ) {
        SettingSubScreenHeader(
            title = stringResource(R.string.terms_policy_title),
            onBack = onBack,
        )

        QelloSpacer(QelloTheme.spacing.spacing36)

        SettingCard(modifier = Modifier.padding(horizontal = QelloTheme.spacing.spacing20)) {
            TermsType.entries.forEachIndexed { index, type ->
                if (index > 0) SettingDivider()

                SettingMenuRow(
                    label = stringResource(type.toTitleRes()),
                    onClick = { onTermsClick(type) },
                )
            }
        }
    }
}
