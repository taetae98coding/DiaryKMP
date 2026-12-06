@file:OptIn(ExperimentalFoundationStyleApi::class)

package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.border
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.style.styleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ComponentPreview
import io.github.taetae98coding.diary.feature.qr.ui.Res
import io.github.taetae98coding.diary.feature.qr.ui.qr_scan_zoom_ratio
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun QrScanCameraAdjustOverlay(
    state: QrScanCameraAdjustState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Box(
        modifier =
            modifier
                .clipToBounds()
                .qrScanCameraAdjustGesture(state = state),
    ) {
        QrScanFocusIndicator(state = state)
        QrScanZoomLabelHost(
            state = state,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(contentPadding)
                    .padding(bottom = DiaryTheme.dimens.screenVerticalPadding),
        )
    }
}

private fun Modifier.qrScanCameraAdjustGesture(state: QrScanCameraAdjustState): Modifier =
    pointerInput(state) { detectQrScanZoom(state = state) }
        .pointerInput(state) {
            coroutineScope {
                var resetFocusJob: Job? = null
                detectTapGestures { offset ->
                    if (state.control == null) return@detectTapGestures

                    state.focus(point = offset)
                    resetFocusJob?.cancel()
                    resetFocusJob =
                        launch {
                            delay(QrScanCameraAdjustState.FocusHoldDuration)
                            state.resetFocus()
                        }
                }
            }
        }

private suspend fun PointerInputScope.detectQrScanZoom(state: QrScanCameraAdjustState) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        val tracker = QrScanZoomTracker(state = state, touchSlop = viewConfiguration.touchSlop)

        do {
            val event = awaitPointerEvent()
            event.zoomScaleOrNull()?.let { scale -> tracker.zoom(scale = scale, centroidSize = event.calculateCentroidSize()) }
            if (tracker.isZooming) event.changes.forEach { change -> if (change.positionChanged()) change.consume() }
        } while (event.changes.any { change -> change.pressed })

        tracker.end()
    }
}

// 다른 손가락이 놓이거나 떨어진 순간의 거리 변화는 조작이 아니므로 손가락 수가 그대로인 움직임만 배율에 반영한다.
private fun PointerEvent.zoomScaleOrNull(): Float? {
    val isPointerCountChanged = changes.any { change -> change.changedToDown() || change.changedToUp() }
    val pressedCount = changes.count { change -> change.pressed }

    return if (!isPointerCountChanged && pressedCount >= ZOOM_POINTER_COUNT) calculateZoom() else null
}

// 손가락이 조금 흔들린 것을 확대로 보지 않도록 움직임이 터치 허용 거리를 넘을 때까지 모았다가 한 번에 반영한다.
private class QrScanZoomTracker(
    private val state: QrScanCameraAdjustState,
    private val touchSlop: Float,
) {
    var isZooming: Boolean = false
        private set

    private var pendingScale = 1F

    fun zoom(
        scale: Float,
        centroidSize: Float,
    ) {
        if (isZooming) {
            state.zoomBy(scale = scale)
            return
        }

        pendingScale *= scale
        if (abs(1F - pendingScale) * centroidSize <= touchSlop || state.control == null) return

        isZooming = true
        state.startZoom()
        state.zoomBy(scale = pendingScale)
    }

    fun end() {
        if (isZooming) state.endZoom()
    }
}

@Composable
private fun QrScanFocusIndicator(state: QrScanCameraAdjustState) {
    val alpha = remember { Animatable(0F) }

    LaunchedEffect(state, alpha) {
        snapshotFlow { state.focusPoint }
            .collectLatest { focusPoint ->
                if (focusPoint == null) {
                    alpha.snapTo(0F)
                    return@collectLatest
                }

                alpha.snapTo(1F)
                delay(QrScanFocusIndicatorDefaults.VisibleDuration)
                alpha.animateTo(
                    targetValue = 0F,
                    animationSpec = tween(durationMillis = QrScanFocusIndicatorDefaults.FadeOutDuration.inWholeMilliseconds.toInt()),
                )
            }
    }

    Box(
        modifier =
            Modifier
                .offset {
                    val point = state.focusPoint?.offset ?: return@offset IntOffset.Zero
                    val radius = QrScanFocusIndicatorDefaults.Size.toPx() / 2
                    IntOffset(x = (point.x - radius).roundToInt(), y = (point.y - radius).roundToInt())
                }.size(QrScanFocusIndicatorDefaults.Size)
                .styleable {
                    shape(QrScanFocusIndicatorDefaults.Shape)
                    border(QrScanFocusIndicatorDefaults.BorderWidth, QrScanFocusIndicatorDefaults.BorderColor)
                    alpha(alpha.value)
                },
    )
}

@Composable
private fun QrScanZoomLabelHost(
    state: QrScanCameraAdjustState,
    modifier: Modifier = Modifier,
) {
    CapturedAnimatedVisibility(
        visible = state.isZooming,
        modifier = modifier,
        enter = EnterTransition.None,
        exit = fadeOut(animationSpec = tween(durationMillis = QrScanZoomLabelDefaults.FadeOutDuration.inWholeMilliseconds.toInt())),
    ) {
        QrScanZoomLabel(state = state)
    }
}

@Composable
private fun QrScanZoomLabel(
    state: QrScanCameraAdjustState,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(Res.string.qr_scan_zoom_ratio, state.zoomRatio.toZoomRatioText()),
        modifier =
            modifier
                .semantics { hideFromAccessibility() }
                .styleable {
                    shape(QrScanZoomLabelDefaults.Shape)
                    background(QrScanZoomLabelDefaults.BackgroundColor)
                    contentPadding(
                        horizontal = QrScanZoomLabelDefaults.HorizontalPadding,
                        vertical = QrScanZoomLabelDefaults.VerticalPadding,
                    )
                },
        color = QrScanZoomLabelDefaults.ContentColor,
        style = DiaryTheme.typography.labelLarge,
    )
}

internal fun Float.toZoomRatioText(): String {
    val tenths = (this * TENTHS_PER_UNIT).roundToInt()

    return "${tenths / TENTHS_PER_UNIT}.${tenths % TENTHS_PER_UNIT}"
}

@ComponentPreview
@Composable
private fun QrScanCameraAdjustOverlayPreview() {
    DiaryTheme {
        QrScanCameraAdjustOverlay(
            state =
                remember {
                    QrScanCameraAdjustState().apply {
                        attach(control = PreviewQrScanCameraControl)
                        startZoom()
                        zoomBy(scale = 2F)
                        focus(point = Offset(x = 200F, y = 200F))
                    }
                },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private object PreviewQrScanCameraControl : QrScanCameraControl {
    override val maxZoomRatio: Float = 4F

    override fun setZoomRatio(ratio: Float) = Unit

    override fun focus(point: Offset) = Unit

    override fun resetFocus() = Unit
}

private const val ZOOM_POINTER_COUNT = 2
private const val TENTHS_PER_UNIT = 10
