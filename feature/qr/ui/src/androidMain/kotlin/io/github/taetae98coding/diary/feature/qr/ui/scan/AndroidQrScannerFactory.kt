package io.github.taetae98coding.diary.feature.qr.ui.scan

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<QrScannerFactory>())
internal class AndroidQrScannerFactory : QrScannerFactory {
    @Composable
    override fun rememberQrScanner(
        onScanned: (String) -> Unit,
        openScanScreen: () -> Unit,
    ): QrScanner {
        val context = LocalContext.current
        val currentOnScanned by rememberUpdatedState(onScanned)
        val scanner = remember(context) { AndroidQrScanner(context = context, onScanned = { value -> currentOnScanned(value) }) }

        SideEffect(scanner) { scanner.requestModuleInstall() }

        return scanner
    }
}

private class AndroidQrScanner(
    private val context: Context,
    private val onScanned: (String) -> Unit,
) : QrScanner {
    override val requiresCameraPermission: Boolean = false

    private val client: GmsBarcodeScanner =
        GmsBarcodeScanning.getClient(
            context,
            GmsBarcodeScannerOptions
                .Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build(),
        )

    fun requestModuleInstall() {
        val request =
            ModuleInstallRequest
                .newBuilder()
                .addApi(client)
                .build()

        val _ = ModuleInstall.getClient(context).installModules(request)
    }

    override fun start(onUnavailable: () -> Unit) {
        client
            .startScan()
            .addOnSuccessListener { barcode ->
                val value = barcode.rawValue ?: return@addOnSuccessListener
                if (value.isScannableQrValue()) onScanned(value)
            }.addOnFailureListener { onUnavailable() }
    }
}
