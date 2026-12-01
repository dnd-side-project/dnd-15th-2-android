package com.qello.domain.result

enum class LocationFeatureError {
    CONSENT_REQUIRED,
    TERMS_OUTDATED,
    FEATURE_DISABLED,
    ACCOUNT_RESTRICTED,
}

fun AppError.toLocationFeatureError(): LocationFeatureError? =
    when (this) {
        is AppError.Server ->
            when (code) {
                "DIR-APP-009" -> LocationFeatureError.CONSENT_REQUIRED
                "DIR-APP-010" -> LocationFeatureError.TERMS_OUTDATED
                "DIR-APP-008" -> LocationFeatureError.FEATURE_DISABLED
                "DIR-APP-007" -> LocationFeatureError.ACCOUNT_RESTRICTED
                else -> null
            }
        is AppError.Network -> null
    }
