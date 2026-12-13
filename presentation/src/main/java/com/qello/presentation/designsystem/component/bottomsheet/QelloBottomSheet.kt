package com.qello.presentation.designsystem.component.bottomsheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.qello.presentation.designsystem.theme.QelloTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Qello 기본 모달 바텀시트. 배경 그라디언트와 상단 라운딩을 포함한다.
 *
 * [onDismissRequest]에 빈 람다를 넘기면 안된다.
 * 유령시트로 남아있을수도 있기 때문이다.
 * @param content 상하/좌우 패딩이 적용된 [Column] 스코프. content는 수직으로 쌓인다.
 * 시트는 별도 창이라 열린 채로 화면을 이동하면 새 화면을 잠시 덮는다. 시트 안에서 화면을 이동할 때는
 * 인자로 받는 hideSheet에 넘겨, 시트가 화면에서 사라진 뒤 실행되게 한다. 화면을 떠나지 않는 동작이라면
 * 그 안에서 시트를 닫아야(컴포지션에서 제거해야) 보이지 않는 시트가 남지 않는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QelloBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = QelloTheme.spacing.spacing20,
    verticalPadding: Dp = QelloTheme.spacing.spacing38,
    content: @Composable ColumnScope.(hideSheet: (onHidden: () -> Unit) -> Unit) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var visibleHeightPx by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val hiddenThresholdPx = with(LocalDensity.current) { QelloTheme.spacing.spacing8.toPx() }
    var isHiding by remember { mutableStateOf(false) }
    val hideSheet: (onHidden: () -> Unit) -> Unit = hideSheet@{ onHidden ->
        if (isHiding) return@hideSheet
        isHiding = true

        scope.launch {
            val systemScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
            val hiding = launch(HideMotionScale(systemScale * 2f)) { sheetState.hide() }
            hiding.invokeOnCompletion { cause -> if (cause != null) isHiding = false }

            snapshotFlow { visibleHeightPx }.first { it <= hiddenThresholdPx }

            if (!hiding.isCancelled) onHidden()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        sheetGesturesEnabled = !isHiding,
        containerColor = Color.Transparent,
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = !isHiding,
            shouldDismissOnClickOutside = !isHiding,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { visibleHeightPx = it.boundsInWindow().height }
                .background(
                    QelloTheme.gradient.backgroundStrong,
                    RoundedCornerShape(
                        topStart = QelloTheme.radius.radius24,
                        topEnd = QelloTheme.radius.radius24
                    ),
                )
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        ) {
            content(hideSheet)
        }
    }
}

private class HideMotionScale(override val scaleFactor: Float) : MotionDurationScale
