# 목록·상세 배치에서 entry의 영역(목록·상세)을 공개 API로 알 수 없음

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-07, taetae98coding/g4-common-ui |
| 기준 | Compose Material3 Adaptive(`adaptive-navigation3`) 1.4.0-alpha01, Navigation 3 1.2.0 |
| 해소 신호 | `ListDetailSceneStrategy`가 entry의 영역을 읽는 공개 API(영역 메타데이터 타입의 공개나 영역을 알려 주는 CompositionLocal)를 내놓는 릴리스. 등록된 이슈는 없다 |

## 현상

목록과 상세를 함께 표시하는 동안 초점이 있던 상세 영역의 화면이 사라지면 목록 화면에 초점을 다시 두려면, entry decorator가 각 entry가 목록 영역인지 상세 영역인지 알아야 한다. 라이브러리는 그 값을 entry의 메타데이터(`ListDetailSceneStrategy.listPane()`·`detailPane()`이 만든 맵)에 담지만, 값의 타입 `ListDetailSceneStrategy.PaneMetadata`를 `internal`로 두어 앱 코드에서 읽을 수 없다.

## 지금 처리

- `compose/core/src/commonMain/kotlin/io/github/taetae98coding/diary/compose/core/scene/ListDetailFocusNavEntryDecorator.kt`의 `NavEntry<*>.listDetailArea()`: 공개 팩토리 `listPane()`·`detailPane()`이 만든 맵의 값과 entry 메타데이터의 값이 같은 타입인지로 영역을 가린다. 타입은 파일 상단의 `listPaneMetadataType`·`detailPaneMetadataType`이 팩토리 결과에서 꺼내 두며, 팩토리가 값 하나만 담은 맵을 돌려준다는 데 기댄다(`values.single()`).

## 해소 방법

1. `jetbrainsComposeMaterial3Adaptive`를 올릴 때 `ListDetailSceneStrategy`에 entry의 영역을 읽는 공개 API가 생겼는지 본다.
2. 생겼으면 `NavEntry<*>.listDetailArea()`을 그 API로 바꾸고 타입 비교를 지운다.
3. 버전만 올렸는데 `listPane()`·`detailPane()`이 값을 둘 이상 담게 되면 `values.single()`이 실패하므로, `compose:core`의 `ListDetailFocusNavEntryDecoratorTest`가 통과하는지로 확인한다.

## 근거

- `adaptive-navigation3` 1.4.0-alpha01의 `ListDetailSceneStrategy.PaneMetadata`를 앱 코드에서 참조하면 `Cannot access 'interface PaneMetadata': it is internal`로 컴파일이 실패한다(2026-12-07 확인).
- [목록 추가 단축키 스펙](../spec/client/list-add-shortcut.md)의 `단축키를 처리하는 화면`
