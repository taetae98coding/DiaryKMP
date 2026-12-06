package io.github.taetae98coding.diary.feature.qr.ui.scan

import android.content.Context
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.viewfinder.compose.MutableCoordinateTransformer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collectLatest
import java.util.concurrent.Executors

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<QrScanCameraPreviewContent>())
internal class AndroidQrScanCameraPreviewContent : QrScanCameraPreviewContent {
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
        )
    }
}

@Composable
private fun QrScanCameraPreview(
    onDetect: (String) -> Unit,
    adjustState: QrScanCameraAdjustState,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnDetect by rememberUpdatedState(onDetect)
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var openCamera by remember { mutableStateOf<Camera?>(null) }
    val coordinateTransformer = remember { MutableCoordinateTransformer() }

    // 카메라를 생명주기에 묶으면 화면이 멈출 때 카메라도 멈추고 다시 앞에 나오면 이어서 보여 준다.
    LaunchedEffect(context, lifecycleOwner) {
        val preview = Preview.Builder().build()
        preview.setSurfaceProvider { request -> surfaceRequest = request }

        val cameraProvider =
            try {
                ProcessCameraProvider.awaitInstance(context)
            } catch (_: InitializationException) {
                return@LaunchedEffect
            }

        try {
            if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) return@LaunchedEffect

            bindCameraWithQrAnalysis(
                context = context,
                lifecycleOwner = lifecycleOwner,
                cameraProvider = cameraProvider,
                preview = preview,
                onDetect = { value -> currentOnDetect(value) },
                onOpenCameraChange = { camera -> openCamera = camera },
            )
        } catch (_: CameraInfoUnavailableException) {
        } catch (_: IllegalStateException) {
        } catch (_: IllegalArgumentException) {
        } finally {
            openCamera = null
            cameraProvider.unbind(preview)
        }
    }

    AttachCameraControlEffect(
        adjustState = adjustState,
        coordinateTransformer = coordinateTransformer,
        openCameraProvider = { openCamera },
        surfaceRequestProvider = { surfaceRequest },
    )

    Box(modifier = modifier.background(color = QrScanCameraPreviewDefaults.EmptyColor)) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                surfaceRequest = request,
                modifier = Modifier.fillMaxSize(),
                coordinateTransformer = coordinateTransformer,
            )
        }
    }
}

// 카메라가 닫혔다 다시 열리면 배율이 1배로 돌아가므로, 열릴 때마다 새 조작 대상으로 붙여 유지한 배율을 다시 요청한다.
@Composable
private fun AttachCameraControlEffect(
    adjustState: QrScanCameraAdjustState,
    coordinateTransformer: MutableCoordinateTransformer,
    openCameraProvider: () -> Camera?,
    surfaceRequestProvider: () -> SurfaceRequest?,
) {
    LaunchedEffect(adjustState, coordinateTransformer) {
        snapshotFlow { openCameraProvider() to surfaceRequestProvider() }
            .collectLatest { (camera, request) ->
                if (camera == null || request == null) return@collectLatest

                val control = AndroidQrScanCameraControl(camera = camera, surfaceRequest = request, coordinateTransformer = coordinateTransformer)
                adjustState.attach(control = control)
                try {
                    awaitCancellation()
                } finally {
                    adjustState.detach(control = control)
                }
            }
    }
}

private suspend fun bindCameraWithQrAnalysis(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    cameraProvider: ProcessCameraProvider,
    preview: Preview,
    onDetect: (String) -> Unit,
    onOpenCameraChange: (Camera?) -> Unit,
) {
    val scanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
    val analysisExecutor = Executors.newSingleThreadExecutor()
    val imageAnalysis =
        ImageAnalysis
            .Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

    try {
        imageAnalysis.setAnalyzer(
            analysisExecutor,
            QrScanImageAnalyzer(
                scanner = scanner,
                resultExecutor = ContextCompat.getMainExecutor(context),
                onDetect = onDetect,
            ),
        )
        val camera = cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis)
        val cameraStateObserver = Observer<CameraState> { cameraState -> onOpenCameraChange(camera.takeIf { cameraState.type == CameraState.Type.OPEN }) }
        camera.cameraInfo.cameraState.observeForever(cameraStateObserver)
        try {
            awaitCancellation()
        } finally {
            camera.cameraInfo.cameraState.removeObserver(cameraStateObserver)
        }
    } finally {
        cameraProvider.unbind(imageAnalysis)
        imageAnalysis.clearAnalyzer()
        scanner.close()
        analysisExecutor.shutdown()
    }
}
