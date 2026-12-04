# 테스트의 `ExperimentalCoroutinesApi` opt-in 경고

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 수용한 경고 |
| 기록 | 2026-12-03, `advanced-kotlin-feature` 브랜치(Kotlin 2.5.0 업그레이드 중 발견) |
| 기준 | Kotlin 2.5.0, kotlinx-coroutines 1.11.0 |
| 해소 신호 | 경고 정리 작업을 요청받을 때, 또는 `kotlinx-coroutines-test`가 해당 API를 안정화할 때 |

## 현상

테스트 코드가 `runCurrent`·`advanceUntilIdle` 같은 `ExperimentalCoroutinesApi` API를 opt-in 없이 써서 컴파일 경고가 약 110건 난다. `feature:calendar:ui`, `feature:core`, `feature:account:ui`, `compose:credential`의 jvmTest·androidHostTest에 몰려 있다. 반환값 검사와는 관계없다.

## 지금 처리

Kotlin 2.5.0 기능 적용 범위가 아니어서 손대지 않았다.

## 해소 방법

[kotlin.md](../../.claude/rules/kotlin.md)의 `실험적 API Opt-in`대로 쓰는 파일 상단에 `@file:OptIn(ExperimentalCoroutinesApi::class)`를 단다. 모듈마다 컴파일러 옵션으로 켜면 그 규칙과 어긋나므로 쓰지 않는다. 처리하면 모듈 테스트를 `--rerun`으로 다시 컴파일해 경고가 0건인지 확인한다(빌드 캐시에서 가져온 태스크는 경고를 출력하지 않는다).
