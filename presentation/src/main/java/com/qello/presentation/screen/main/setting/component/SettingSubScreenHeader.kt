package com.qello.presentation.screen.main.setting.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.qello.presentation.designsystem.component.button.QelloBackButton
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

/** 설정 하위 화면의 상단. 왼쪽에 뒤로가기 버튼, 가운데에 제목을 둔다. */
@Composable
fun SettingSubScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = QelloTheme.spacing.spacing36)
            .height(QelloTheme.iconSize.size48),
        contentAlignment = Alignment.Center,
    ) {
        QelloText(
            text = title,
            style = QelloTheme.typography.heading2,
            color = QelloTheme.colors.label.strong,
        )

        QelloBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = QelloTheme.spacing.spacing18),
        )
    }
}
