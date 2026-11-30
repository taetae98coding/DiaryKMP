@file:OptIn(ExperimentalForeignApi::class)

package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.ui.geometry.Offset
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureExposureModeAutoExpose
import platform.AVFoundation.AVCaptureExposureModeContinuousAutoExposure
import platform.AVFoundation.AVCaptureFocusModeAutoFocus
import platform.AVFoundation.AVCaptureFocusModeContinuousAutoFocus
import platform.AVFoundation.exposureMode
import platform.AVFoundation.exposurePointOfInterest
import platform.AVFoundation.focusMode
import platform.AVFoundation.focusPointOfInterest
import platform.AVFoundation.isExposureModeSupported
import platform.AVFoundation.isExposurePointOfInterestSupported
import platform.AVFoundation.isFocusModeSupported
import platform.AVFoundation.isFocusPointOfInterestSupported
import platform.AVFoundation.maxAvailableVideoZoomFactor
import platform.AVFoundation.videoZoomFactor
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGPointMake

// 설정 잠금과 값 변경은 바로 끝나는 호출이라 메인 스레드에서 한다.
internal class IosQrScanCameraControl(
    private val device: AVCaptureDevice,
    private val previewView: QrScanCameraPreviewView,
    private val density: Float,
) : QrScanCameraControl {
    override val maxZoomRatio: Float
        get() = device.maxAvailableVideoZoomFactor.toFloat()

    override fun setZoomRatio(ratio: Float) {
        configure { device.videoZoomFactor = ratio.toDouble() }
    }

    override fun focus(point: Offset) {
        // Compose는 픽셀로, UIKit은 포인트로 위치를 다루므로 밀도로 나눠 미리보기 층의 좌표로 바꾼다.
        val devicePoint = previewView.devicePointOfInterest(CGPointMake(x = (point.x / density).toDouble(), y = (point.y / density).toDouble())) ?: return

        configure {
            applyFocus(point = devicePoint, focusMode = AVCaptureFocusModeAutoFocus, exposureMode = AVCaptureExposureModeAutoExpose)
        }
    }

    override fun resetFocus() {
        configure {
            applyFocus(
                point = CGPointMake(x = CENTER_POINT_OF_INTEREST, y = CENTER_POINT_OF_INTEREST),
                focusMode = AVCaptureFocusModeContinuousAutoFocus,
                exposureMode = AVCaptureExposureModeContinuousAutoExposure,
            )
        }
    }

    private fun applyFocus(
        point: CValue<CGPoint>,
        focusMode: Long,
        exposureMode: Long,
    ) {
        if (device.isFocusPointOfInterestSupported() && device.isFocusModeSupported(focusMode)) {
            device.focusPointOfInterest = point
            device.focusMode = focusMode
        }
        if (device.isExposurePointOfInterestSupported() && device.isExposureModeSupported(exposureMode)) {
            device.exposurePointOfInterest = point
            device.exposureMode = exposureMode
        }
    }

    private fun configure(block: () -> Unit) {
        if (!device.lockForConfiguration(outError = null)) return

        try {
            block()
        } finally {
            device.unlockForConfiguration()
        }
    }
}

// 장치의 관심 지점 좌표는 0에서 1 사이로 정규화되어 있다.
private const val CENTER_POINT_OF_INTEREST = 0.5
