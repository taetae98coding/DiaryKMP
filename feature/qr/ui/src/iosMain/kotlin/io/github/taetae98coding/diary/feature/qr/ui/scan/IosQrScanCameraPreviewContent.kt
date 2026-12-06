@file:OptIn(ExperimentalForeignApi::class)

package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDevicePositionBack
import platform.AVFoundation.AVCaptureDeviceRotationCoordinator
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInWideAngleCamera
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.defaultDeviceWithDeviceType
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGRectZero
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.darwin.NSObject

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<QrScanCameraPreviewContent>())
internal class IosQrScanCameraPreviewContent(
    @QrScanCameraDispatcher private val dispatcher: CoroutineDispatcher,
) : QrScanCameraPreviewContent {
    @Composable
    override fun Content(
        onDetect: (String) -> Unit,
        adjustState: QrScanCameraAdjustState,
        modifier: Modifier,
    ) {
        QrScanCameraPreview(
            onDetect = onDetect,
            adjustState = adjustState,
            modifier = modifier,
            camera = remember(dispatcher) { QrScanCamera(dispatcher = dispatcher) },
        )
    }
}

@Composable
private fun QrScanCameraPreview(
    onDetect: (String) -> Unit,
    adjustState: QrScanCameraAdjustState,
    modifier: Modifier,
    camera: QrScanCamera,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnDetect by rememberUpdatedState(onDetect)
    // 출력은 대리 객체를 약하게 참조하므로 화면이 살아 있는 동안 여기서 붙잡아 둔다.
    val metadataDelegate = remember { QrScanMetadataDelegate(onDetect = { value -> currentOnDetect(value) }) }
    val device = remember { backCameraDevice() }
    val session by produceState<AVCaptureSession?>(initialValue = null, device, metadataDelegate, camera) {
        value = device?.let { camera.open(device = it, metadataDelegate = metadataDelegate) }
    }
    val currentSession = session
    val density = LocalDensity.current.density
    // 미리보기 층은 만들 때 세션을 받으므로, 세션이 구성되면 보기를 새로 만든다.
    val previewView = remember(device, currentSession) { QrScanCameraPreviewView(device = device, session = currentSession) }

    if (device != null && currentSession != null) {
        LaunchedEffect(currentSession, lifecycleOwner, camera, previewView, adjustState, density) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                val control = IosQrScanCameraControl(device = device, previewView = previewView, density = density)
                try {
                    camera.start(session = currentSession)
                    adjustState.attach(control = control)
                    awaitCancellation()
                } finally {
                    adjustState.detach(control = control)
                    camera.stop(session = currentSession)
                }
            }
        }
    }

    key(previewView) {
        UIKitView(
            factory = { previewView },
            modifier = modifier.background(color = QrScanCameraPreviewDefaults.EmptyColor),
            // 확대·초점 조작은 위에 겹친 Compose 영역이 받으므로 미리보기는 터치를 받지 않는다.
            properties = UIKitInteropProperties(interactionMode = null),
        )
    }
}

private fun backCameraDevice(): AVCaptureDevice? =
    AVCaptureDevice.defaultDeviceWithDeviceType(
        deviceType = AVCaptureDeviceTypeBuiltInWideAngleCamera,
        mediaType = AVMediaTypeVideo,
        position = AVCaptureDevicePositionBack,
    )

internal class QrScanMetadataDelegate(
    private val onDetect: (String) -> Unit,
) : NSObject(),
    AVCaptureMetadataOutputObjectsDelegateProtocol {
    override fun captureOutput(
        output: AVCaptureOutput,
        didOutputMetadataObjects: List<*>,
        fromConnection: AVCaptureConnection,
    ) {
        didOutputMetadataObjects
            .filterIsInstance<AVMetadataMachineReadableCodeObject>()
            .forEach { code -> onDetect(code.stringValue.orEmpty()) }
    }
}

internal class QrScanCameraPreviewView(
    device: AVCaptureDevice?,
    session: AVCaptureSession?,
) : UIView(frame = CGRectZero.readValue()) {
    private val previewLayer = session?.let { AVCaptureVideoPreviewLayer(session = it) }
    private val rotationCoordinator =
        if (device != null && previewLayer != null) {
            AVCaptureDeviceRotationCoordinator(device = device, previewLayer = previewLayer)
        } else {
            null
        }

    init {
        backgroundColor = UIColor.blackColor
        previewLayer?.let { layer ->
            layer.videoGravity = AVLayerVideoGravityResizeAspectFill
            this.layer.addSublayer(layer)
        }
    }

    fun devicePointOfInterest(point: CValue<CGPoint>): CValue<CGPoint>? = previewLayer?.captureDevicePointOfInterestForPoint(point)

    // 기기를 돌리면 크기가 바뀌어 다시 배치되므로, 이때 미리보기 크기와 함께 영상의 회전도 맞춘다.
    override fun layoutSubviews() {
        super.layoutSubviews()

        val layer = previewLayer ?: return
        layer.frame = bounds
        rotationCoordinator?.let { coordinator ->
            layer.connection?.videoRotationAngle = coordinator.videoRotationAngleForHorizonLevelPreview
        }
    }
}
