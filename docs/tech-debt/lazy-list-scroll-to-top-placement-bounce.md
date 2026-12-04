# 맨 위로 돌아간 뒤 첫 스크롤에서 목록이 한 번 튕김

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 보류 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 사용자 결정은 2026-11-13(`iOSScrollTop` 작업, b9242e2ab 머지 때) |
| 기준 | 판단 당시 Compose Multiplatform 1.12.2. 해소를 확인한 버전은 Compose Multiplatform 1.13.0, `androidxComposeUi` 1.13.0 |
| 해소 신호 | `LazyListState.animateScrollToItem`이 끝난 뒤 `animateItem()` 배치 기록을 남기지 않는 Compose foundation 릴리스(관련 내부 버그 b/493183465). Compose Multiplatform 1.13.0에서 확인했다 |
| 해소 | 2026-12-04, updateTechDebt (커밋 전). 코드 변경 없이 Compose Multiplatform 1.13.0 업그레이드로 사라졌다 |

## 현상

iOS에서 상태 표시줄을 눌러 목록이 맨 위로 돌아간 뒤 다시 스크롤하면, 목록이 한 번 튕기듯 움직였다(실기기 iPhone 16 Pro Max, iOS 27.0.1). 같은 `animateScrollToItem(0)`을 쓰는 탭 재선택에도 생길 것으로 봤다(실기기 미확인).

원인은 Compose foundation 1.12였다(1.12.2에서 녹화 측정과 Robolectric 실험으로 확인).

- `animateScrollToItem`은 실행 중 `skipItemPlacementAnimation`을 켜고, `ComposeFoundationFlags.isSkipItemPlacementAnimationFixEnabled`(기본 true, b/493183465)가 켜져 있으면 `LazyListMeasure`가 `itemAnimator.onMeasured`를 건너뛴다.
- 끝의 `snapToItem(0, 0)`은 위치가 이미 같으면 `itemAnimator.reset()`을 부르지 않아, `animateItem()` 기록이 누르기 전(목록 끝) 위치로 남는다.
- 다음 스크롤의 첫 전체 재측정에서 그 차이를 배치 변경으로 보고 위치 애니메이션을 돌린다. LazyGrid·StaggeredGrid에는 이 건너뛰기가 없다.

1.13.0에서는 `ComposeFoundationFlags.isSkipItemPlacementAnimationFixEnabled`가 사라졌다. `LazyListMeasureKt`는 `onMeasured`를 건너뛰지 않고, 건너뛸지를 새 boolean 인자로 넘겨 부른다. Android(`androidx.compose.foundation:foundation-android`)와 데스크톱(`org.jetbrains.compose.foundation:foundation-desktop`, iOS와 같은 non-Android 소스) 바이트코드가 같은 모양이다.

## 지금 처리

코드에 우회를 두지 않았고, 해소에 코드 변경도 필요 없었다. 관련 코드는 `compose/core/src/commonMain/.../systemscroll/`의 `Modifier.systemScroll`과 그것을 쓰는 목록(`MemoList`, `DiaryRefreshableGrid` 등)이다.

## 해소 방법

해소했다. 같은 증상이 다시 보이면 아래 재현으로 확인한다.

1. `compose:core` androidHostTest(Robolectric, SDK 36)에 임시 테스트를 둔다. 높이 600dp `LazyColumn`에 60dp 항목 14개(`key`, `animateItem()`)를 두고 `scrollToItem(13)` 뒤 `animateScrollToItem(0)`을 부른다. 이어 `mainClock.autoAdvance = false`로 두고, 15프레임 동안 프레임마다 `dispatchRawDelta(30f)`를 주며 40프레임에 걸쳐 각 항목의 `getUnclippedBoundsInRoot().top`과 `layoutInfo.visibleItemsInfo[].offset`의 차이를 잰다. 끝난 뒤 처음과 끝 화면에 함께 보이는 항목이 있어야 재현된다. 400dp 목록에 100dp 항목을 두면 겹치는 항목이 없어 1.12에서도 0이 나온다.
2. 데스크톱은 `compose:core` jvmTest에 임시로 `org.jetbrains.compose.ui:ui-test`와 `skiko-awt-runtime-macos-arm64`를 더하고, 같은 절차를 `runComposeUiTest`로 잰다.
3. 차이가 0이 아니면 이 항목을 다시 연다. 끝나면 임시 테스트와 의존성을 지운다.

## 근거

- 2026-11-13 실기기 녹화(`ffmpeg -fps_mode passthrough`로 카드 위치 추적): 4.983초에 목록이 382px 건너뛰고 되돌아옴
- Robolectric 실험(1.12.2): 그대로 368dp→18dp, 플래그 끔 0, `scrollToItem(0)` 0, 300개 목록(100개 넘게 떨어져 순간 이동하면 reset) 0
- 2026-12-04 재측정(위 `해소 방법` 1·2의 절차)
  - Android Robolectric: androidx foundation 1.12.1로 강제한 대조군은 최대 344dp(첫 프레임 336~344dp에서 25프레임에 걸쳐 0으로 줄어듦), 1.13.0은 40프레임 내내 0
  - 데스크톱: Compose Multiplatform foundation 1.12.2로 강제한 대조군은 최대 160dp, 1.13.0은 0
- `foundation-android` 1.12.1·1.13.0, `foundation-desktop` 1.12.2·1.13.0의 `ComposeFoundationFlags`·`LazyListMeasureKt` 바이트코드(`javap`, 2026-12-04 확인)
- iOS 실기기·시뮬레이터에서 상태 표시줄 탭 뒤 첫 스크롤은 다시 확인하지 않았다. iOS는 데스크톱과 같은 non-Android foundation 소스로 빌드되므로 데스크톱 측정 결과로 판정했다
