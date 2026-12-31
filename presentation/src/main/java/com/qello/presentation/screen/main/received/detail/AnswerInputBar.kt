package com.qello.presentation.screen.main.received.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.qello.domain.validation.AnswerBody
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloColorPalette
import com.qello.presentation.designsystem.theme.QelloTheme

/** 답변 입력창. 답변할 수 없는 동안에는 입력 대신 이유를 보여준다. */
@Composable
internal fun AnswerInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    uiState: ReceivedQuestionDetailUiState,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val length = remember(value) { AnswerBody.length(value) }
    val isTooLong = length > AnswerBody.MAX_LENGTH
    val blockedReasonRes = when {
        uiState.isAnswered -> R.string.received_detail_answer_blocked_answered
        uiState.isReviewingAnswer -> R.string.received_detail_answer_blocked_reviewing
        else -> null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = QelloTheme.spacing.spacing20, vertical = QelloTheme.spacing.spacing24),
        verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
    ) {
        if (isTooLong && blockedReasonRes == null) {
            QelloText(
                text = stringResource(R.string.received_detail_answer_too_long, AnswerBody.MAX_LENGTH, length),
                style = QelloTheme.typography.caption3,
                color = QelloTheme.colors.status.destructive,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(QelloTheme.radius.radius20))
                .background(QelloColorPalette.Navy20)
                .padding(start = 18.dp, end = QelloTheme.spacing.spacing8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
        ) {
            if (blockedReasonRes != null) {
                QelloText(
                    text = stringResource(blockedReasonRes),
                    style = QelloTheme.typography.caption1,
                    color = QelloTheme.textFieldColors.label.default,
                )
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        QelloText(
                            text = stringResource(R.string.received_detail_answer_placeholder),
                            style = QelloTheme.typography.caption1,
                            color = QelloTheme.textFieldColors.label.default,
                        )
                    }

                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.canWriteAnswer,
                        textStyle = QelloTheme.typography.body2.copy(color = QelloTheme.textFieldColors.label.active),
                        cursorBrush = SolidColor(QelloTheme.textFieldColors.label.active),
                        singleLine = true,
                    )
                }

                if (length > 0) {
                    SendButton(
                        isSubmitting = uiState.isSubmittingAnswer,
                        enabled = uiState.canWriteAnswer && !isTooLong,
                        onClick = onSubmit,
                    )
                }
            }
        }
    }
}

@Composable
private fun SendButton(
    isSubmitting: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(QelloColorPalette.Navy10)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSubmitting) {
            CircularProgressIndicator(
                modifier = Modifier.size(QelloTheme.iconSize.size16),
                color = QelloTheme.colors.label.assistive,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_arrow),
                contentDescription = stringResource(R.string.received_detail_answer_send),
                tint = if (enabled) QelloColorPalette.Neutral100 else QelloTheme.colors.label.assistive,
                modifier = Modifier.size(width = 10.dp, height = 15.dp),
            )
        }
    }
}
