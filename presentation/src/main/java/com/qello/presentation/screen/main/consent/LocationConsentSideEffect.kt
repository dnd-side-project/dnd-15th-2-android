package com.qello.presentation.screen.main.consent

import androidx.annotation.StringRes

sealed interface LocationConsentSideEffect {
    data object Close : LocationConsentSideEffect

    data class ShowSnackbar(@StringRes val message: Int) : LocationConsentSideEffect
}
