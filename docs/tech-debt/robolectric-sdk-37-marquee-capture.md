# Robolectric NATIVE 픽셀 테스트를 SDK 36으로 고정함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-06, develop. 2026-12-07 모든 NATIVE 테스트로 넓힘 |
| 기준 | Robolectric 4.18.1, Compose foundation 1.13.0(Compose Multiplatform 1.13.0), SDK 37 |
| 해소 신호 | Robolectric이나 Compose foundation을 올렸을 때. 보고된 이슈는 찾지 못했다(2026-12-06 `gh search issues --repo robolectric/robolectric`) |

## 현상

Compose foundation 1.13의 `basicMarquee`는 내용을 `GraphicsContext.createGraphicsLayer()`로 만든 `GraphicsLayer`에 녹화한 뒤 `drawLayer`로 그린다. Robolectric의 SDK 37 `GraphicsMode.NATIVE`에서는 같은 JVM에서 두 번째로 만든 창부터 이 녹화 레이어가 빈 채로 그려진다.

그래서 `captureToImage()`의 결과에 `basicMarquee` 안쪽의 배경과 글이 모두 빠지고, 창 배경색(`0xFFFAFAFA`)만 남는다. 어느 테스트가 두 번째 창이 되는지는 실행 순서에 달려 있다. 그래서 테스트를 하나만 실행하면 통과하고, 클래스나 모듈 전체를 실행하면 실행 환경에 따라 다른 테스트가 실패한다.

실패한 사례는 다음과 같다.

- 2026-12-06 로컬 전체 테스트: `CalendarTextTest`
- 2026-12-07 PR #13 CI: `TagCardTest`

`CalendarTextTest`에서 원인을 이렇게 좁혔다(2026-12-06).

- 두 NATIVE 테스트를 함께 실행하면 뒤 테스트가 5회 중 5회 실패한다.
- `basicMarquee`를 `graphicsLayer()`, `graphicsLayer(compositingStrategy = Offscreen)`, `clipToBounds()`로 바꾸면 통과한다. 녹화형 `GraphicsLayer`에서만 생긴다.
- SDK 36에서는 통과한다.
- `resetAndroidUiDispatcher()`([디스패처 예약 상태 리셋](robolectric-android-ui-dispatcher-reset.md)), `mainClock.advanceTimeBy`, 노드 단위 `captureToImage()`로는 해소되지 않는다.

`790faf6e3`에서 Robolectric 기본 SDK를 37로 올린 뒤([SDK 36 고정 해제](robolectric-sdk-36-pin.md)) 생겼다. 제품 화면의 동작과는 관계없는 테스트 환경의 문제다.

## 지금 처리

`@GraphicsMode(GraphicsMode.Mode.NATIVE)`를 단 테스트(2026-12-07 기준 21곳)는 모두 같은 자리에 `@Config(sdk = [36])`을 둔다. 클래스에 `@Config(qualifiers = ...)`가 이미 있으면 `sdk = [36]`을 그 안에 더한다.

- marquee를 쓰는 화면이 많고, 어느 테스트가 실패할지는 실행 순서로 정해진다. 그래서 실패한 테스트만 고치지 않고 NATIVE 픽셀 테스트 전체에 적용했다.
- 픽셀을 보지 않는 LEGACY 테스트와 제품 코드는 SDK 37을 그대로 따른다.
- 새 NATIVE 테스트도 같은 고정을 둔다. 절차는 [testcode-wave](../../.claude/skills/testcode-wave/SKILL.md)가 소유한다.

## 해소 방법

1. Robolectric이나 Compose foundation을 올릴 때 NATIVE 테스트의 `sdk = [36]`을 지우고 `./gradlew testAndroidHostTest --rerun`을 두세 번 돌린다.
2. 순서 의존 실패가 없으면 고정과 testcode-wave의 해당 줄을 지우고 이 항목을 `해소`로 바꾼다.

## 근거

- `androidx.compose.foundation.MarqueeModifierNode`(foundation-android 1.13.0)의 `marqueeLayer: GraphicsLayer` 필드와 `ContentDrawScope.record`·`drawLayer` 호출(`javap -c`, 2026-12-06)
- 2026-12-06 `gate.py test`의 `:compose:calendar:testAndroidHostTest` 실패, `rerun-test.sh` 5회 모두 실패
- 2026-12-07 Test run `47668948843`의 `TagCardTest > 태그 카드의 제목 왼쪽 원형 표시에 저장된 컬러를 사용한다`: 기대 색 대신 `0xFFFAFAFA`
