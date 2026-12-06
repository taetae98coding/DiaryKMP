# navigation3의 `rememberNavBackStack`이 요소 타입을 `NavKey`로 고정함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리) |
| 기준 | Navigation 3(`androidxNavigation3`·`jetbrainsNavigation3`) 1.2.0 |
| 해소 신호 | navigation3 runtime이 요소 타입을 받는 `rememberNavBackStack` 오버로드를 추가하는 릴리스. 1.3.0-alpha06에도 `NavBackStack<NavKey>`를 돌려주는 시그니처뿐이다(2026-12-04 확인) |

## 현상

`rememberNavBackStack(configuration, vararg elements: NavKey)`는 `NavBackStack<NavKey>`를 돌려준다. 앱은 화면 키(`ScreenNavKey`)만 담는 백스택이 필요한데, 공개 함수로는 요소 타입을 좁힐 수 없다.

## 지금 처리

`app/shared/src/commonMain/kotlin/io/github/taetae98coding/diary/app/shared/navigation/RememberScreenNavBackStack.kt`의 `rememberScreenNavBackStack`이 같은 구현(`rememberSerializable` + `NavBackStackSerializer(PolymorphicSerializer(ScreenNavKey::class))`)을 `ScreenNavKey`로 좁혀 직접 둔다.

## 해소 방법

1. navigation3를 올릴 때 `navigation3-runtime`의 `RememberNavBackStack.kt`에 타입 파라미터를 받는 오버로드가 생겼는지 본다.
2. 생겼으면 `rememberScreenNavBackStack`을 지우고 호출부를 그 오버로드로 바꾼다. 코드 주석도 함께 지운다.
3. 백스택 복원 테스트(`app:shared`의 내비게이션 테스트)가 통과하는지 확인하고 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- `androidx.navigation3:navigation3-runtime-desktop` 1.2.0, 1.3.0-alpha06 sources의 `commonMain/androidx/navigation3/runtime/RememberNavBackStack.kt`
- 2026-12-04 신호 점검: androidx navigation3 최신은 1.3.0-alpha06, JetBrains `navigation3-ui` 최신은 1.2.0이다.
