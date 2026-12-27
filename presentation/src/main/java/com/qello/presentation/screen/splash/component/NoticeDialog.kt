package com.qello.presentation.screen.splash.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qello.domain.model.Notice
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.dialog.QelloDialog
import com.qello.presentation.designsystem.component.dialog.QelloDialogPanel
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

private val NoticeBodyMaxHeight = 240.dp

/**
 * 팝업 공지 다이얼로그. 뒤로가기와 바깥 탭은 [닫기]와 같다.
 * 공지가 바뀌면 스크롤이 맨 위에서 시작하도록 호출부에서 공지 id로 key를 건다.
 */
@Composable
internal fun NoticeDialog(
    notice: Notice,
    onLinkClick: () -> Unit,
    onHideClick: () -> Unit,
    onCloseClick: () -> Unit,
) {
    QelloDialog(
        title = notice.title,
        dismissText = stringResource(R.string.splash_notice_hide),
        onDismissClick = onHideClick,
        confirmText = stringResource(R.string.splash_notice_close),
        onConfirmClick = onCloseClick,
        onDismissRequest = onCloseClick,
    ) {
        QelloDialogPanel(
            contentPadding = PaddingValues(
                start = QelloTheme.spacing.spacing16,
                top = QelloTheme.spacing.spacing16,
                end = QelloTheme.spacing.spacing16,
                bottom = if (notice.linkUrl == null) QelloTheme.spacing.spacing16 else QelloTheme.spacing.spacing0,
            ),
            verticalArrangement = Arrangement.Top,
        ) {
            QelloText(
                text = notice.body,
                style = QelloTheme.typography.caption1.copy(textAlign = TextAlign.Start),
                color = QelloTheme.colors.label.strong,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = NoticeBodyMaxHeight)
                    .verticalScroll(rememberScrollState()),
            )

            if (notice.linkUrl != null) {
                NoticeLinkRow(onClick = onLinkClick)
            }
        }
    }
}

@Composable
private fun NoticeLinkRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = QelloTheme.spacing.spacing48)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QelloText(
            text = stringResource(R.string.splash_notice_detail),
            style = QelloTheme.typography.caption1,
            color = QelloTheme.colors.label.neutral,
        )
        Icon(
            painter = painterResource(R.drawable.ic_right),
            contentDescription = null,
            tint = QelloTheme.colors.label.neutral,
            modifier = Modifier.size(QelloTheme.iconSize.size16),
        )
    }
}
