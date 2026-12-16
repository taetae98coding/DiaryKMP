package io.github.taetae98coding.diary.library.webkit

/**
 * 웹뷰 위에 겹쳐 그린 Compose 영역을 알려 준다. 웹뷰 왼쪽 위를 원점으로 한 포인트 좌표의 점이 그 영역 안이면 `true`를
 * 돌려주고, 웹뷰는 그 점의 마우스 입력을 받지 않아 Compose가 받게 한다. AppKit 메인 스레드에서 불린다.
 */
public fun interface WebKitInputOverlay {
    public fun contains(
        x: Double,
        y: Double,
    ): Boolean
}
