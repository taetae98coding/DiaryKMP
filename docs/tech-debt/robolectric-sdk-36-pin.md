# Robolectric 테스트를 SDK 36으로 고정함

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 보류 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리) |
| 기준 | Robolectric 4.18.1, `BuildLogic.TARGET_SDK`·`COMPILE_SDK` 37 |
| 해소 신호 | Robolectric이 SDK 37을 지원하는 릴리스. [4.17](https://github.com/robolectric/robolectric/releases/tag/robolectric-4.17)에서 이미 지원("Robolectric 4.17 supports SDK 37") |
| 해소 | 2026-12-04, updateTechDebt (커밋 전) |

## 현상

앱의 `targetSdk`·`compileSdk`는 처음부터 37(`build-logic/.../BuildLogic.kt`)인데, 첫 Robolectric 테스트를 쓴 2026-07(카탈로그 Robolectric 4.16.1)에는 Robolectric이 SDK 37을 지원하지 않았다. 그래서 모든 Robolectric 테스트 클래스에 `@Config(sdk = [36])`을 붙여 SDK 36에서 돌리기 시작했고, 이후 테스트도 같은 모양을 따랐다. 앱이 실제로 겨냥하는 SDK 37의 동작(예: Android 17의 lock-free `MessageQueue`)은 host test에서 확인하지 않았다.

## 지금 처리

없음. 783개 테스트 파일의 클래스·메서드 `@Config`에서 `sdk = [36]`을 지웠다. `qualifiers`·`application`만 남은 `@Config`는 그대로 두고, `sdk`만 있던 `@Config`와 쓰지 않게 된 `import org.robolectric.annotation.Config`는 지웠다.

SDK를 한 곳에 적지 않고 Robolectric의 기본값을 따른다. `robolectric.properties`나 `build-logic`의 테스트 옵션을 두지 않았다. KMP Android 라이브러리 모듈(`feature:qr:ui`)의 테스트에서 `Build.VERSION.SDK_INT`가 37인 것을 확인했다. Now in Android도 대부분의 Robolectric 테스트는 기본값을 따르고, targetSdk(36)보다 낮춰야 하는 모듈과 클래스에만 `robolectric.properties`(`sdk = 35`, `app`의 `testDemo`·`core:designsystem`)나 `@Config(sdk = [35])`(`InterestsListDetailScreenTest`)를 둔다(2026-12-04 확인). 우리는 낮출 곳이 남지 않았다.

SDK 37로 옮기며 고친 테스트는 다음뿐이다.

- `feature/timetable/ui/src/androidHostTest/.../CalendarTimetableScreenDDayTest.kt`의 `디데이를 길게 눌렀다 떼면 누르기 전과 같은 화면이다`. SDK 37의 Robolectric은 `GraphicsMode.NATIVE`에서 플랫폼 ripple을 그리는데, ripple이 사라지는 애니메이션이 Compose 테스트 시계가 아니라 실제 시간을 따라가 뗀 직후의 캡처에 실행마다 다른 크기의 원이 남았다(바뀐 픽셀 1066개 등). SDK 36에서는 ripple이 그려지지 않았다. 이 테스트는 남은 선택이 없는지를 보므로 이 테스트만 `LocalRippleConfiguration`을 `null`로 제공해 눌림 효과를 비교에서 뺐다.

## 해소 방법

해소했다. `BuildLogic`의 `TARGET_SDK`·`COMPILE_SDK`를 올릴 때 Robolectric의 `DefaultSdkProvider`가 그 SDK를 갖고 있는지와, 테스트의 `Build.VERSION.SDK_INT`가 함께 바뀌는지 확인한다. 지원하지 않는 SDK가 기본값이 되면 테스트가 시작하지 못하므로 그때는 이 항목을 다시 열고 한 곳(`robolectric.properties`)에서 낮춘다.

## 근거

- `git log -S"@Config(sdk = [36])"`: 첫 도입 `1727f155d`(2026-07-26, 로그인 화면), 당시 카탈로그 `robolectric = "4.16.1"`(`276d345d6`)
- [Robolectric 4.17 릴리스 노트](https://github.com/robolectric/robolectric/releases/tag/robolectric-4.17)
- `robolectric-4.18.1.jar`의 `org.robolectric.plugins.DefaultSdkProvider` 상수(SDK 24~37, 2026-12-04 확인)
- 2026-12-04 `./gradlew testAndroidHostTest --continue --rerun`(SDK 37, 28분 42초): 실패는 위 타임테이블 테스트와 `feature:web:ui`의 `WebDetailMemoPlaceholderTest` 둘뿐이었다. 뒤 테스트는 `asSnapshot`의 5초 시간 제한에 걸린 것으로, 단독 실행에서는 통과했다.
- 고친 뒤(JVM 인자 제거 포함) 같은 명령을 다시 돌려 6941개 모두 통과했다(2026-12-04).
