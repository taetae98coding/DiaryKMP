package io.github.taetae98coding.diary.feature.qr.ui.scan

import io.github.taetae98coding.diary.compose.qr.fitsInQrCode

// 화면이 재생성되어도 읽었다는 사실이 남도록 retain하므로, 이전 composition의 콜백을 붙잡지 않게 읽을 때마다 콜백을 받는다.
internal class QrScanReader {
    private var isRead = false

    fun read(
        value: String,
        onRead: (String) -> Unit,
    ) {
        if (isRead || value.isEmpty() || !value.fitsInQrCode()) return

        isRead = true
        onRead(value)
    }
}
