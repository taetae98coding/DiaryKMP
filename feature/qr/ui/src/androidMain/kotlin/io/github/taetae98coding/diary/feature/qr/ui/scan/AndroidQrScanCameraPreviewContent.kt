package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<QrScanCameraPreviewContent>())
internal class AndroidQrScanCameraPreviewContent : QrScanCameraPreviewContent {
    @Composable
    override fun Content(
        onDetect: (String) -> Unit,
        modifier: Modifier,
    ) {
        Box(modifier = modifier.background(color = QrScanCameraPreviewDefaults.EmptyColor))
    }
}
