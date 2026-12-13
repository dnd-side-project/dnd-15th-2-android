package com.qello.presentation.screen.main.setting.report

import com.qello.presentation.model.UiMessage

sealed interface ReportHistorySideEffect {
    data class ShowSnackbar(val message: UiMessage) : ReportHistorySideEffect
}
