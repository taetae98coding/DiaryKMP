package io.github.taetae98coding.diary

import io.github.taetae98coding.diary.compose.qr.scan.UiKitQrScanRequest
import io.github.taetae98coding.diary.compose.qr.scan.UiKitQrScanner

public interface DiaryQrScanner {
    public fun scan(request: DiaryQrScanRequest)
}

public open class DiaryQrScannerBase

internal class DiaryQrScannerAdapter(
    private val scanner: DiaryQrScanner,
) : UiKitQrScanner {
    override fun scan(request: UiKitQrScanRequest) {
        scanner.scan(request = DiaryQrScanRequest(request = request))
    }
}

public class DiaryQrScanRequest internal constructor(
    private val request: UiKitQrScanRequest,
) {
    public fun accepts(value: String): Boolean = request.accepts(value)

    public fun complete(value: String) {
        request.complete(value)
    }

    public fun unavailable() {
        request.unavailable()
    }
}
