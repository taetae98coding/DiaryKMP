package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.ui.geometry.Offset

internal interface QrScanCameraControl {
    val maxZoomRatio: Float

    fun setZoomRatio(ratio: Float)

    fun focus(point: Offset)

    fun resetFocus()
}
