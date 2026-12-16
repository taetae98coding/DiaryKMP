# 데스크톱 WebDetail에서 웹 페이지 영역과 겹친 스낵바가 웹 페이지에 가려짐

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 보류 |
| 기록 | 2026-12-07, taetae98coding/g2-memo-place |
| 기준 | Compose Multiplatform 1.13.0 |
| 해소 | 2026-12-16, mapOverlay. 웹뷰를 Compose 아래에 그려 스낵바가 보인다. 남은 입력 문제는 [데스크톱 웹뷰를 Compose 아래에 그리고 입력 대상만 따로 고름](desktop-webview-below-compose.md)이 이어받는다 |
| 해소 신호 | Compose Desktop이 `SwingPanel` 위에 같은 창의 Compose 내용을 겹쳐 그리는 수단(가벼운 합성 계층이나 interop 배치 순서 지정)을 정식으로 제공 |

## 현상

데스크톱 앱의 WebDetail은 웹 페이지를 `SwingPanel`에 둔 macOS 웹 표시 수단으로 그린다. 이 표시 수단은 Compose 화면과 다른 표시 계층에 놓여, 같은 창의 Compose 내용보다 항상 위에 그려진다.

웹 페이지 위로 다이얼로그, Bottom Sheet, 설명 말풍선처럼 따로 창 레이어를 여는 표시가 열리면 웹 페이지를 감춘다([WebDetail 화면 스펙](../spec/client/web-detail.md)의 `표시하는 웹 페이지`). 그런데 스낵바는 화면과 같은 레이어에 그려지므로 이 감춤 판정에 걸리지 않는다. 넓은 창에서 스낵바가 웹 페이지 영역과 겹치면, 겹친 부분이 웹 페이지에 가려진다.

## 지금 처리

대응하지 않는다. 코드와 스펙은 바꾸지 않는다.

- 감춤 판정: `library/webkit/src/commonMain/kotlin/io/github/taetae98coding/diary/library/webkit/WebKitWebViewOverlay.kt`의 `hideWhileCoveredByOverlay`(지금은 `ignoreInputWhileCoveredByOverlay`). 창의 맨 위 semantics 레이어만 본다.
- 웹 표시 수단 배치: `feature/web/ui/src/jvmMain/kotlin/io/github/taetae98coding/diary/feature/web/ui/detail/page/JvmWebViewContent.kt`

스낵바를 웹 페이지 영역 밖으로 옮기는 안과, 스낵바가 보이는 동안 웹 페이지를 감추는 안을 검토했다. 둘 다 데스크톱 한 플랫폼의 표시 제약 때문에 모든 플랫폼의 배치나 동작을 바꾸게 되므로, 툴킷이 겹쳐 그리기를 지원할 때까지 미룬다.

## 해소 방법

Compose Multiplatform을 올릴 때 `SwingPanel` 위에 Compose 내용을 그릴 수 있는지 확인한다. 그릴 수 있으면 다음 순서로 정리한다.

1. 웹 페이지 위에 앱 표시가 열리면 웹 페이지를 감추는 처리를 지운다.
2. 그 정책을 적은 web-detail 스펙과 디자인의 문단도 지운다.
3. 데스크톱 넓은 창에서 스낵바가 웹 페이지 위에 보이는지 실제 앱으로 확인한다.

## 근거

- [Compose Multiplatform Swing interoperability](https://kotlinlang.org/docs/multiplatform/compose-desktop-swing-interoperability.html)
