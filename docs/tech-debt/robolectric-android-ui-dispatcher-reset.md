# Robolectric 테스트 사이에 `AndroidUiDispatcher` 예약 상태를 리플렉션으로 비움

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리) |
| 기준 | Compose UI 1.13.0(`androidxComposeUi`, Compose Multiplatform 1.13.0), Robolectric 4.18.1 |
| 해소 신호 | Compose UI 테스트 규칙이나 Robolectric이 테스트 사이에 `AndroidUiDispatcher.Main`의 예약 상태를 초기화할 때. 또는 Compose를 올려 비공개 필드 이름이 바뀌어 `NoSuchFieldException`이 날 때 |

## 현상

조회 결과는 앱 전체가 공유하는 `AndroidUiDispatcher.Main`으로 화면에 전달된다. Robolectric은 테스트가 끝날 때 메인 Looper 대기열만 비우고, 디스패처는 "이미 예약했다"는 표시(`scheduledTrampolineDispatch`·`scheduledFrameDispatch`)와 앞선 테스트가 남긴 작업을 그대로 들고 있다. 그래서 뒤 테스트의 작업을 다시 예약하지 않아, Pager·Flow 결과를 기다리는 화면 테스트가 전체 실행에서만 실패한다. 같은 현상이 [robolectric#7055](https://github.com/robolectric/robolectric/issues/7055)·[#9043](https://github.com/robolectric/robolectric/issues/9043)에 보고됐지만 두 이슈 모두 근본 수정 없이 닫혔다.

## 지금 처리

- `:compose:testing`의 `compose/testing/src/androidMain/kotlin/io/github/taetae98coding/diary/compose/testing/AndroidUiDispatcherTestReset.kt`에 있는 `resetAndroidUiDispatcher()`가 `AndroidUiDispatcher`의 비공개 필드 `lock`·`toRunTrampolined`·`toRunOnFrame`·`scheduledTrampolineDispatch`·`scheduledFrameDispatch`를 리플렉션으로 열어 비운다. 테스트가 `@Before`에서 부른다.
- 같은 원인을 페이징을 화면 밖에서 미리 불러 두는 방식으로 피하는 테스트도 있다. `feature/contact/ui/src/androidHostTest/kotlin/io/github/taetae98coding/diary/feature/contact/ui/detail/memo/ContactDetailMemoPlaceholderTest.kt`와 `feature/place/ui/src/androidHostTest/kotlin/io/github/taetae98coding/diary/feature/place/ui/detail/memo/PlaceDetailMemoPlaceholderTest.kt`의 `loadedPlaceholderPagingDataFlow()`다. 해소되면 이 두 테스트도 화면이 페이지를 직접 받게 되돌릴 수 있다.
- 선언은 이 파일 하나다. `ComposeTestPrimitivePlugin`이 `:compose:testing`을 적용 모듈의 `androidHostTest`에 넣어 화면 테스트가 이 함수를 부른다.
- 절차는 [testcode-wave](../../.claude/skills/testcode-wave/SKILL.md)의 Robolectric 화면 테스트 항목이 소유한다.

## 해소 방법

1. Compose UI나 Robolectric을 올릴 때 `resetAndroidUiDispatcher()`의 본문을 비우고 `testAndroidHostTest`를 전체로 돌려 순서 의존 실패가 사라졌는지 본다. 2026-12-04 현재 버전에서 확인한 결과는 `근거`에 있다.
2. 사라졌으면 그 파일과 `@Before` 호출을 지우고 testcode-wave의 해당 항목을 지운다. 이 항목의 상태를 `해소`로 바꾼다.
3. Compose를 올린 뒤 `NoSuchFieldException`이나 `ClassCastException`이 나면 새 버전의 `AndroidUiDispatcher` 필드를 확인해 그 파일을 고친다.

## 근거

- `git log -S"scheduledFrameDispatch"`: 도입 `7c3c48e0f`·`711e910b0`(2026-09-26)
- [robolectric#7055](https://github.com/robolectric/robolectric/issues/7055) "Having multiple (many) Jetpack Compose tests causes AppNotIdleException"(2024-10 닫힘), [robolectric#9043](https://github.com/robolectric/robolectric/issues/9043)(닫힘, 남은 `AndroidUiDispatcher$dispatchCallback` 메시지 보고)
- [Robolectric 4.18.1 릴리스 노트](https://github.com/robolectric/robolectric/releases/tag/robolectric-4.18.1)
- 2026-12-04 Robolectric 4.18.1·Compose UI 1.13.0·SDK 37([SDK 고정 해제](robolectric-sdk-36-pin.md) 뒤)에서 18개 파일의 `resetAndroidUiDispatcher()` 본문을 비우고 `./gradlew testAndroidHostTest --continue --rerun`을 돌리자 14개 모듈에서 6941개 중 627개가 실패했다(`feature:routine:ui` 261, `feature:memo:ui` 137, `feature:file:ui` 91 등). 대부분 `ComposeTimeoutException: Condition still not satisfied after 5000 ms`(348)와 `첫 페이지가 준비되지 않았다`(53)처럼 Pager·Flow 결과가 전달되지 않는 실패다. 리셋을 되돌리면 모두 통과한다. #11688의 Choreographer 정리로는 해소되지 않았다.
