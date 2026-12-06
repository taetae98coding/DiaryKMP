package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

// 카메라 미리보기 경계의 대체 구현이다. 카메라 모습이 보이는 동안 테스트가 정한 카메라를 조작 대상으로 붙이기만 한다.
internal class TestQrScanCameraPreviewContent(
    private val control: QrScanCameraControl,
    isCameraVisible: Boolean = true,
) : QrScanCameraPreviewContent {
    var isCameraVisible: Boolean by mutableStateOf(isCameraVisible)
    private var onDetect: (String) -> Unit = {}

    fun detect(value: String) {
        onDetect(value)
    }

    @Composable
    override fun Content(
        onDetect: (String) -> Unit,
        adjustState: QrScanCameraAdjustState,
        modifier: Modifier,
    ) {
        this.onDetect = onDetect
        val isVisible = isCameraVisible

        DisposableEffect(isVisible, adjustState) {
            if (isVisible) adjustState.attach(control = control)
            onDispose { adjustState.detach(control = control) }
        }

        Box(modifier = modifier)
    }
}
