package com.qello.presentation.model

import androidx.annotation.StringRes

data class TermsDetailUiModel(
    @StringRes val titleRes: Int,
    val effectiveDateLabel: String,
    val sections: List<TermsSectionUiModel>,
)

/** 약관 조항 하나. 제목 없이 본문만 있는 조항은 [title]이 null이다. */
data class TermsSectionUiModel(
    val title: String?,
    val body: String,
)
