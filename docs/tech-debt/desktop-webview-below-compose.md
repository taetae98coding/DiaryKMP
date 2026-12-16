# 데스크톱 웹뷰를 Compose 아래에 그리고 입력 대상만 따로 고름

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-16, mapOverlay |
| 기준 | Compose Multiplatform 1.13.0, skiko 0.156.1, JDK 25(Metal) |
| 해소 신호 | Compose Desktop이 AppKit 뷰(NSView)를 Compose의 그리기 순서와 입력 판정 안에 두는 interop을 제공 |

## 현상

데스크톱의 지도와 WebDetail 웹 페이지는 WKWebView를 창의 contentView(AWTView)에 하위 뷰로 붙여 그린다. Compose(Skia)는 같은 contentView 레이어의 형제 sublayer(`AWTMetalLayer`)에 그려지므로, 그대로 두면 나중에 붙은 웹뷰가 Compose 위에 그려져 같은 창의 다이얼로그, 팝업, 스낵바를 가린다. `SwingPanel`과 interop blending은 Swing이 그리는 컴포넌트만 다루고, AppKit이 직접 그리는 웹뷰의 순서는 바꾸지 못한다.

이를 피하려고 웹뷰 레이어를 Skia 레이어 아래에 두고, 마우스 입력의 대상은 AppKit의 뷰 계층이 정하므로 따로 고른다. 그 결과 다음이 남는다.

- 앱의 표시(다이얼로그, Bottom Sheet, 메뉴, 설명 말풍선)가 웹뷰 위에 열린 동안에는 웹뷰 영역 전체의 입력을 Compose로 넘긴다. 말풍선처럼 작은 표시가 열려도 그동안 웹뷰 전체가 입력을 받지 않는다.
- 같은 레이어에서 웹뷰 위에 그린 Compose 내용은 `Modifier.nativeViewInputOverlay()`를 단 요소(지도 제공자 전환 컨트롤, WebDetail 넓은 창의 스낵바)만 그 자리의 마우스 입력을 받는다. 달지 않은 요소는 웹뷰 위에 보여도 그 자리의 입력을 웹뷰가 받으므로, 웹뷰 위에 겹치는 요소를 새로 두면 같이 달아야 한다.
- 마우스 커서 모양과 웹 페이지의 호버 표시는 `hitTest:`가 아니라 웹뷰의 추적 영역이 정하므로, 표시한 요소 위에서도 웹뷰가 정한 커서가 보일 수 있다.

## 지금 처리

- 웹뷰 레이어의 zPosition을 낮춰 Skia 레이어 아래에 둔다: `library/webkit/src/commonMain/kotlin/io/github/taetae98coding/diary/library/webkit/WebKitWebViewBridge.kt`의 `placeBelowCompose`
- Compose가 `SwingPanel` 자리를 투명하게 비우도록 interop blending을 켠다: `app/jvm/src/commonMain/kotlin/io/github/taetae98coding/diary/JvmApp.kt`
- WKWebView 하위 클래스가 `hitTest:`에서 nil을 돌려 입력을 Compose로 넘기고, 웹뷰가 쥔 키보드 초점을 contentView로 옮긴다: `library/webkit/src/commonMain/kotlin/io/github/taetae98coding/diary/library/webkit/WebKitInputPassThrough.kt`
- 웹뷰보다 위에 Compose 레이어가 열렸는지 판정: `library/webkit/src/commonMain/kotlin/io/github/taetae98coding/diary/library/webkit/WebKitWebViewOverlay.kt`의 `ignoreInputWhileCoveredByOverlay`
- 같은 레이어에서 웹뷰 위에 그린 요소의 영역을 소속 레이어와 함께 창 단위로 모으고, 웹뷰가 자기와 같은 레이어의 영역 안의 점에서 입력을 넘긴다: `compose/core/src/commonMain/kotlin/io/github/taetae98coding/diary/compose/core/interop/NativeViewInputOverlayRegistry.kt`의 `nativeViewInputOverlay`, `compose/core/src/jvmMain/kotlin/io/github/taetae98coding/diary/compose/core/interop/NativeViewInputOverlays.kt`, `library/webkit/src/commonMain/kotlin/io/github/taetae98coding/diary/library/webkit/WebKitInputRoute.kt`

## 해소 방법

Compose Multiplatform을 올릴 때 AppKit 뷰를 Compose의 그리기 순서와 입력 판정 안에 두는 interop이 생겼는지 확인한다. 생겼으면 다음 순서로 정리한다.

1. 웹뷰를 그 interop으로 옮기고 `placeBelowCompose`, `WebKitInputPassThrough`, `WebKitInputRoute`, `WebKitInputOverlay`, `WebKitWebViewOverlay.kt`를 지운다.
2. `nativeViewInputOverlay`와 그 사용처, `ProvideNativeViewInputOverlays`와 `NativeViewInputTarget`을 지운다.
3. [DiaryMap 컴포넌트 스펙](../spec/client/diary-map.md)의 `지도 위에 겹치는 앱 표시`와 [WebDetail 화면 스펙](../spec/client/web-detail.md)의 `표시하는 웹 페이지`에서 데스크톱만 다른 문단을 다시 본다.
4. 데스크톱에서 지도·웹 페이지 위의 다이얼로그, 팝업, 스낵바, 지도 제공자 전환 컨트롤이 보이고 입력을 받는지 실제 앱으로 확인한다.

Compose나 skiko를 올릴 때 Skia 레이어가 contentView 레이어의 sublayer가 아니게 되거나 interop blending이 투명한 자리를 남기지 않게 되면 웹뷰가 보이지 않거나 다시 위로 올라온다. 지도 화면에서 다이얼로그를 열어 확인한다.

## 근거

- [Compose Multiplatform Swing interoperability](https://kotlinlang.org/docs/multiplatform/compose-desktop-swing-interoperability.html)
- 2026-12-16 실측(Compose 1.13.0, JDK 25 Metal): contentView 레이어(`MTLLayer`)의 sublayer는 `AWTMetalLayer`(Skia, 불투명 아님), 웹뷰의 `NSViewBackingLayer` 순서다. 웹뷰 레이어 zPosition을 -1로 두면 다이얼로그·스크림·팝업·같은 레이어 Compose 내용이 웹 페이지 위에 보인다. interop blending을 끄면 다이얼로그가 보이지 않는다. `compose.layers.type=WINDOW`는 다이얼로그를 열 때 `Can't represent a width of 1073790976 ... in Constraints` 오류로 실패하고 팝업이 보이지 않는다.
