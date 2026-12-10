package com.qello.presentation.navigation

import androidx.navigation3.runtime.NavKey
import com.qello.domain.model.TermsType
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppNavKey : NavKey {
    @Serializable
    data object Splash : AppNavKey

    @Serializable
    data class TermsDetail(val type: TermsType) : AppNavKey
}
