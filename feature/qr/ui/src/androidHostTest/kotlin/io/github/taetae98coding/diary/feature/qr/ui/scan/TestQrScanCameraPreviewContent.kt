package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// 카메라 미리보기 경계의 대체 구현이다. 카메라 대신 테스트가 정한 값을 읽은 것으로 넘기기만 한다.
internal class TestQrScanCameraPreviewContent : QrScanCameraPreviewContent {
    private var onDetect: (String) -> Unit = {}

    fun detect(value: String) {
        onDetect(value)
    }

    @Composable
    override fun Content(
        onDetect: (String) -> Unit,
        modifier: Modifier,
    ) {
        this.onDetect = onDetect

        Box(modifier = modifier)
    }
}
