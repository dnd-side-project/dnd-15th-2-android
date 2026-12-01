package com.qello.presentation.mapper

import androidx.annotation.StringRes
import com.qello.domain.result.AppError
import com.qello.domain.result.LocationFeatureError
import com.qello.domain.result.toLocationFeatureError
import com.qello.presentation.R

@StringRes
fun AppError.toMessageRes(): Int =
    when (toLocationFeatureError()) {
        LocationFeatureError.CONSENT_REQUIRED -> R.string.error_location_consent_required
        LocationFeatureError.TERMS_OUTDATED -> R.string.error_location_terms_outdated
        LocationFeatureError.FEATURE_DISABLED -> R.string.error_location_unavailable
        LocationFeatureError.ACCOUNT_RESTRICTED -> R.string.error_location_account_restricted
        null ->
            when (this) {
                is AppError.Network -> R.string.error_network
                is AppError.InvalidResponse -> R.string.error_request_failed
                is AppError.Server ->
                    when (status) {
                        401 -> R.string.error_unauthorized
                        403 -> R.string.error_forbidden
                        404 -> R.string.error_not_found
                        429 -> R.string.error_too_many_requests
                        503 -> R.string.error_service_unavailable
                        in 500..599 -> R.string.error_server
                        else -> R.string.error_request_failed
                    }
            }
    }
