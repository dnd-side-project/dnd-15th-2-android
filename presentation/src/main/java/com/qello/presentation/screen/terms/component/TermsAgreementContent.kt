package com.qello.presentation.screen.terms.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.dropUnlessResumed
import com.qello.domain.model.Terms
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloLargeButton
import com.qello.presentation.designsystem.component.selection.QelloCheckBox
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloColorPalette
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.mapper.toTitleRes
import com.qello.presentation.model.AgreementItem
import com.qello.presentation.screen.terms.TermsUiState

/**
 * 약관 동의 바텀시트 안에 들어가는 내용. 체크 상태는 호출하는 쪽에서 관리한다.
 *
 * 약관을 조회한 뒤에만 항목을 보여준다. [AgreementItem]은 모두 필수라서, 전부 체크해야 [onAgreeClick] 버튼이 활성화된다.
 *
 * @param isTermsUpdated 가입하는 사이에 약관이 바뀌어 다시 동의받는 중이면 true
 * @param onDetailClick 약관 본문 주소를 연다. 주소가 없는 약관에는 상세 버튼이 없다.
 */
@Composable
fun TermsAgreementContent(
    terms: TermsUiState,
    agreedItems: Set<AgreementItem>,
    isTermsUpdated: Boolean,
    onToggle: (AgreementItem) -> Unit,
    onToggleAll: () -> Unit,
    onDetailClick: (url: String) -> Unit,
    onRetryClick: () -> Unit,
    onAgreeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAllAgreed = agreedItems.containsAll(AgreementItem.entries)

    Column(modifier = modifier.fillMaxWidth()) {
        QelloText(
            text = stringResource(R.string.terms_agreement_title),
            style = QelloTheme.typography.heading2,
            color = QelloTheme.colors.label.strong,
        )

        QelloSpacer(QelloTheme.spacing.spacing8)

        QelloText(
            text = stringResource(
                if (isTermsUpdated) R.string.terms_agreement_updated else R.string.terms_agreement_description,
            ),
            style = QelloTheme.typography.caption2,
            color = QelloTheme.colors.label.assistive,
        )

        QelloSpacer(QelloTheme.spacing.spacing24)

        when (terms) {
            TermsUiState.Loading -> CircularProgressIndicator(
                color = QelloTheme.colors.label.assistive,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            is TermsUiState.Success -> AgreementItems(
                terms = terms.terms,
                agreedItems = agreedItems,
                isAllAgreed = isAllAgreed,
                onToggle = onToggle,
                onToggleAll = onToggleAll,
                onDetailClick = onDetailClick,
            )

            TermsUiState.Error -> TermsLoadError(onRetry = onRetryClick)
        }

        QelloSpacer(QelloTheme.spacing.spacing20)

        QelloLargeButton(
            text = stringResource(R.string.terms_agreement_submit),
            enabled = isAllAgreed && terms is TermsUiState.Success,
            onClick = onAgreeClick,
        )
    }
}

@Composable
private fun AgreementItems(
    terms: List<Terms>,
    agreedItems: Set<AgreementItem>,
    isAllAgreed: Boolean,
    onToggle: (AgreementItem) -> Unit,
    onToggleAll: () -> Unit,
    onDetailClick: (url: String) -> Unit,
) {
    AgreeAllCard(checked = isAllAgreed, onToggle = onToggleAll)

    QelloSpacer(QelloTheme.spacing.spacing8)

    AgreementItem.entries.forEach { item ->
        val url = terms.find { it.type == item.termsType }?.url

        AgreementRow(
            title = stringResource(item.toTitleRes()),
            checked = item in agreedItems,
            onToggle = { onToggle(item) },
            onDetailClick = url?.let { { onDetailClick(it) } },
        )
    }
}

@Composable
private fun AgreeAllCard(
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val shape = RoundedCornerShape(QelloTheme.radius.radius20)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(QelloColorPalette.Navy20)
            .border(QelloTheme.borderWidth.border1, QelloTheme.colors.line.normal, shape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = QelloTheme.spacing.spacing56)
            .padding(horizontal = QelloTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QelloCheckBox(checked = checked)

        QelloText(
            text = stringResource(R.string.terms_agreement_all),
            style = QelloTheme.typography.body1,
            color = QelloTheme.colors.label.strong,
        )
    }
}

@Composable
private fun AgreementRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    onDetailClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = QelloTheme.iconSize.size48),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
                .heightIn(min = QelloTheme.iconSize.size48)
                .padding(start = QelloTheme.spacing.spacing16),
            horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckMark(checked = checked)

            Row(horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing4)) {
                QelloText(
                    text = stringResource(R.string.terms_agreement_required),
                    style = QelloTheme.typography.body2,
                    color = QelloColorPalette.Bule70,
                )

                QelloText(
                    text = title,
                    style = QelloTheme.typography.body2,
                    color = QelloTheme.colors.label.normal1,
                )
            }
        }

        onDetailClick?.let {
            DetailButton(title = title, onClick = onDetailClick)
        }
    }
}

@Composable
private fun CheckMark(checked: Boolean) {
    Box(
        modifier = Modifier.size(QelloTheme.iconSize.size20),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = if (checked) QelloTheme.colors.primary.normal else QelloTheme.colors.label.disabled,
        )
    }
}

@Composable
private fun DetailButton(
    title: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = dropUnlessResumed { onClick() })
            .minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_right),
            contentDescription = stringResource(R.string.terms_agreement_detail_description, title),
            tint = QelloTheme.colors.label.assistive,
        )
    }
}
