# ProjectGuard가 경로를 앞부분 일치로만 비교해 모듈 종류를 경로에서 계산함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-15, modulization |
| 기준 | ProjectGuard 1.0.0-rc03(`projectGuard`) |
| 해소 신호 | 경계가 있는 경로 매칭(glob, 정규식, 접미사)을 지원하는 ProjectGuard 릴리스([ProjectGuard#51](https://github.com/rubensousa/ProjectGuard/issues/51) 정규식 지원 요청) |

## 현상

ProjectGuard는 규칙의 모듈 경로와 허용·금지 경로를 `startsWith`로만 비교한다. 구분자(`:`) 경계를 보지 않고 와일드카드와 정규식을 받지 않는다. 그래서 `:core:*:api`, `:core:*:impl`, `:feature:*:api`, `:feature:*:ui`, `:logger:*:api`, `:logger:*:impl`처럼 뒷부분으로 갈리는 모듈 종류를 한 줄로 가리킬 수 없고, `:library:kotlin`은 `:library:kotlinx-datetime`에도 맞는다. 규칙의 대상 경로에 맞는 모듈이 없어도 알리지 않는다.

## 지금 처리

루트 `build.gradle.kts`의 `projectGuard` 블록이 다음을 한다.

- `subprojects` 가운데 build 파일이 있는 프로젝트의 경로를 모아(`modulePaths`) 앞부분과 뒷부분으로 종류별 모듈을 고르고(`modulesIn`), 모듈마다 규칙을 만든다. 도입할 때 모듈 177개에서 `restrictModule` 94개, `restrictDependency` 45개가 만들어졌다.
- 그룹은 `:data:`처럼 끝에 `:`을 붙여 `:data-x` 같은 경로가 섞이지 않게 한다.
- 규칙의 대상 경로에 맞는 모듈이 없으면 구성 단계에서 실패시킨다(`existing`).

## 해소 방법

ProjectGuard를 올릴 때 릴리스 노트에서 경로 매칭의 변경을 본다. 경계가 있는 매칭을 지원하면 다음을 한다.

1. 종류별 반복(`coreApi.forEach` 등)을 패턴 규칙으로 바꾸고 `modulePaths`·`modulesIn`을 지운다. 대상 경로에 맞는 모듈이 없을 때 플러그인이 알려 주면 `existing`도 지운다.
2. `./gradlew projectGuardAggregateCheck`가 통과하는지 보고, `feature:*:ui`의 build 파일에 `data:*` 의존을 잠깐 넣어 같은 이유로 실패하는지 확인한다.
3. [gradle.md](../../.claude/rules/gradle.md)의 `모듈 의존 규칙`에서 종류를 정하는 방법과 앞부분 일치 주의를 고치고 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- ProjectGuard 1.0.0-rc03 소스 `plugin/internal/DependencyRestrictionFinder.kt`의 `hasModuleMatch`
- [ProjectGuard 릴리스](https://github.com/rubensousa/ProjectGuard/releases)
