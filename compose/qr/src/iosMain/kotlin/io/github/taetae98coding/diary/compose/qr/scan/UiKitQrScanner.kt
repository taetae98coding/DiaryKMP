package io.github.taetae98coding.diary.compose.qr.scan

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

// iOS의 QR 스캐너는 Swift에서만 쓸 수 있는 VisionKit 화면이므로, iOS Compose 루트가 Swift 구현을 받아 제공한다.
public interface UiKitQrScanner {
    public fun scan(request: UiKitQrScanRequest)
}

public class UiKitQrScanRequest(
    private val accepts: (String) -> Boolean,
    private val onScanned: (String) -> Unit,
    private val onUnavailable: () -> Unit,
) {
    public fun accepts(value: String): Boolean = accepts.invoke(value)

    public fun complete(value: String) {
        onScanned(value)
    }

    public fun unavailable() {
        onUnavailable()
    }
}

// Preview와 테스트처럼 iOS Compose 루트 없이 그리면 스캐너가 없으므로 아무것도 열지 않는다.
public val LocalUiKitQrScanner: ProvidableCompositionLocal<UiKitQrScanner?> = staticCompositionLocalOf { null }
