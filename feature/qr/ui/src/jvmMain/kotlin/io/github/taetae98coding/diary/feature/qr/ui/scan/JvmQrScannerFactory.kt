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

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<QrScannerFactory>())
internal class JvmQrScannerFactory : QrScannerFactory {
    @Composable
    override fun rememberQrScanner(
        onScanned: (String) -> Unit,
        openScanScreen: () -> Unit,
    ): QrScanner {
        val currentOpenScanScreen by rememberUpdatedState(openScanScreen)

        return remember { JvmQrScanner(openScanScreen = { currentOpenScanScreen() }) }
    }
}

private class JvmQrScanner(
    private val openScanScreen: () -> Unit,
) : QrScanner {
    override val requiresCameraPermission: Boolean = true

    override fun start(onUnavailable: () -> Unit) {
        openScanScreen()
    }
}
