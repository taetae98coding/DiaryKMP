# 목록·상세 배치의 상세 placeholder를 entry decorator가 감싸지 않음

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 코드의 `FIXME`로 남아 있던 것 |
| 기준 | Compose Material3 Adaptive(`adaptive-navigation3`) 1.4.0-alpha01, Navigation 3 1.2.0 |
| 해소 신호 | `ListDetailSceneStrategy`의 detail placeholder가 `NavEntry`와 같은 decorator 범위(저장 상태, ViewModelStore, 결과 버스)를 받는 릴리스. 등록된 이슈는 없다. androidx 쪽은 1.4.0-alpha03(2026-10-07)까지 릴리스 노트에 해당 변경이 없고, `androidx-main`의 공개 API(`api/current.txt`)도 같다(2026-12-16 확인) |

## 현상

`ListDetailSceneStrategy`의 상세 placeholder는 `NavEntry`가 아니어서 `NavDisplay`의 entry decorator가 감싸지 않는다. 그대로 두면 placeholder에 놓인 화면은 다음이 어긋난다.

- 저장 상태가 placeholder가 화면에서 빠질 때 사라진다.
- ViewModel이 앱 전체 범위(가장 바깥 `ViewModelStoreOwner`)에 남는다.
- entry decorator가 주는 결과 버스(`LocalResultEventBus`)를 받지 못한다.

## 지금 처리

- `compose/core/src/commonMain/kotlin/io/github/taetae98coding/diary/compose/core/scene/ListDetailPlaceholderStateHolder.kt`: 목록 entry의 contentKey마다 placeholder 전용 저장 상태와 ViewModelStore를 두고, 목록 entry가 back stack에서 빠질 때 decorator(`rememberListDetailPlaceholderNavEntryDecorator`)가 비운다.
- 같은 파일의 `PlaceholderStateProvider`: `ListDetailFocusNavEntryDecorator`가 entry마다 하는 초점 추적(초점이 있던 상세 영역 화면이 사라지면 목록에 초점을 다시 두는 일)을 placeholder에도 한다.
- `app/shared/src/commonMain/kotlin/io/github/taetae98coding/diary/app/shared/navigation/AppNavigation.kt`: `NavDisplay` 위에서 결과 버스와 `LocalListDetailPlaceholderStateHolder`를 한 번 더 제공한다.
- 각 feature의 목록·상세 placeholder 테스트(`*ListDetailPlaceholderTest` 등)가 이 범위에 기대고 있다.

## 해소 방법

1. `jetbrainsComposeMaterial3Adaptive`를 올릴 때 `ListDetailSceneStrategy`·`listDetailPlaceholder`(KDoc 포함)가 placeholder에 entry decorator를 적용하는지 본다.
2. 적용하면 `ListDetailPlaceholderStateHolder.kt`와 그 decorator, `AppNavigation`의 추가 제공과 `FIXME` 주석을 지운다. `ListDetailFocusNavEntryDecorator`는 holder 대신 자기 상태를 갖게 바꾸고, placeholder의 초점 추적은 decorator가 맡게 한다.
3. `compose:core`의 `ListDetailPlaceholderStateHolderTest`를 지우고, feature의 placeholder 테스트(`MemoListDetailPlaceholderTest` 등)와 `app:shared`의 `TagRoutineFinishedListDetailPaneTest`가 그대로 통과하는지 본다. 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- `ListDetailSceneStrategy.listPane()`의 `detailPlaceholder` KDoc: "Note that this content does not receive the same scoping mechanisms as a full-fledged [NavEntry]." ([androidx 소스](https://github.com/androidx/androidx/blob/1fa955064d00cb5f6bd5f634e56b3977685213d0/compose/material3/adaptive/adaptive-navigation3/src/commonMain/kotlin/androidx/compose/material3/adaptive/navigation3/ListDetailSceneStrategy.kt#L232-L234), JetBrains 포크 `jb-main`도 같다)
- [Compose Material3 Adaptive 릴리스 노트](https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive?hl=en)(2026-12-04 확인, 1.4.0-alpha03까지 placeholder 관련 변경 없음)
- 2026-12-04 신호 점검: androidx `adaptive-navigation3` 최신 1.4.0-alpha03, JetBrains `org.jetbrains.compose.material3.adaptive:adaptive-navigation3` 최신 1.4.0-alpha01이다.
- 2026-12-16 신호 점검: JetBrains `adaptive-navigation3` 최신은 여전히 1.4.0-alpha01, androidx 최신은 1.4.0-alpha03이다. `androidx-main`의 `compose/material3/adaptive/adaptive-navigation3` 마지막 변경(2026-11-06 "Flip restricted API surface labels")까지 `listPane(sceneKey, detailPlaceholder)`의 placeholder는 `ThreePaneScaffoldScope` 람다 그대로다.
- 2026-12-16 해소, checkTechDebt: 라이브러리 버그가 아니라 KDoc에 명시된 API 계약이어서 고쳐질 릴리스를 기다릴 대상이 아니다. 사용자가 제약을 인지하기로 하고 `AppNavigation.kt`의 `FIXME` 주석을 지웠다. placeholder 전용 범위(`ListDetailPlaceholderStateHolder`)는 계약을 따르는 정상 구현으로 남는다. 라이브러리가 placeholder에도 decorator 범위를 주게 바뀌면 위 `해소 방법`대로 걷어낸다.
