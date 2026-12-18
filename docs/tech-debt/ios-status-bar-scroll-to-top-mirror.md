# iOS 상태 표시줄 누름을 받으려고 Compose 본문마다 대신 받을 스크롤 뷰를 붙임

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 보류 |
| 기록 | 2026-12-07, taetae98coding/g4-common-ui. 2026-12-18 checkTechDebt에서 해소 |
| 기준 | Compose Multiplatform 1.13.0 |
| 해소 신호 | Compose Multiplatform이 iOS에서 Compose 스크롤 영역을 상태 표시줄 누름(`scrollsToTop`) 대상에 올리거나, 화면 위에 다이얼로그·Bottom Sheet·메뉴가 떠 있는지 알려 주는 공개 수단을 제공 |

## 현상

iOS는 상태 표시줄 누름을 `UIScrollView`에만 전달하는데, Compose Multiplatform의 스크롤 영역은 `UIScrollView`가 아니어서 [맨 위로 돌아가기 스펙](../spec/client/scroll-to-top.md)의 조작을 받지 못한다. 또 Compose는 화면 위에 다이얼로그·Bottom Sheet·메뉴가 떠 있는지를 그 아래 화면에 알려 주지 않는다.

## 지금 처리

- `compose/core/src/iosMain/kotlin/io/github/taetae98coding/diary/compose/core/systemscroll/SystemScrollTarget.kt`: 본문마다 높이 0인 `UIScrollView`를 붙이고, 자리와 맨 위 여부를 Compose 본문과 같게 맞춰 iOS가 고르게 한다.
- 같은 파일의 `isUnderOverlay`: first responder가 루트 화면 밖에 있으면 Compose 창이 떠 있는 것으로 추정한다. Compose가 창을 루트 화면의 형제로 붙이고 first responder를 가져가는 내부 구조에 기댄다.
- `compose/core/src/iosMain/kotlin/io/github/taetae98coding/diary/compose/core/systemscroll/SystemScroll.ios.kt`: 본문에 붙이는 `Modifier.systemScroll`의 iOS 구현. Android와 데스크톱 구현(`androidJvmMain`)은 아무것도 하지 않는다.

## 해소 방법

신호가 오면 대신 받을 스크롤 뷰와 first responder 추정을 지우고 Compose가 제공하는 수단으로 바꾼다. Compose Multiplatform을 올릴 때마다 iPhone에서 다이얼로그를 띄운 채 상태 표시줄을 눌러 본문이 돌아가지 않는지, 탭 바가 대신 받을 스크롤 뷰를 따라 움직이지 않는지 확인한다.

## 근거

- [scrollsToTop – Apple Developer](https://developer.apple.com/documentation/uikit/uiscrollview/scrollstotop)
- 2026-12-16 신호 점검: Compose가 상태 표시줄 누름을 지원해 달라는 [CMP-4187](https://youtrack.jetbrains.com/issue/CMP-4187)은 2026-11-28 `As designed`로 닫혔다. 화면에 스크롤 영역이 여럿일 때 대상을 고르려면 API 변경이 필요해 미뤘다며, 앱이 숨긴 `UIScrollView`를 두고 `scrollViewShouldScrollToTop`을 처리하라고 안내한다([KotlinConf 앱의 `ScrollToTopHandler.kt`](https://github.com/JetBrains/kotlinconf-app/blob/main/shared/src/iosMain/kotlin/org/jetbrains/kotlinconf/ScrollToTopHandler.kt)). 대신 받을 스크롤 뷰는 Compose가 권하는 방식과 같으므로 앞 신호는 가까운 시일에 오지 않는다. 다이얼로그·Bottom Sheet·메뉴가 떠 있는지 알려 주는 공개 수단도 [최신 릴리스](https://github.com/JetBrains/compose-multiplatform/releases) 1.13.0(카탈로그와 같음)까지 없어 `isUnderOverlay`의 추정은 그대로 둔다.
- 2026-12-18 해소: CMP-4187이 `As designed`로 닫혀 대신 받을 스크롤 뷰가 Compose가 권하는 영구 방식이 되었으므로 부채로 두지 않기로 사용자가 결정했다. 코드는 그대로 두며, `isUnderOverlay`가 Compose 창 구조에 기댄다는 점은 Compose Multiplatform을 올린 뒤 다이얼로그를 띄운 채 상태 표시줄을 눌러 본문이 돌아가면 이 항목을 다시 연다.
