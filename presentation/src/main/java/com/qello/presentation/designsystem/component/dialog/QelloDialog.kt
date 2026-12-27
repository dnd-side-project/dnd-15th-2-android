package com.qello.presentation.designsystem.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.qello.presentation.designsystem.component.button.QelloSmallButton
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloStateThemeColors
import com.qello.presentation.designsystem.theme.QelloTheme

/**
 * 버튼 두 개를 가지는 Qello 기본 다이얼로그. 제목은 두 줄까지 보여주고, 제목과 설명은 가운데 정렬한다.
 * @param onDismissRequest 뒤로가기 / 다이얼로그 바깥 영역 탭. 기본값은 [onDismissClick]과
 *   동일하며, 두 경로를 다르게 처리해야 할 때만 별도로 넘긴다.
 * @param dismissColors 왼쪽(취소) 버튼 색. 기본은 어두운 버튼.
 * @param confirmColors 오른쪽(확인) 버튼 색. 삭제처럼 위험한 동작이면 다른 색을 넘긴다.
 * @param content 설명과 버튼 사이에 들어갈 내용. 가운데 정렬된 Column 안에 그려진다.
 */
@Composable
fun QelloDialog(
    title: String,
    dismissText: String,
    onDismissClick: () -> Unit,
    confirmText: String,
    onConfirmClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    onDismissRequest: () -> Unit = onDismissClick,
    dismissColors: QelloStateThemeColors = QelloTheme.buttonColors.darkButtonColors,
    confirmColors: QelloStateThemeColors = QelloTheme.buttonColors.lightButtonColors,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    QelloDialogContainer(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        QelloDialogTitle(title = title)

        if (description != null) {
            QelloSpacer(QelloTheme.spacing.spacing8)

            QelloText(
                text = description,
                style = QelloTheme.typography.caption1.copy(textAlign = TextAlign.Center),
                color = QelloTheme.colors.label.strong,
            )
        }

        if (content != null) {
            QelloSpacer(QelloTheme.spacing.spacing20)

            content()
        }

        QelloSpacer(QelloTheme.spacing.spacing24)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
        ) {
            QelloSmallButton(
                text = dismissText,
                colors = dismissColors,
                onClick = onDismissClick,
                modifier = Modifier.weight(1f),
            )
            QelloSmallButton(
                text = confirmText,
                colors = confirmColors,
                onClick = onConfirmClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * 확인 버튼 하나와 자유 콘텐츠 영역을 가지는 Qello 다이얼로그. 선택지 없이 정보를 보여줄 때 쓴다.
 * @param onDismissRequest 뒤로가기 / 다이얼로그 바깥 영역 탭. 기본값은 [onConfirmClick]과 동일하다.
 * @param content 제목과 확인 버튼 사이에 들어갈 내용. 가운데 정렬된 Column 안에 그려진다.
 */
@Composable
fun QelloDialog(
    title: String,
    confirmText: String,
    onConfirmClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit = onConfirmClick,
    content: @Composable ColumnScope.() -> Unit,
) {
    QelloDialogContainer(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        QelloDialogTitle(title = title)

        QelloSpacer(QelloTheme.spacing.spacing8)

        content()

        QelloSpacer(QelloTheme.spacing.spacing24)

        QelloSmallButton(
            text = confirmText,
            onClick = onConfirmClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun QelloDialogContainer(
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        // 기본 플랫폼 폭(고정 280dp 계열)을 끄고 좌우 여백을 직접 제어한다.
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = QelloTheme.spacing.spacing20)
                .background(
                    brush = QelloTheme.gradient.cardHighlight,
                    shape = RoundedCornerShape(QelloTheme.radius.radius24),
                )
                .padding(
                    horizontal = QelloTheme.spacing.spacing20,
                    vertical = QelloTheme.spacing.spacing24,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
private fun QelloDialogTitle(title: String) {
    QelloText(
        text = title,
        style = QelloTheme.typography.body1.copy(textAlign = TextAlign.Center),
        color = QelloTheme.colors.label.strong,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
