# ProjectGuard가 main·test와 직접·전이 의존을 구분하지 못해 규칙으로 옮기지 못한 금지가 있음

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 보류 |
| 기록 | 2026-12-15, modulization |
| 기준 | ProjectGuard 1.0.0-rc03(`projectGuard`) |
| 해소 신호 | 규칙에 구성(main·test)을 가리키는 인자([ProjectGuard#3](https://github.com/rubensousa/ProjectGuard/issues/3))나 직접 의존만 보는 옵션을 지원하는 ProjectGuard 릴리스 |

## 현상

ProjectGuard의 `guard`·`restrictModule`·`restrictDependency`에는 구성이나 소스셋을 가리키는 인자가 없고, 모듈의 모든 구성(main, test)의 의존을 합쳐 판정한다. 전이 의존 검사는 끌 수 없고 `implementation`으로 선언한 의존도 따라간다. 그래서 다음은 규칙으로 적을 수 없다.

- test에서만 허용하는 의존. 테스트 지원 모듈(`:core:testing`, `:core:data-testing`, `:logger:testing`, `:compose:testing`, `:library:fixture`)을 허용하면 main 소스셋에서 쓰는 것도 통과한다.
- 직접 의존만 금지하는 규칙. 전이로 닿는 것까지 위반이 된다.

## 지금 처리

- 루트 `build.gradle.kts`의 `projectGuard` 블록이 종류별 허용 목록에 테스트 지원 모듈을 함께 적는다. `:compose:testing`은 `:compose:`를 허용한 종류가 함께 받는다.
- 규칙으로 옮기지 못한 금지는 문장으로 남아 있다. `compose:icon`이 `compose:theme`에만 의존한다는 [compose.md](../../.claude/rules/compose.md)의 아이콘 절, `compose:testing` 말고는 `compose:*`가 Metro를 모른다는 [di.md](../../.claude/rules/di.md), 테스트 지원 모듈을 테스트 소스셋에만 선언한다는 [testcode-wave](../../.claude/skills/testcode-wave/SKILL.md)의 `테스트 데이터`, core 모듈이 database api와 network api를 함께 참조하면 옮긴다는 [data.md](../../.claude/rules/data.md)의 `core와 data, work의 책임 경계`가 그렇다.

## 해소 방법

ProjectGuard를 올릴 때 릴리스 노트에서 구성별 규칙과 전이 검사 옵션을 본다. 지원하면 다음을 한다.

1. 허용 목록의 테스트 지원 모듈을 test 구성에서만 허용하도록 바꾼다.
2. 문장으로 남긴 금지 가운데 적을 수 있게 된 것을 블록으로 옮기고, 문서의 문장을 [gradle.md](../../.claude/rules/gradle.md)의 `모듈 의존 규칙` 링크로 바꾼다.
3. `./gradlew projectGuardAggregateCheck`가 통과하는지 확인하고 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- ProjectGuard 1.0.0-rc03 소스 `plugin/internal/DependencyGraph.kt`의 `getDependencies`(모든 구성의 직접 의존에서 출발해 test가 아닌 구성을 따라간다), `plugin/ProjectGuardScope.kt`(구성 인자가 없다), `plugin/OptionScope.kt`(옵션은 `lifecycleTask` 하나다)
- 같은 소스의 `plugin/internal/report/VerificationReportBuilder.kt`가 test 의존의 처리를 [ProjectGuard#3](https://github.com/rubensousa/ProjectGuard/issues/3)(구성별 금지 요청, 2026-12-15에 열려 있음)이 정리될 때까지 미뤄 두었다
- [ProjectGuard 릴리스](https://github.com/rubensousa/ProjectGuard/releases)
