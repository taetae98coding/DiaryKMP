# 전체 테스트 실패

`gate.py test`가 실패했을 때 읽는다. `gate` 스킬의 정적 검사에서 이번 변경과 관계없어 보이는 테스트가 실패했을 때도 `코드를 고치지 않는 재실행`을 따른다.

## class 파일 이름 검사

백틱 테스트 이름은 class 파일 이름에 그대로 들어가는데, CI의 Linux는 파일 이름을 UTF-8 255바이트까지만 허용해 한글 이름이 길면 로컬(macOS)에서는 통과하고 CI에서만 컴파일이 실패한다. 어떤 람다가 별도 class를 만드는지는 소스로 알 수 없으므로, 테스트를 실행해 컴파일 결과가 남은 뒤 각 모듈의 `build/classes`를 검사한다.

## 코드를 고치지 않는 재실행

`jvmTest`가 `initializationError`로 실패하고 원인에 `metro.hints` 패키지 클래스와 `NoClassDefFoundError`가 함께 있으면, 빌드 캐시가 지우거나 이름을 바꾼 클래스를 참조하는 옛 Metro 힌트 클래스를 복원한 것이다. 실패한 모듈마다 `./gradlew :<모듈>:compileTestKotlinJvm --rerun-tasks --no-build-cache`로 다시 컴파일한 뒤 `gate.py test`를 한 번 더 실행하고, 그 결과로 통과를 판정한다. 재실행 사실은 결과에 남긴다.

이번 변경과 관계없어 보이는 테스트가 실패하면 `bash .claude/skills/ship/scripts/rerun-test.sh <태스크 경로> <테스트 필터>`로 다시 돌려 항상 실패하는지(종료 코드 1), 간헐적으로 실패하는지(3) 가린 뒤 함께 보고한다. 간헐 실패라도 통과로 처리하지 않는다.

## 실패 처리

실패하거나 실행할 수 없으면 통과하지 않은 것으로 보고, 다음 단계로 넘어가지 않는다. 이 단계에서는 코드도 테스트도 고치지 않는다.

다음을 보고하고 지시를 받는다.

- 실패한 태스크 경로
- 실패한 테스트와 핵심 오류, 간헐 실패 판정 결과
- `dependencyGuard`가 보고한 baseline 차이, `projectGuardAggregateCheck`가 보고한 `Module`·`Match`·`Reason`
- class 파일 이름 검사가 보고한 파일

사용자가 고치라고 하면 작업 iterator로 돌아가 고친다. 테스트 이름이 길어 class 파일 이름 검사에 걸렸으면 `$` 앞의 클래스와 그 뒤의 테스트 이름으로 테스트를 찾아, TC ID는 그대로 두고 설명을 줄인다. `dependencyGuard`와 `projectGuardAggregateCheck`의 실패는 [gradle.md](../../rules/gradle.md)의 `의존성 baseline`과 `모듈 의존 규칙`대로 고친다.
