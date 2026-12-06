package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.viewfinder.compose.MutableCoordinateTransformer
import androidx.compose.ui.geometry.Offset

internal class AndroidQrScanCameraControl(
    private val camera: Camera,
    private val surfaceRequest: SurfaceRequest,
    private val coordinateTransformer: MutableCoordinateTransformer,
) : QrScanCameraControl {
    override val maxZoomRatio: Float
        get() =
            camera.cameraInfo.zoomState.value
                ?.maxZoomRatio ?: QrScanCameraAdjustState.MIN_ZOOM_RATIO

    // 요청이 실패해도(카메라가 닫히는 중 등) 화면에 알릴 결과가 없으므로 결과를 기다리지 않는다.
    override fun setZoomRatio(ratio: Float) {
        camera.cameraControl.setZoomRatio(ratio)
    }

    // 자동으로 돌아가는 시점은 화면이 정하므로 CameraX의 자동 취소는 끈다.
    override fun focus(point: Offset) {
        val surfacePoint = with(coordinateTransformer) { point.transform() }
        val meteringPointFactory =
            SurfaceOrientedMeteringPointFactory(
                surfaceRequest.resolution.width.toFloat(),
                surfaceRequest.resolution.height.toFloat(),
            )
        val action =
            FocusMeteringAction
                .Builder(meteringPointFactory.createPoint(surfacePoint.x, surfacePoint.y))
                .disableAutoCancel()
                .build()

        camera.cameraControl.startFocusAndMetering(action)
    }

    override fun resetFocus() {
        camera.cameraControl.cancelFocusAndMetering()
    }
}
