# ProjectGuard가 Gradle 내부 API와 AGP 8.13.2에 기대어 루트의 AGP alias를 유지함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-15, modulization |
| 기준 | ProjectGuard 1.0.0-rc03(`projectGuard`), Gradle 9.8.2, AGP 9.5.3(`androidGradlePlugin`), Kotlin 2.5.0 |
| 해소 신호 | Gradle 9와 AGP 9를 지원한다고 밝힌 ProjectGuard 안정 릴리스. 그 전에는 Gradle·AGP·ProjectGuard를 올릴 때마다 아래 확인을 다시 한다 |

## 현상

- ProjectGuard는 안정 버전이 없다. 1.0.0-rc03(2026-03-19)이 최신이고, 상류가 확인한 환경은 Gradle 8.13, AGP 8.13.2, Kotlin 2.2.0이다.
- 플러그인이 Gradle 내부 API를 쓴다(`org.gradle.api.internal.catalog.DelegatingProjectDependency`, `org.gradle.util.internal.ConfigureUtil`, `org.gradle.api.internal.provider.DefaultProvider`, `org.gradle.api.internal.artifacts.result.DefaultUnresolvedDependencyResult`). 내부 API는 예고 없이 사라질 수 있고, 루트에 적용한 플러그인이라 class가 없어지면 모든 Gradle 실행이 구성 단계에서 실패한다.
- 플러그인이 `com.android.tools.build:gradle:8.13.2`, `jackson-dataformat-yaml`·`jackson-module-kotlin` 2.17.0, `kotlinx-serialization-json` 1.7.1을 런타임 의존으로 선언해 루트 빌드스크립트 classpath에 함께 들어온다.

## 지금 처리

- 루트 `build.gradle.kts`의 `plugins` 블록에 AGP alias(`android.application`, `android.kotlin.multiplatform.library`, `android.test`)를 `apply false`로 유지한다. 같은 classpath에 9.5.3 요청이 있어야 ProjectGuard가 끌어오는 8.13.2 대신 9.5.3이 선택된다. 이 alias를 지우지 않는다.
- 도입할 때 Gradle 9.8.2, AGP 9.5.3, Kotlin 2.5.0에서 `projectGuardAggregateCheck`와 리포트 생성을 확인했다.

## 해소 방법

Gradle, AGP, ProjectGuard 가운데 하나를 올릴 때 다음을 확인한다.

1. `./gradlew buildEnvironment`에서 `com.android.tools.build:gradle`이 카탈로그의 AGP 버전으로 선택되는지 본다.
2. `./gradlew projectGuardAggregateCheck`가 통과하고 `build/reports/projectguard/index.html`이 만들어지는지 본다.
3. `feature:*:ui`의 build 파일에 `data:*` 의존을 잠깐 넣어 검사가 실패하는지 본다.

구성 단계에서 플러그인 class를 찾지 못해 깨지면 루트 `build.gradle.kts`의 `alias(libs.plugins.project.guard)` 한 줄과 `projectGuard` 블록, `projectGuardAggregateCheck` 블록을 빼면 빌드는 돌아온다. 그때는 `gate.py`와 `test.yml`, `pages.yml`의 태스크 이름도 함께 빼야 하므로 사용자에게 먼저 알린다.

Gradle 9와 AGP 9를 지원하는 안정 릴리스가 나오면 그 버전으로 올리고, AGP 의존이 없어졌으면 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- ProjectGuard 1.0.0-rc03의 배포 POM(`projectguard-gradle-plugin-1.0.0-rc03.pom`)의 런타임 의존
- 같은 버전의 소스 `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `projectguard/src/test/kotlin/.../PluginRunner.kt`(상류가 확인한 버전)
- 2026-12-15 도입 확인: 플러그인을 넣기 전후의 `./gradlew buildEnvironment`를 비교했다. 원래 있던 artifact의 선택 버전은 하나도 달라지지 않았고 `com.android.tools.build:gradle:8.13.2 -> 9.5.3`, `kotlinx-serialization-json:1.7.1 -> 1.11.0`으로 선택됐다. 새로 들어온 것은 ProjectGuard와 jackson 2.17.0 계열, `snakeyaml` 2.2, `byte-buddy` 1.14.9다. `./gradlew help --warning-mode all`의 경고는 넣기 전과 같았고 `./gradlew dependencyGuard :app:android:assembleDevDebug`가 통과했다
- [ProjectGuard 릴리스](https://github.com/rubensousa/ProjectGuard/releases)
