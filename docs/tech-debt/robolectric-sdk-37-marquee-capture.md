# Robolectric SDK 37에서 `basicMarquee` 픽셀 테스트를 SDK 36으로 고정함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-06, develop |
| 기준 | Robolectric 4.18.1, Compose foundation 1.13.0(Compose Multiplatform 1.13.0), SDK 37 |
| 해소 신호 | Robolectric이나 Compose foundation을 올렸을 때. 보고된 이슈는 찾지 못했다(2026-12-06 `gh search issues --repo robolectric/robolectric`) |

## 현상

Compose foundation 1.13의 `basicMarquee`는 내용을 `GraphicsContext.createGraphicsLayer()`로 만든 `GraphicsLayer`에 녹화한 뒤 `drawLayer`로 그린다. Robolectric의 SDK 37 `GraphicsMode.NATIVE`에서는 같은 JVM에서 두 번째로 만든 창부터 이 녹화 레이어가 빈 채로 그려진다. 그래서 `captureToImage()`의 결과에 `basicMarquee` 안쪽의 배경과 글이 모두 빠지고, 창 배경색(`0xFFFAFAFA`)만 남는다. 테스트를 하나만 실행하면 통과하고 클래스 전체를 실행하면 실패해서, 전체 테스트에서만 드러난다.

다음처럼 확인했다(2026-12-06).

- `CalendarTextTest`의 NATIVE 픽셀 테스트 두 개를 함께 실행하면 뒤 테스트가 항상 실패한다. 5회 다시 실행해 5회 모두 실패했다.
- `basicMarquee`를 `graphicsLayer()`, `graphicsLayer(compositingStrategy = Offscreen)`, `clipToBounds()`로 바꾸면 통과한다. 녹화형 `GraphicsLayer`에서만 생긴다.
- 같은 테스트를 SDK 36으로 실행하면 통과한다.
- `resetAndroidUiDispatcher()`([디스패처 예약 상태 리셋](robolectric-android-ui-dispatcher-reset.md)), `mainClock.advanceTimeBy`, 노드 단위 `captureToImage()`로는 해소되지 않는다.

`790faf6e3`에서 Robolectric 기본 SDK를 37로 올린 뒤([SDK 36 고정 해제](robolectric-sdk-36-pin.md)) 생겼다. 제품 화면의 동작과는 관계없는 테스트 환경의 문제다.

## 지금 처리

`compose/calendar/src/androidHostTest/.../text/CalendarTextTest.kt`의 NATIVE 픽셀 테스트 두 개(`지정한 배경색 위에 글이 표시된다`, `배경색을 지정하지 않으면 화면 기본 글자색을 배경색으로 사용한다`)만 `@Config(sdk = [MARQUEE_CAPTURE_SDK])`(36)로 실행한다. 같은 클래스의 다른 테스트와 제품 코드는 SDK 37을 그대로 따른다.

## 해소 방법

1. Robolectric이나 Compose foundation을 올릴 때 두 테스트의 `@Config`를 지우고 `./gradlew :compose:calendar:testAndroidHostTest --rerun`을 돌린다.
2. 통과하면 `@Config`, `MARQUEE_CAPTURE_SDK`와 그 주석, `import org.robolectric.annotation.Config`를 지우고 이 항목의 상태를 `해소`로 바꾼다.
3. 다른 모듈에서 `basicMarquee` 안쪽을 픽셀로 비교하는 NATIVE 테스트가 같은 방식으로 실패하면 이 항목에 위치를 더한다.

## 근거

- `androidx.compose.foundation.MarqueeModifierNode`(foundation-android 1.13.0)의 `marqueeLayer: GraphicsLayer` 필드와 `ContentDrawScope.record`·`drawLayer` 호출(`javap -c`, 2026-12-06)
- 2026-12-06 `gate.py test`의 `:compose:calendar:testAndroidHostTest` 실패, `rerun-test.sh` 5회 모두 실패
