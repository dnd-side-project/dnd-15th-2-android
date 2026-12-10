package com.qello.presentation.mapper

import androidx.annotation.StringRes
import com.qello.domain.model.TermsDocument
import com.qello.domain.model.TermsSection
import com.qello.domain.model.TermsType
import com.qello.presentation.R
import com.qello.presentation.model.TermsDetailUiModel
import com.qello.presentation.model.TermsSectionUiModel

@StringRes
internal fun TermsType.toTitleRes(): Int = when (this) {
    TermsType.SERVICE -> R.string.terms_title_service
    TermsType.PRIVACY -> R.string.terms_title_privacy
    TermsType.LOCATION -> R.string.terms_title_location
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
