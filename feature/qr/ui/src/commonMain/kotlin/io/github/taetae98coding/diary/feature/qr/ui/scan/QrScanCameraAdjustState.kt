package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Stable
internal class QrScanCameraAdjustState(
    initialZoomRatio: Float,
) {
    var zoomRatio: Float by mutableFloatStateOf(initialZoomRatio)
        private set

    var isZooming: Boolean by mutableStateOf(false)
        private set

    var focusPoint: QrScanFocusPoint? by mutableStateOf(null)
        private set

    var control: QrScanCameraControl? by mutableStateOf(null)
        private set

    fun attach(control: QrScanCameraControl) {
        this.control = control
        zoomTo(ratio = zoomRatio, control = control)
        control.resetFocus()
    }

    fun detach(control: QrScanCameraControl) {
        if (this.control !== control) return

        this.control = null
        isZooming = false
        focusPoint = null
    }

    fun startZoom() {
        if (control == null) return

        isZooming = true
    }

    fun zoomBy(scale: Float) {
        val control = control ?: return

        zoomTo(ratio = zoomRatio * scale, control = control)
    }

    fun endZoom() {
        isZooming = false
    }

    fun focus(point: Offset) {
        val control = control ?: return

        focusPoint = QrScanFocusPoint(offset = point)
        control.focus(point = point)
    }

    fun resetFocus() {
        control?.resetFocus()
    }

    private fun zoomTo(
        ratio: Float,
        control: QrScanCameraControl,
    ) {
        zoomRatio = ratio.coerceIn(MIN_ZOOM_RATIO, control.maxZoomRatio.coerceAtLeast(MIN_ZOOM_RATIO))
        control.setZoomRatio(ratio = zoomRatio)
    }

    companion object {
        const val MIN_ZOOM_RATIO: Float = 1F
        val FocusHoldDuration: Duration = 5.seconds

        val Saver: Saver<QrScanCameraAdjustState, Float> =
            Saver(
                save = { state -> state.zoomRatio },
                restore = { zoomRatio -> QrScanCameraAdjustState(initialZoomRatio = zoomRatio) },
            )
    }
}

// 같은 곳을 다시 눌러도 표시를 새로 시작해야 하므로 값이 아니라 누를 때마다 만든 인스턴스로 구분한다.
internal class QrScanFocusPoint(
    val offset: Offset,
)

@Composable
internal fun rememberQrScanCameraAdjustState(): QrScanCameraAdjustState =
    rememberSaveable(saver = QrScanCameraAdjustState.Saver) {
        QrScanCameraAdjustState(initialZoomRatio = QrScanCameraAdjustState.MIN_ZOOM_RATIO)
    }
