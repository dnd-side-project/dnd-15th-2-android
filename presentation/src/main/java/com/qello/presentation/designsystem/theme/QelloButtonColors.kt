package com.qello.presentation.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 비활성 버튼 색. 눌림·호버 상태가 없으므로 한 쌍만 둔다.
 */
@Immutable
data class QelloDisabledColors(
    val container: Color,
    val label: Color,
)

@Immutable
data class QelloButtonColors(
    val lightButtonColors: QelloStateThemeColors,
    val darkButtonColors: QelloStateThemeColors,
    val disabledButtonColors: QelloDisabledColors,
)

internal val QelloButtonColorsScheme = QelloButtonColors(
    lightButtonColors = QelloStateThemeColors(
        container = QelloStateColors(
            default = QelloColorPalette.Bule50,
            hover = QelloColorPalette.Bule40,
            press = QelloColorPalette.Bule30
        ),
        label = QelloStateColors(
            default = QelloColorPalette.Neutral100,
            hover = QelloColorPalette.Neutral95,
            press = QelloColorPalette.Neutral90
        )
    ),
    darkButtonColors = QelloStateThemeColors(
        container = QelloStateColors(
            default = QelloColorPalette.Neutral30,
            hover = QelloColorPalette.Neutral25,
            press = QelloColorPalette.Neutral20
        ),
        label = QelloStateColors(
            default = QelloColorPalette.Bule70,
            hover = QelloColorPalette.Bule60,
            press = QelloColorPalette.Bule50
        )
    ),
    disabledButtonColors = QelloDisabledColors(
        container = QelloColorPalette.Neutral20,
        label = QelloColorPalette.Neutral55,
    ),
)

val LocalQelloButtonColorsScheme = staticCompositionLocalOf { QelloButtonColorsScheme }
