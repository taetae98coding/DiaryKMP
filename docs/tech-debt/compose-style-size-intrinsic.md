# Style의 크기 속성이 intrinsic 측정에 보고되지 않아 크기를 Modifier로 남김

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 보류 |
| 기록 | 2026-12-14, libUpdate. [Compose Styles API 조사](../reference/compose-styles.md)의 `다시 볼 것`을 옮김 |
| 기준 | Compose Multiplatform 1.13.0 |
| 해소 신호 | Style의 크기가 intrinsic 측정에 보고되는 foundation 릴리스. 1.14.0-alpha02부터 `styleable()` 기반 API가 deprecated되고 `styleResolver` 기반 API로 바뀌므로, 새 API에서 다시 확인한다 |

## 현상

`Modifier.styleable { size(...) }`처럼 Style로 준 크기가 intrinsic 측정에 보고되지 않아, `IntrinsicSize`로 측정하는 부모 아래에서 형제가 좁게 측정된다. 공식 가이드는 Style의 목적에 `individual item sizing`을 넣고 있으므로 Styles API가 의도한 경계가 아니라 이 버전 구현의 공백이다.

## 지금 처리

- 크기 속성(`size`, `width`, `height`, `fillMaxWidth`, `fillMaxHeight`)은 Style에 넣지 않고 Modifier로 둔다([compose.md](../../.claude/rules/compose.md)의 `Modifier로 남긴다` 표).
- 해당 컴포넌트: `DiaryColorIndicator`의 크기, `CalendarBarText` 색상 바의 너비와 높이 채움([Compose Styles API 조사](../reference/compose-styles.md)의 `채택하지 않은 것`).

## 해소 방법

1. Compose를 올릴 때 `Modifier.styleable { size(...) }`를 준 노드를 `Modifier.width(IntrinsicSize.Max)`로 감싸 폭이 그대로 보고되는지 확인한다.
2. 보고되면 Modifier로 남긴 크기를 Style로 옮기고, [Compose Styles API 조사](../reference/compose-styles.md)의 `이 버전에서 되지 않는 것`·`채택하지 않은 것`의 해당 줄과 [compose.md](../../.claude/rules/compose.md)의 `Modifier로 남긴다` 표의 크기 줄을 지운다.
3. 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- [Styles in Compose](https://developer.android.com/develop/ui/compose/styles)
- [Compose Styles API 조사](../reference/compose-styles.md) (foundation 1.12.0 소스 기준 조사)
- 2026-12-16 신호 점검: Compose Multiplatform 최신 안정은 1.13.0 그대로다. [Compose Foundation 1.14.0-alpha02](https://developer.android.com/jetpack/androidx/releases/compose-foundation#1.14.0-alpha02) 릴리스 노트에 intrinsic 관련 Style 수정은 없고, 대신 `styleable()` 수정자와 `Style`·`StyleScope` 같은 관련 타입이 deprecated되어 `styleResolver` 수정자 기반 API로 바뀌었다(I54677). `androidx-main`은 2026-12-09 "Revert^2 [Styles API] Remove deprecated styleable() based API and types"로 옛 API를 지웠다. 이 저장소는 `styleable`을 `compose/*` 여러 곳에서 쓰므로 1.14로 올릴 때 Styles API 이행과 함께 이 항목을 다시 본다.
