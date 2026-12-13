package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.compose.qr.scan.LocalUiKitQrScanner
import io.github.taetae98coding.diary.compose.qr.scan.UiKitQrScanRequest
import io.github.taetae98coding.diary.compose.qr.scan.UiKitQrScanner

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<QrScannerFactory>())
internal class IosQrScannerFactory : QrScannerFactory {
    @Composable
    override fun rememberQrScanner(
        onScanned: (String) -> Unit,
        openScanScreen: () -> Unit,
    ): QrScanner {
        val uiKitQrScanner = LocalUiKitQrScanner.current
        val currentOnScanned by rememberUpdatedState(onScanned)

        return remember(uiKitQrScanner) { IosQrScanner(uiKitQrScanner = uiKitQrScanner, onScanned = { value -> currentOnScanned(value) }) }
    }
}

private class IosQrScanner(
    private val uiKitQrScanner: UiKitQrScanner?,
    private val onScanned: (String) -> Unit,
) : QrScanner {
    override val requiresCameraPermission: Boolean = true

    override fun start(onUnavailable: () -> Unit) {
        if (uiKitQrScanner == null) {
            onUnavailable()
            return
        }

        uiKitQrScanner.scan(
            request =
                UiKitQrScanRequest(
                    accepts = { value -> value.isScannableQrValue() },
                    onScanned = onScanned,
                    onUnavailable = onUnavailable,
                ),
        )
    }
}
