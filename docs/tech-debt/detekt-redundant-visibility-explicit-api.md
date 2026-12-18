# detekt 집계 태스크에 explicit API 모드를 직접 전달함

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 규칙을 끈 보류는 7eab4ec70(2026-11-11)에서 도입했고, 2026-12-04 updateTechDebt (커밋 전)에서 규칙을 켜고 이 우회로 바꿨다. 2026-12-18 checkTechDebt에서 해소 |
| 기준 | detekt 2.0.0-alpha.8, Kotlin 2.5.0(`explicitApi()`), Gradle 9.8.2 |
| 해소 신호 | detekt 집계 태스크(`detekt`)가 explicit API 모드를 전달받는 릴리스. [detekt/detekt#9063](https://github.com/detekt/detekt/issues/9063)은 `NOT_PLANNED`로 닫혀 있다 |

## 현상

`build-logic`의 `KotlinPrimitivePlugin`이 모든 Kotlin 모듈에 `explicitApi()`를 켠다. detekt Gradle 플러그인은 explicit API 모드를 이름이 `main`인 소스셋 태스크와 `main` 컴파일 태스크에만 전달한다(`DetektBasePlugin`의 `sourceSet.name == "main"`, `SharedTasks`의 `compilation.name == "main"`). main과 test를 함께 분석하는 집계 태스크 `detekt`는 이를 모르고 `public` 선언을 모두 `RedundantVisibilityModifier`로 오탐한다. 모듈 하나(`:work:appfunction`)에서 201건이 나왔다.

#9063에서 메인테이너가 권장한 우회는 `detektMainSourceSet`·`detektTestSourceSet`을 돌리는 것이지만, KMP 모듈의 소스셋 이름은 `commonMain`·`androidMain` 등이라 `main` 조건에 걸리지 않는다. 그래서 `gate.py`와 CI를 소스셋별 태스크로 옮겨도 explicit API 모드는 전달되지 않는다. explicit API 모드를 받는 것은 `detektMainAndroid`·`detektMainJvm` 같은 컴파일 태스크뿐인데, 이들은 타입 해석을 하므로 더 느리고 타입 해석 규칙이 새로 켜지며, 테스트 컴파일 태스크는 여전히 explicit API 모드를 받지 못한다.

## 지금 처리

- `config/detekt/detekt.yml`에서 `style.RedundantVisibilityModifier`를 켰다.
- `build-logic/convention/src/main/kotlin/io/github/taetae98coding/diary/buildlogic/primitive/KotlinPrimitivePlugin.kt`의 `configureDetekt()`가 집계 태스크 `detekt`의 `freeCompilerArgs`에 `-Xexplicit-api=strict`를 더한다. detekt가 explicit API 모드를 전달할 때 쓰는 CLI 인자와 같다.
- 컴파일 태스크(`detektMainAndroid` 등)의 `freeCompilerArgs`는 Kotlin 컴파일 태스크의 인자를 convention으로 받는다. `add`를 하면 Gradle이 convention을 버리고 언어 기능 플래그(`-Xcollection-literals` 등)가 빠지므로, 모든 `Detekt` 태스크가 아니라 집계 태스크에만 더한다. Gradle 9.8.2의 `ListProperty`에는 convention을 유지하며 더하는 `append`가 없다.
- `.claude/scripts/gate.py`와 `.github/workflows/test.yml`은 그대로 집계 태스크 `detekt`(모듈별 `:<module>:detekt`)를 실행한다.

explicit API 모드에서는 이 규칙이 `public` 수식어를 보지 않고, private·local 클래스 멤버의 `internal`과 `internal` 클래스 생성자의 `internal`만 보고한다. 테스트 소스도 같은 모드로 분석하므로 테스트 코드의 불필요한 `public`은 보고하지 않는다.

## 해소 방법

detekt를 올릴 때 #9063이 다시 열렸거나 집계 태스크의 explicit API 처리가 바뀌었는지 릴리스 노트로 본다. 바뀌었으면 다음을 한다.

1. `KotlinPrimitivePlugin.configureDetekt()`의 `tasks.named<Detekt>("detekt") { ... }` 블록을 지운다.
2. `./gradlew detekt`가 `RedundantVisibilityModifier` 오탐 없이 통과하는지 본다.
3. 이 항목의 상태를 `해소`로 바꾼다.

detekt가 explicit API 인자를 다른 이름으로 받게 바뀌면 이 우회가 조용히 무시되어 `public` 오탐이 다시 나온다. detekt를 올린 뒤 `./gradlew detekt`에 `RedundantVisibilityModifier`가 대량으로 나오면 이 항목을 먼저 본다.

## 근거

- [detekt/detekt#9063](https://github.com/detekt/detekt/issues/9063) "RedundantVisibilityModifier false positives on "plain" detekt tasks when `explicitApi` is enabled"(2026-07-14 `NOT_PLANNED`로 닫힘, 2026-12-04 확인). 최신 릴리스는 2.0.0-alpha.7(2026-11-29)이다.
- detekt 2.0.0-alpha.7 소스: `detekt-gradle-plugin/.../plugin/DetektBasePlugin.kt`(소스셋 태스크), `.../plugin/internal/SharedTasks.kt`(컴파일 태스크), `.../invoke/CliArgument.kt`의 `ExplicitApiArgument`(`-Xexplicit-api=<mode>`)
- 2026-12-04 확인: 규칙을 켜고 우회 없이 `:work:appfunction:detekt`를 돌리면 오탐 201건, 우회를 넣으면 0건. 우회를 넣은 `./gradlew detekt --continue`는 저장소 전체에서 위반 없이 통과했다. private 클래스 멤버에 `internal`을 단 임시 파일로 규칙이 실제 위반을 보고하는 것도 확인했다.
- 2026-12-14 신호 점검: detekt 2.0.0-alpha.8 릴리스 노트에 집계 태스크의 explicit API 처리 변경이 없고 #9063은 `NOT_PLANNED`로 닫혀 있다. alpha.8에서 우회를 둔 채 `detekt`가 통과하는지는 gate로 확인했다.
- 2026-12-18 해소: #9063이 `NOT_PLANNED`로 닫혀 detekt가 고칠 계획이 없으므로, 집계 태스크에 explicit API 모드를 넘기는 설정을 영구 설정으로 보고 부채로 두지 않기로 사용자가 결정했다. 설정은 그대로 두며, detekt를 올린 뒤 `RedundantVisibilityModifier`가 대량으로 나오면 이 항목을 다시 연다.
