# Kotlin 2.5 문법을 포맷·정적 분석 도구가 파싱하지 못함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 보류 |
| 기록 | 2026-12-03, `advanced-kotlin-feature` 브랜치(Kotlin 2.5.0 업그레이드) |
| 기준 | Kotlin 2.5.0, spotless 8.12.0(기본 ktlint 1.8.0), detekt 2.0.0-alpha.8 |
| 해소 신호 | spotless가 ktlint 2.x를 지원하는 릴리스([diffplug/spotless#3207](https://github.com/diffplug/spotless/pull/3207)), [detekt/detekt#9744](https://github.com/detekt/detekt/issues/9744) 해결(companion block 테스트를 켜는 [detekt/detekt#9975](https://github.com/detekt/detekt/issues/9975)와 함께 본다) |

## 현상

다음 두 문법은 Kotlin 2.5.0 컴파일러가 받지만(companion block은 `build-logic`에서 `-Xcompanion-blocks-and-extensions`로 켜 둠) 도구가 처리하지 못해 `gate`의 포맷·정적 분석 단계가 실패한다.

| 문법 | ktlint 1.8.0 | detekt 2.0.0-alpha.7 |
| --- | --- | --- |
| 이름 기반 구조 분해 `{ (val sort) -> }` | `Expecting an expression`으로 파싱 실패 | 통과 |
| companion block `companion { private const val KEY_SORT = ... }` | 파싱 실패 | `VariableNaming`·`EmptyClassBlock` 오탐(#9744) |

- ktlint 2.0.0-ALPHA-5(Kotlin 2.5.0-RC2로 빌드)는 두 문법을 모두 파싱한다. 하지만 ktlint 2.x는 Maven 좌표(`com.pinterest.ktlint` → `io.github.ktlint.core`)가 바뀌었고 spotless의 `KtLintStep`이 옛 좌표를 고정해 두어 지정할 수 없다([diffplug/spotless#3156](https://github.com/diffplug/spotless/issues/3156)).
- detekt는 메인테이너가 Kotlin 2.5 업그레이드 뒤에 #9744를 고치겠다고 했다. `VariableNaming.variablePattern`을 넓혀 허용하면 저장소의 모든 변수에 대문자 이름이 허용되어 택하지 않았다.

## 지금 처리

- [kotlin.md](../../.claude/rules/kotlin.md)의 `도구가 파싱하지 못하는 문법`이 두 문법을 쓰지 않게 한다.
- 이름 기반 구조 분해 대신 data class를 프로퍼티로 읽도록 바꿨다(`{ (sort) -> }` → `{ uiState -> uiState.sort }`, `feature/tag/ui`·`feature/playlist/ui`·`feature/web/ui`의 ViewModel 13개 파일 14곳, `QrAddScreenRetentionTest` 3곳).
- companion block으로 옮길 후보는 상수·팩토리만 담은 `private companion object { const val KEY_... }` 22곳이다(`ListSortState.kt` 등 `feature`·`compose`).

## 해소 방법

두 도구가 모두 지원하는 버전이 나오면 다음을 한다.

1. spotless의 `ktlint(...)` 버전과 detekt 버전을 올린다. ktlint 2.x는 규칙 이름이 일부 바뀌었으므로(`no-semi` → `semicolon` 등) `.editorconfig`의 `ktlint_standard_*` 키가 아직 유효한지 확인한다.
2. 이름 기반 구조 분해가 필드 순서 의존을 없애는 자리에 적용할지 정한다. 지금은 프로퍼티 읽기로 이미 순서 의존이 없으므로 필수는 아니다.
3. 위 22곳의 companion object를 companion block으로 옮긴다. 확장 멤버를 담은 companion(`COMPANION_BLOCK_MEMBER_EXTENSION`), Metro `@Provides`, `MethodHandles.lookup()`을 쓰는 companion은 옮기지 않는다.
4. kotlin.md의 `도구가 파싱하지 못하는 문법` 절을 지우거나 고치고, 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- [ktlint 2.0.0-ALPHA-5](https://github.com/ktlint/ktlint/releases/tag/2.0.0-ALPHA-5): jar CLI로 두 문법을 위반 없이 파싱하는 것을 확인(2026-12-03)
- [detekt/detekt#9614](https://github.com/detekt/detekt/issues/9614): 2.4.20을 건너뛰고 2.5.0으로 올린다는 메인테이너 답변
- 2026-12-04 신호 점검: spotless 최신 8.12.0, diffplug/spotless#3207·#3156 열림, detekt 최신 2.0.0-alpha.7, detekt/detekt#9888·#9744 열림, ktlint 최신 2.0.0-ALPHA-5다.
- 2026-12-14 신호 점검: ktlint 2.0.0 정식이 나왔지만(group `io.github.ktlint`) spotless 최신 8.12.0은 지원하지 않는다(#3207 열림). detekt 2.0.0-alpha.8이 Kotlin 2.5.0 Analysis API로 빌드됐다(#9888 병합). companion block 오탐 #9744는 열려 있다.
