package io.github.taetae98coding.diary.library.webkit

import io.github.taetae98coding.diary.library.objc.AppKitRect

/**
 * 웹뷰 하나가 마우스 입력을 뒤의 Compose로 넘길지 정한다. 모든 상태는 AppKit 메인 스레드에서만 읽고 쓴다.
 */
internal class WebKitInputRoute(
    private val inputOverlay: WebKitInputOverlay?,
) {
    var isCovered: Boolean = false
    var frame: AppKitRect = AppKitRect.ZERO

    // hitTest:의 점은 웹뷰를 품은 contentView의 좌표(좌하단 원점)다.
    fun passesInputThrough(
        x: Double,
        y: Double,
    ): Boolean {
        if (isCovered) {
            return true
        }

        val localX = x - frame.x
        val localY = frame.y + frame.height - y
        val isInside = localX >= 0.0 && localX < frame.width && localY >= 0.0 && localY < frame.height

        return isInside && inputOverlay?.contains(x = localX, y = localY) == true
    }
}
