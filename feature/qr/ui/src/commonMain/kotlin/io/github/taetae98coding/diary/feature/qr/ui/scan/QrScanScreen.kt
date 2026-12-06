package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.retain.retain
import androidx.compose.ui.Modifier

@Composable
internal fun QrScanScreen(
    navigateUp: () -> Unit,
    navigateUpWithValue: (String) -> Unit,
    cameraPreviewContent: QrScanCameraPreviewContent,
    modifier: Modifier = Modifier,
) {
    val reader = retain { QrScanReader() }

    QrScanScaffold(
        onEvent = { event ->
            when (event) {
                is QrScanScaffoldEvent.ClickNavigateUp -> {
                    navigateUp()
                }

                is QrScanScaffoldEvent.DetectQr -> {
                    reader.read(value = event.value, onRead = navigateUpWithValue)
                }
            }
        },
        cameraPreviewContent = cameraPreviewContent,
        modifier = modifier,
    )
}
