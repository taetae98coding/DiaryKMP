package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.runtime.Composable
import io.github.taetae98coding.diary.domain.qr.fitsInQrCode

internal interface QrScanner {
    val requiresCameraPermission: Boolean

    fun start(onUnavailable: () -> Unit)
}

internal interface QrScannerFactory {
    @Composable
    fun rememberQrScanner(
        onScanned: (String) -> Unit,
        openScanScreen: () -> Unit,
    ): QrScanner
}

internal fun String.isScannableQrValue(): Boolean = isNotEmpty() && fitsInQrCode()
