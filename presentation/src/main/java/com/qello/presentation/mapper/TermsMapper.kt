package com.qello.presentation.mapper

import androidx.annotation.StringRes
import com.qello.domain.model.TermsDocument
import com.qello.domain.model.TermsSection
import com.qello.domain.model.TermsType
import com.qello.presentation.R
import com.qello.presentation.model.AgreementItem
import com.qello.presentation.model.TermsDetailUiModel
import com.qello.presentation.model.TermsSectionUiModel

@StringRes
internal fun TermsType.toTitleRes(): Int = when (this) {
    TermsType.SERVICE -> R.string.terms_title_service
    TermsType.PRIVACY -> R.string.terms_title_privacy
    TermsType.LOCATION -> R.string.terms_title_location
}

@StringRes
internal fun AgreementItem.toTitleRes(): Int = when (this) {
    AgreementItem.SERVICE -> R.string.terms_title_service
    AgreementItem.PRIVACY -> R.string.terms_title_privacy
    AgreementItem.LOCATION -> R.string.terms_title_location
    AgreementItem.AGE_OVER_14 -> R.string.terms_agreement_age_over_14
}

internal fun TermsDocument.toUiModel(): TermsDetailUiModel = TermsDetailUiModel(
    titleRes = type.toTitleRes(),
    effectiveDateLabel = effectiveDate.toDateLabel(),
    sections = sections.map { it.toUiModel() },
)

private fun TermsSection.toUiModel(): TermsSectionUiModel = TermsSectionUiModel(
    title = title,
    body = body,
)
