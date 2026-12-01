package com.qello.presentation.screen.main.consent

data class LocationConsentUiState(
    val termsVersion: String? = null,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
) {
    val canAgree: Boolean
        get() = termsVersion != null && !isLoading && !isSubmitting
}
