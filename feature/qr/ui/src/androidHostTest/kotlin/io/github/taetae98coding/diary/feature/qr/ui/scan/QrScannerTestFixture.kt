package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import io.mockk.every
import io.mockk.mockk

internal fun qrScanner(
    requiresCameraPermission: Boolean = true,
    isAvailable: Boolean = true,
    onStart: () -> Unit = {},
): QrScanner =
    mockk<QrScanner>().also { scanner ->
        every { scanner.requiresCameraPermission } returns requiresCameraPermission
        every { scanner.start(onUnavailable = any()) } answers {
            onStart()
            if (!isAvailable) firstArg<() -> Unit>().invoke()
        }
    }

// 앱의 QR 스캔 화면으로 읽는 환경처럼, 스캔을 시작하면 그 화면을 연다.
internal object ScanScreenQrScannerFactory : QrScannerFactory {
    @Composable
    override fun rememberQrScanner(
        onScanned: (String) -> Unit,
        openScanScreen: () -> Unit,
    ): QrScanner {
        val currentOpenScanScreen by rememberUpdatedState(openScanScreen)

        return remember { qrScanner(onStart = { currentOpenScanScreen() }) }
    }
}

// 기기의 QR 스캐너로 읽는 환경처럼, 스캔을 시작하면 스캐너가 읽은 값을 돌려준다.
internal class DeviceQrScannerFactory(
    private val scannedValue: String,
) : QrScannerFactory {
    @Composable
    override fun rememberQrScanner(
        onScanned: (String) -> Unit,
        openScanScreen: () -> Unit,
    ): QrScanner {
        val currentOnScanned by rememberUpdatedState(onScanned)

        return remember { qrScanner(requiresCameraPermission = false, onStart = { currentOnScanned(scannedValue) }) }
    }
}
