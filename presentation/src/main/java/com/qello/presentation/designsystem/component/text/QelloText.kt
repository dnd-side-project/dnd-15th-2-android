package com.qello.presentation.designsystem.component.text

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
fun QelloText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = QelloTheme.typography.body1,
    color: Color = QelloTheme.colors.label.normal1,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = overflow,
    )
}
