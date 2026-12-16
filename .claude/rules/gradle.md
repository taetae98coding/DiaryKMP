---
paths:
  - "**/*.gradle.kts"
  - "gradle/libs.versions.toml"
  - "build-logic/**"
---

# Gradle 규칙

## 의존성 선언

상위 artifact가 필요한 하위 artifact를 전이 의존성으로 제공하는 경우에는 상위 artifact 하나만 선언한다. 예: `compose.ui`가 `compose.runtime`을 제공하므로 `compose.runtime`은 선언하지 않는다.

### 예외: 전이 버전이 Version Catalog 버전보다 낮은 경우

상위 artifact가 하위 artifact를 더 낮은 버전으로 제공하면 버전을 고정하는 선언이므로 유지한다. 지우면 조용히 다운그레이드된다.

중복으로 판단하기 전에 다음을 모두 확인하고, 두 조건을 모두 만족할 때만 제거한다.

1. 선언을 지워도 해당 artifact가 compile classpath에 남는가.
2. 남은 artifact의 해석 버전이 Version Catalog에 선언한 버전과 같은가.

Gradle constraint로만 연결된 artifact는 실제 전이 의존성이 아니므로 판단 근거로 삼지 않는다. `org.jetbrains.compose.*`, `org.jetbrains.androidx.*`, `androidx.*`는 낮은 버전을 전이로 제공하는 경우가 많다. 예: `compose.ui`가 전이로 주는 `lifecycle-runtime-compose`는 카탈로그보다 낮아 함께 선언한다.

### `api`는 public 시그니처에 나오는 타입에만 쓴다

**프로젝트 모듈이든 외부 라이브러리든, 그 타입이 모듈의 public 선언 시그니처(파라미터, 반환, 상위 타입)에 나올 때만 `api`로 선언하고 나머지는 `implementation`으로 둔다.** `api`는 그 의존성을 소비자의 compile classpath로 넘긴다. 필요 없는 `api`는 쓰지 않는 모듈까지 그 의존성을 보게 하고, 그 의존성이 바뀌면 소비자도 다시 컴파일하게 한다([Android 모듈화 가이드](https://developer.android.com/topic/modularization/patterns)의 `Expose as little as possible`).

- `internal constructor`의 인자, private 프로퍼티, 함수 본문에만 쓰이면 `implementation`이다. 예: `feature:core`의 `SyncRefreshViewModel`은 `domain:sync`의 UseCase를 `internal constructor`로만 받으므로 `implementation(projects.domain.sync)`다.
- 구현 모듈(`*:impl`)은 짝 `api` 모듈을 `implementation`으로 둔다. 구현 class의 public 상위 타입이 다른 모듈에 있으면 그 모듈만 `api`로 따로 선언한다. 짝 `api`가 그 모듈을 전이로 주더라도 소비자에게 상위 타입을 보이려는 선언이므로 `상위 하나만 선언`이 말하는 중복이 아니다. 예: `logger:*:impl`은 `api(projects.logger.core)`와 `implementation(projects.logger.<이름>.api)`를 함께 둔다.
- `api`를 `implementation`으로 내릴 때는 그 전이로만 의존성을 받던 소비자를 소스셋별 import로 찾아 직접 선언을 함께 더한다. 예: `core:web-cookie:impl`의 `androidMain`·`iosMain`은 `core:web-cookie:api`가 `api`로 내주던 코루틴에 기대고 있었다.
- 앱 그래프가 조립할 수 있도록 제공 함수 시그니처의 외부 라이브러리 타입을 `api`로 내보내는 경우는 [di.md](di.md)의 `바인딩 선언`이 소유한다.

## 버전 고르기와 올리기

어떤 버전을 쓸지(Kotlin·Compose Multiplatform 제약, 사전 출시 여부)와 올리는 절차(릴리즈 노트 반영, JDK·Gradle wrapper·iOS SwiftPM 패키지 갱신, tech-debt 확인)는 [dependency-update](../skills/dependency-update/SKILL.md) 스킬이 소유한다. 버전을 바꾸는 작업은 그 스킬로 한다.

## JDK는 Gradle daemon 기준 하나로 둔다

**JDK 버전은 `gradle/gradle-daemon-jvm.properties`의 `toolchainVersion` 하나로 정하고, 모듈이나 태스크마다 `jvmToolchain`·`javaHome`을 따로 두지 않는다.** 컴파일, JVM 테스트, 데스크톱 앱의 실행과 패키징 런타임이 모두 이 JDK를 쓴다. 모듈마다 두면 컴파일 JDK와 런타임 JDK가 갈라진다. 배포판과 버전을 고르고 바꾸는 방법은 [dependency-update](../skills/dependency-update/SKILL.md)가 소유한다.

- 데스크톱 앱의 AOT 캐시를 Mac App Store 빌드에서 켜지 않는 이유는 [docs/tech-debt](../../docs/tech-debt/desktop-aot-sandbox.md)가 소유한다.
- macOS 바인딩(`library:objc` 등)의 `java.lang.foreign`은 정식 API(`allocateFrom`, `getString`)를 쓴다. 컴파일 JDK와 런타임 JDK가 다르면 컴파일은 통과한 채 실행할 때 `NoSuchMethodError`가 난다.

## Compose Multiplatform 계열 alias

JetBrains가 다시 배포한 아티팩트와 같은 계열의 androidx 아티팩트는 버전 값이 같아도 별도 alias로 선언한다. 둘은 서로 다른 기준(Compose Multiplatform 릴리즈의 `Coordinates` 열과 `Based on Jetpack` 열)으로 고르므로 다음 업데이트에서 갈라진다. 예: `jetbrainsLifecycle`과 `androidxLifecycle`은 둘 다 2.11.0이지만 따로 둔다. 공통 소스에서 `NavDisplay`가 필요하면 KMP variant를 제공하는 `org.jetbrains.androidx.navigation3:navigation3-ui`는 `jetbrainsNavigation3`를, `androidx.navigation3:navigation3-runtime`은 `androidxNavigation3`를 쓴다. 버전을 고르는 기준은 [dependency-update](../skills/dependency-update/SKILL.md)의 `Compose Multiplatform 짝 버전`이 소유한다.

## 의존성 baseline

`dependencyGuard`가 `:app:android`의 runtime classpath를 그 모듈의 `dependencies/*.txt` baseline과 비교한다. `:app:jvm`은 `compose.desktop.currentOs`가 빌드하는 OS의 네이티브 런타임을 골라 baseline이 OS마다 달라지므로 검사하지 않는다. 의존성이나 버전을 의도적으로 바꿨으면 `./gradlew dependencyGuardBaseline`으로 baseline을 갱신하고, 바뀐 전이 의존성이 의도한 것인지 diff로 확인한 뒤 같은 커밋에 포함한다.

## 모듈 의존 규칙

**모듈이 어떤 모듈과 라이브러리에 의존할 수 있는지는 루트 `build.gradle.kts`의 `projectGuard` 블록이 소유하고, `./gradlew projectGuardAggregateCheck`가 막는다.** 규칙 문서에는 의존 금지를 다시 적지 않고 이 절을 링크한다. 문장으로만 둔 금지는 검사되지 않고, 두 곳에 적으면 어긋난다.

- 모듈 종류는 경로로 정해진다. `:compose:`·`:domain:`·`:data:`·`:work:`·`:library:`·`:app:`은 경로의 앞부분으로, `:core:*:api`·`:core:*:impl`·`:feature:*:api`·`:feature:*:ui`·`:logger:*:api`·`:logger:*:impl`은 블록이 모듈 경로에서 골라 정한다. ProjectGuard가 경로의 앞부분만 비교해 뒷부분으로 갈리는 종류를 가리키지 못하기 때문이다([docs/tech-debt](../../docs/tech-debt/project-guard-prefix-matching.md)). 새 모듈은 경로가 맞으면 그 종류의 규칙을 그대로 받는다. 어느 종류에도 들지 않는 모듈은 검사가 실패하므로, 그 모듈이 의존할 수 있는 모듈을 블록에 먼저 정한다.
- 종류마다 의존할 수 있는 모듈을 허용 목록으로 적는다. ProjectGuard는 main과 test, 직접 의존과 전이 의존을 구분하지 않는다. 목록에 없는 모듈은 직접 선언하지 않고 다른 모듈을 거쳐 들어와도 위반이고, 테스트만 쓰는 `:core:testing`·`:core:data-testing`·`:logger:testing`·`:library:fixture`도 목록에 적혀 있다. `:compose:testing`은 `:compose:`를 허용한 종류가 함께 받는다. 테스트 소스셋에만 선언하는 것은 [testcode-wave](../skills/testcode-wave/SKILL.md)의 `테스트 데이터`와 `로그 기록`을 따른다. 이 한계로 규칙에 옮기지 못한 금지는 [docs/tech-debt](../../docs/tech-debt/project-guard-main-test-transitive.md)가 소유한다.
- 검사가 실패하면 메시지의 `Module`이 어긴 모듈, `Match`가 허용되지 않은 의존, `from` 뒤가 그 의존에 닿은 경로, `Reason`이 규칙의 이유다. 간선 하나가 그 모듈에 의존하는 모든 모듈의 위반으로 번지고, 직접 선언한 의존도 `Transitive`로 표시될 수 있다. `Match`가 같은 줄을 묶어 그 의존을 build 파일에 선언한 모듈을 찾아 고친다.
- 위반은 의존을 빼서 고친다. 허용 목록을 넓히거나 한 모듈에만 허용을 더하는 것은 계층 구조를 바꾸는 결정이므로 사용자에게 확인한다. 허용하기로 했으면 그 모듈을 종류의 반복에서 빼고 그 모듈만의 `restrictModule`을 두어 이유를 `reason`에 적는다. 한 모듈에 `restrictModule`이 둘 맞으면 둘 다 통과해야 하므로, 허용을 덧붙이는 규칙을 하나 더 두는 식으로는 예외를 만들 수 없다.
- `projectguard-baseline.yml`은 `suppressions: {}`로 비워 둔다. 검사가 실패할 때 ProjectGuard가 안내하는 `projectGuardBaseline`으로 위반을 넘기지 않는다. baseline에 넣은 위반은 이유 없이 통과로 보이므로, 항목이 있으면 `projectGuardAggregateCheck`가 실패한다.
- 모듈을 옮기거나 지울 때는 블록에서 그 경로를 함께 고친다. 규칙의 대상 경로에 맞는 모듈이 없으면 IDE sync와 릴리스 빌드를 포함한 모든 Gradle 실행이 구성 단계에서 `projectGuard 규칙의 대상 경로에 모듈이 없다`로 실패한다. 규칙이 아무것도 막지 않은 채 통과하는 것을 막으려는 것이다.
- 경로는 앞부분이 같으면 일치한다. `:library:kotlin`은 `:library:kotlinx-datetime`에도 맞는다. 모듈 하나를 가리키려는 경로가 다른 모듈 경로의 앞부분이 되지 않는지 확인하고, 그룹은 `:data:`처럼 끝에 `:`을 붙인다.
- `reason`에는 `<`, `>`, `&`를 쓰지 않는다. 리포트가 이유를 이스케이프하지 않고 HTML에 넣는다.
- main에 머지되면 `Pages` 워크플로가 모듈 그래프와 위반을 Pages 사이트의 `/project-guard/`에 게시한다. 리포트에는 규칙이 나오지 않으므로 규칙은 `projectGuard` 블록에서 읽는다. Graph 탭은 jvm과 Android의 main 컴파일 구성만 그린다. iOS 전용 소스셋과 테스트 소스셋의 의존은 검사에는 들어가지만 그래프에는 나오지 않아 `:app:ios`가 의존이 없는 모듈로 보이므로, 그 의존은 build 파일에서 읽는다.

## 모듈 구성은 build-logic 플러그인이 소유한다

**모듈 종류가 함께 쓰는 플러그인 조합, 타깃, 의존성, 태스크 조건은 `build-logic`의 플러그인이 소유하고, build 파일에는 그 플러그인과 그 모듈만 쓰는 플러그인·의존성을 적는다.** build 파일에서 플러그인과 타깃을 손으로 조합하면 `build-logic`에서 타깃 목록이나 공통 의존성을 바꿀 때 그 모듈만 따라오지 않는다([Android 모듈화 가이드](https://developer.android.com/topic/modularization/patterns#consistent-configuration)의 `Keep your configuration consistent`).

- 같은 구성을 가진 플러그인이 이미 있으면 그것을 쓴다. jvm·iOS 타깃을 가진 모듈은 `primitive.kmp`를, 네트워크 구현 모듈은 `convention.core.network`를 쓰고 build 파일에 `jvm()`·`iosArm64()`나 그 플러그인이 넣는 의존성을 다시 적지 않는다.
- macOS 시스템 프레임워크 바인딩 모듈(`library:objc`·`appkit`·`avfoundation`·`usernotifications`·`webkit`)은 `convention.library.macos`를 쓴다. jvm 타깃 하나만 두는 것과, 다른 OS에는 검증할 대상이 없어 `jvmTest`를 macOS에서만 실행하는 조건을 이 플러그인이 소유한다.
- Android 타깃은 Android 앱이 jvm 변형과 다른 결과물을 받아야 하는 모듈에만 둔다. Android 타깃이 없는 모듈은 Android 쪽이 jvm 변형으로 받으므로, Android 전용 코드가 없는 모듈에 타깃을 붙이면 같은 소스를 Android용으로 한 번 더 컴파일한다([Android 모듈화 가이드](https://developer.android.com/topic/modularization/patterns)의 `Prefer Kotlin & Java modules`). 그래서 Compose를 쓰지 않는 모듈 종류의 convention(`convention.work`·`convention.data` 등)은 Android 타깃을 만들지 않고, 필요한 모듈이 build 파일에서 그 위에 `primitive.android.library`나 호스트 테스트까지 켜는 `primitive.android.host.test`를 더한다.
  - `androidMain`이 없어도 타깃이 필요한 모듈이 있다. `work:mcp`는 `nonJvmMain`의 `UnsupportedMcpServerManager`가 Android 앱에 들어가야 하고, 타깃을 빼면 Android 앱이 `jvmMain`의 `JvmMcpServerManager`를 받는다. `core:supabase:impl`은 supabase-kt가 Android용과 jvm용 artifact를 따로 게시하는데 둘이 같다는 확인이 없어 Android 변형으로 컴파일한다.
- 새 convention 플러그인은 하나의 계약이 소유한 구성 블록이 여러 모듈에 통째로 반복될 때 만든다. 선언 한 줄이 여러 곳에 있다는 이유만으로는 올리지 않는다. 예: `feature:*:ui`가 자기 `api`를 선언하는 한 줄과 `swiftPMDependencies`의 `iosMinimumDeploymentTarget` 한 줄은 build 파일에 둔다. 한 모듈만 갖는 조합도 올리지 않고 build 파일에 primitive를 나열한다. 예: Android 타깃만 갖는 `work:appfunction`은 jvm·iOS 타깃을 만드는 `convention.work` 대신 `primitive.android.host.test`·`primitive.metro`·`primitive.kotest`를 적는다. `convention.work`에 플러그인을 더하면 이 모듈에도 따로 더한다.

## Android flavor와 `buildkonfig.flavor`

**`:app:android`의 variant를 만들 때는 그 variant의 `environment` flavor(`dev`·`real`)와 Gradle 속성 `buildkonfig.flavor`를 같은 값으로 넘긴다.** 서버 값(Supabase 주소와 키 등)은 `app:shared`의 BuildKonfig가 `buildkonfig.flavor`(기본값 `dev`)로 고른다. `app:shared`는 build type과 flavor가 없는 KMP Android 라이브러리라 variant가 하나뿐이어서, 앱에서 고른 flavor가 BuildKonfig에 전달되지 않는다. 두 값이 어긋나도 빌드는 실패하지 않는다. 속성 없이 `./gradlew :app:android:assembleRealDebug`를 실행하면 real 패키지 이름·서명·Firebase 설정에 dev 서버 값이 담긴 앱이 만들어지므로, real variant는 `-Pbuildkonfig.flavor=real`을 붙여 만든다.

- 어긋난 조합을 빌드 구성으로 막지 않는다. 한 번의 Gradle 실행은 한 환경의 서버 값만 넣으므로, 막으면 dev와 real variant를 함께 만드는 `./gradlew assemble`이 어느 속성 값에서도 실패한다.
- 배포 경로는 [release.yml](../../.github/workflows/release.yml)이 `-Pbuildkonfig.flavor=real`로 빌드한 AAB의 dex에서 real Supabase 호스트를 찾아 확인한다. 로컬에서 만든 APK와 AAB는 확인하지 않는다.

## Kotlin 실험 언어 기능 플래그

`-X` 언어 기능 플래그는 모듈마다 켜지 않고 `build-logic`의 `KotlinPrimitivePlugin` 한 곳에서 모든 Kotlin 모듈에 켠다. 모듈마다 켜면 같은 문법이 어떤 모듈에서는 컴파일되고 어떤 모듈에서는 막힌다. 실험 API 사용은 플래그가 아니라 쓰는 파일의 `@file:OptIn`으로 표시한다([kotlin.md](kotlin.md)의 `실험적 API Opt-in`). 컴파일러가 받는 문법이라도 spotless(ktlint)와 detekt가 파싱하지 못하면 코드에 쓰지 않는다. 포맷·정적 분석 단계가 그 파일에서 실패한다.

## iOS SwiftPM 의존성

`swiftPMDependencies`의 패키지 버전은 카탈로그 alias로 넘기고(`exact(libs.versions.<alias>.get())`) 모듈에 직접 적지 않는다. 올릴 때 Gradle과 Xcode가 자동으로 맞추지 않는 파일을 함께 갱신하는 절차는 [dependency-update](../skills/dependency-update/ios-swiftpm.md)가 소유한다.

## Version Catalog 형식

### 선언 순서

`libs.versions.toml`의 선언은 다음 순서로 그룹화한다.

1. `kotlin`
2. `kotlinx`
3. `jetbrains`
4. `android`
5. `androidx`
6. `gradle-plugin`
7. 그 외 alias는 abc 순

각 그룹 안에서는 관련 alias끼리 가깝게 배치한다. 새 alias가 위 그룹 중 하나로 일반화될 만큼 반복되기 전까지는 별도 그룹을 추가하지 않는다.

### 네이밍

`[versions]` alias는 lowerCamelCase로, `[libraries]`·`[plugins]` alias는 kebab-case로 작성한다.

### URL 주석

`[versions]` 항목에는 같은 줄에 URL만 주석으로 남긴다.

- GitHub Releases로 관리되는 항목은 특정 태그 URL이 아니라 전체 releases URL을 사용한다.
- GitHub Tags로만 관리되는 항목은 특정 태그 URL이 아니라 전체 tags URL을 사용한다.
- GitHub Releases 또는 Tags가 아니라 README 중심으로 관리되는 항목은 GitHub repository URL을 사용한다.
- Android Developers release notes 문서는 가능한 한 버전별 URL보다 일반 release notes 진입점 URL을 사용하고, 영문으로 열리도록 `?hl=en`을 붙인다.

다른 버전에 맞춰 선택되는 보조 버전은 URL 주석을 남기지 않는다. 예: `Coordinates` 열로 고르는 `jetbrainsComposeMaterial3`·`jetbrainsNavigation3` 등은 기준인 `jetbrainsCompose`에만 URL을 남긴다. `Based on Jetpack` 열로 고르는 androidx alias는 자기 artifact의 release notes URL을 남긴다.

### 예시

```toml
[versions]
kotlin = "2.5.0" # https://github.com/JetBrains/kotlin/releases
kotlinxCoroutines = "1.11.0" # https://github.com/Kotlin/kotlinx.coroutines/releases
jetbrainsCompose = "1.13.0" # https://github.com/JetBrains/compose-multiplatform/releases
jetbrainsComposeMaterial3 = "1.13.0"
jetbrainsNavigation3 = "1.2.0"
androidGradlePlugin = "9.5.3" # https://developer.android.com/build/releases/gradle-plugin?hl=en
androidxActivity = "1.13.0" # https://developer.android.com/jetpack/androidx/releases/activity?hl=en
androidxNavigation3 = "1.2.0" # https://developer.android.com/jetpack/androidx/releases/navigation3?hl=en
spotless = "8.12.0" # https://github.com/diffplug/spotless/releases

[libraries]
kotlinx-coroutines-core = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-core", version.ref = "kotlinxCoroutines" }
jetbrains-compose-ui = { group = "org.jetbrains.compose.ui", name = "ui", version.ref = "jetbrainsCompose" }
jetbrains-navigation3-ui = { module = "org.jetbrains.androidx.navigation3:navigation3-ui", version.ref = "jetbrainsNavigation3" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "androidxActivity" }
androidx-navigation3-runtime = { module = "androidx.navigation3:navigation3-runtime", version.ref = "androidxNavigation3" }
gradle-plugin-jetbrains-compose = { module = "org.jetbrains.compose:org.jetbrains.compose.gradle.plugin", version.ref = "jetbrainsCompose" }

[plugins]
jetbrains-compose = { id = "org.jetbrains.compose", version.ref = "jetbrainsCompose" }
android-application = { id = "com.android.application", version.ref = "androidGradlePlugin" }
spotless = { id = "com.diffplug.spotless", version.ref = "spotless" }
```
