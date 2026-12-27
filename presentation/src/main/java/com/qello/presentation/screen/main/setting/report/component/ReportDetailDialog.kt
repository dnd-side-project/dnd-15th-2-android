package com.qello.presentation.screen.main.setting.report.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.dialog.QelloDialog
import com.qello.presentation.designsystem.component.dialog.QelloDialogPanel
import com.qello.presentation.designsystem.component.dialog.QelloDialogPanelRow
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.model.ReportDetailUiModel

@Composable
internal fun ReportDetailDialog(
    report: ReportDetailUiModel,
    onDismiss: () -> Unit,
) {
    QelloDialog(
        title = stringResource(report.status.titleRes()),
        confirmText = stringResource(R.string.report_detail_confirm),
        onConfirmClick = onDismiss,
    ) {
        QelloText(
            text = stringResource(report.status.descriptionRes()),
            style = QelloTheme.typography.caption1.copy(textAlign = TextAlign.Center),
            color = QelloTheme.colors.label.strong,
        )

        QelloDialogPanel(modifier = Modifier.padding(top = QelloTheme.spacing.spacing20)) {
            QelloDialogPanelRow(label = stringResource(R.string.report_detail_status)) {
                Box(
                    modifier = Modifier
                        .size(QelloTheme.spacing.spacing8)
                        .background(report.status.dotColor(), CircleShape),
                )

                QelloText(
                    text = stringResource(report.status.labelRes()),
                    style = QelloTheme.typography.caption1,
                    color = QelloTheme.colors.label.strong,
                )
            }

            QelloDialogPanelRow(
                label = stringResource(R.string.report_detail_reason),
                value = stringResource(report.reasonLabelRes),
            )

            QelloDialogPanelRow(
                label = stringResource(R.string.report_detail_received_at),
                value = report.receivedAtLabel,
            )

            report.resolvedAtLabel?.let { resolvedAt ->
                QelloDialogPanelRow(
                    label = stringResource(R.string.report_detail_resolved_at),
                    value = resolvedAt,
                )
            }
        }
    }
}
