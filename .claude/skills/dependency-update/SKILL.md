---
name: dependency-update
description: Kotlin·Compose Multiplatform·Gradle·AGP·Android SDK와 라이브러리 버전을 올린다. 버전 업데이트나 라이브러리 업그레이드를 요청받았을 때 사용한다. 우선순위로 버전을 고르고, 릴리즈 노트를 읽어 deprecated 해결과 리팩토링, tech-debt 해소까지 한다.
argument-hint: "[대상 alias나 라이브러리. 없으면 전부]"
---

# Dependency Update

**JDK는 이 스킬의 대상이 아니다.** 사용자가 JDK 버전을 지목해 지시할 때만 아래 `JDK` 절차로 바꾸고, 라이브러리 업데이트를 요청받았을 때는 JDK를 조회하거나 올리지 않는다. JDK 27은 AGP 9.5.3의 ASM이 Java 27 클래스 파일을 읽지 못하고 Kotlin 2.5.0도 27 target을 지원하지 않아 빌드가 실패했다(2026-12-14).

버전 숫자만 바꾸고 끝내지 않는다. 올린 버전의 릴리즈 노트가 요구하거나 가능하게 한 변경을 코드에 반영하는 것까지가 이 스킬의 범위다. 대상을 지정받지 않으면 카탈로그 전체를 본다.

## 1. 현재 버전과 최신 버전 조회

저장소 루트에서 실행한다.

```shell
python3 .claude/skills/dependency-update/scripts/latest_versions.py        # 올릴 수 있는 것만
python3 .claude/skills/dependency-update/scripts/latest_versions.py --all  # 전부
```

`gradle/libs.versions.toml`의 `[versions]`, Gradle wrapper, `swiftPMDependencies`의 iOS 패키지 태그를 조회해 현재 버전, 최신 안정 버전, 그보다 새 사전 출시 버전을 보여 준다. `후보`는 아래 `안정 버전과 사전 출시` 표만 적용한 값이고, Kotlin·Compose Multiplatform 제약은 2단계에서 직접 판단한다. 스크립트가 보지 않는 버전은 직접 확인한다.

| 버전 | 위치 | 확인할 곳 |
| --- | --- | --- |
| Android `compileSdk`·`targetSdk` | `build-logic`의 `BuildLogic.kt` | [Android 플랫폼 릴리스](https://developer.android.com/about/versions?hl=en) |
| iOS 최소 버전 | 카탈로그의 `iosDeploymentTarget`, `project.pbxproj` | 올리지 않는다. 지원 기기 범위는 제품 판단이므로 사용자가 요청할 때만 바꾼다 |
| macOS 최소 버전 | 따로 두지 않는다. `app/jvm`이 카탈로그의 `iosDeploymentTarget`을 읽는다 | iOS 최소 버전을 그대로 따른다. iOS 값을 바꾸면 그 버전 미만을 위한 macOS·iOS 분기를 함께 지운다 |
| Ktor | `settings.gradle.kts`의 `ktorLibs` 카탈로그(`io.ktor:ktor-version-catalog`) | [Ktor 릴리스](https://github.com/ktorio/ktor/releases) |
| foojay toolchain resolver 플러그인 | `settings.gradle.kts`의 `plugins` 블록 | [foojay-toolchains 릴리스](https://github.com/gradle/foojay-toolchains/releases) |

`조회 실패`가 나오면 카탈로그 줄의 URL 주석을 열어 확인한다.

## 2. 올릴 버전 결정

**SDK를 먼저 최신으로 정하고, 그 SDK가 묶는 의존성을 SDK에 맞춘다.** 제약끼리 충돌하면 앞선 규칙이 이긴다.

1. **최신 SDK를 사용한다.** SDK는 다른 의존성의 버전을 정하는 기준이다: Kotlin, Compose Multiplatform(`jetbrainsCompose`), Android `compileSdk`·`targetSdk`.
2. **Kotlin 버전 제약이 있으면 Kotlin에 맞춘다.** Kotlin을 정하면 다음 버전의 범위가 함께 정해진다. 그 범위 안의 최신을 쓰고, 최신이 범위를 넘으면 올리지 않는다.
   - Gradle, Android Gradle Plugin: [Kotlin 호환 표](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html#version-compatibility)가 완전히 지원한다고 적은 범위. 표의 상한과 major·minor가 같은 패치는 회귀 수정만 담으므로 범위 안으로 보고 그 minor의 최신 패치를 쓴다. 예: Kotlin 2.5.0의 상한이 Gradle 9.8.1, AGP 9.4.1이면 Gradle 9.8.x, AGP 9.4.x의 최신 패치까지 쓴다. 범위를 넘겨 쓰면 Kotlin Gradle 플러그인이 아직 맞추지 않은 Gradle·AGP 동작에서 경고가 나거나 일부 기능이 동작하지 않는다.
   - Kotlin 컴파일러 플러그인(Metro, KSP): 각 릴리즈 노트가 밝힌 지원 Kotlin 범위.
   - 더 새 Kotlin으로 컴파일된 라이브러리(kotlinx 등): 메타데이터 버전이 맞지 않으면 컴파일이 실패한다.
   - spotless의 ktlint, detekt: 지금 Kotlin 문법을 파싱하는 버전.
3. **Compose Multiplatform 버전 제약이 있으면 Compose Multiplatform에 맞춘다.** 대상은 Compose Multiplatform 릴리즈가 짝지어 내놓는 compose(material3, adaptive, ui), lifecycle, navigation의 jetbrains·androidx alias다. 표의 값에 무조건 맞추며, 기준은 아래 `Compose Multiplatform 짝 버전`이 소유한다.

**그 밖의 라이브러리는 최신을 쓴다.** coil, markdown-renderer, qrose 같은 서드파티 Compose 라이브러리도 Compose Multiplatform 버전에 맞추지 않고 최신을 쓴다. 최신이 지금 Compose Multiplatform과 맞지 않아 빌드·테스트가 실패하거나 동작이 깨질 때만, 지금 Compose Multiplatform과 맞는 가장 새 버전으로 내린다. 경고만 나면 최신을 유지하고 tech-debt `수용한 경고`로 남긴다.

### 안정 버전과 사전 출시

**안정 버전을 우선한다.** 사전 출시는 alpha, beta, rc, milestone이다.

| 지금 쓰는 버전 | 올릴 버전 |
| --- | --- |
| 안정 | 위 규칙이 허용하는 최신 안정 버전. 더 새 사전 출시가 있어도 쓰지 않는다 |
| 사전 출시 | 지금보다 새 안정 버전이 있으면 그 최신 안정 버전, 없으면 최신 사전 출시 |

안정 버전에서 사전 출시로 바꾸는 것은 사용자가 그 라이브러리를 지목해 지시했을 때만 한다. 위 2번 Kotlin 제약이 사전 출시만 허용해서 안정 버전을 쓰던 항목이 사전 출시로 가야 한다면, 올리지 않고 사용자에게 확인한다.

**3번 Compose Multiplatform 짝 버전은 이 표를 적용하지 않는다.** `jetbrainsCompose`가 위 표대로 정해지면, 짝 버전은 안정 여부와 관계없이 릴리즈의 `Libraries` 표 값을 그대로 쓴다. 예: Compose Multiplatform 1.13.0(안정)의 표가 Material3 Adaptive 1.4.0-alpha01을 짝지었으면, 지금 안정 버전을 쓰고 있어도 1.4.0-alpha01로 바꾼다.

최신을 쓰지 못한 항목은 이유와 함께 4단계 보고 표에 남긴다. 이 결정에 따라 우회나 보류를 코드에 남기면 [docs/tech-debt](../../../docs/tech-debt/README.md)에 항목을 만든다.

### Compose Multiplatform 짝 버전

compose·lifecycle·navigation 계열은 각 저장소의 최신이 아니라 쓰고 있는 `jetbrainsCompose` 버전의 [GitHub 릴리즈](https://github.com/JetBrains/compose-multiplatform/releases) `Libraries` 표가 짝지은 버전을 쓴다. 예: `navigation3` 1.2.0은 Compose Multiplatform 1.13.0-beta와 짝이고, 1.12.2와 짝인 버전은 1.2.0-rc01이다.

- `Coordinates` 열: JetBrains가 멀티플랫폼으로 다시 배포한 라이브러리 버전이다. 대상은 `jetbrainsComposeMaterial3`, `jetbrainsComposeMaterial3Adaptive`, `jetbrainsLifecycle`, `jetbrainsNavigation3`이다.
- `Based on Jetpack` 열: 같은 계열의 androidx alias 버전이다. 대상은 `androidxComposeUi`, `androidxLifecycle`, `androidxNavigation3`이다. 더 새 androidx 패치가 있어도 표의 값을 쓴다.
- 표에 계열이 없는 androidx 아티팩트를 JetBrains 아티팩트와 함께 선언하면, 그 JetBrains 아티팩트의 Maven `.module` 파일이 요구하는 버전에 맞춘다.

두 열의 값이 같아도 의미가 다르므로 별도 alias로 둔다. 예: `jetbrainsLifecycle`과 `androidxLifecycle`은 둘 다 2.11.0이지만 따로 둔다.

## 3. 릴리즈 노트를 읽고 반영

올리는 항목마다 지금 버전 바로 다음부터 목표 버전까지의 릴리즈 노트를 모두 읽는다. 카탈로그 줄의 URL 주석이 진입점이다. 짝 버전으로 고른 항목은 기준(`jetbrainsCompose`) 릴리즈 노트의 해당 라이브러리 절을 읽는다. 여러 항목을 올리면 서로 다른 항목의 노트 읽기는 서브에이전트에 나눠 맡겨도 된다. 맡길 때는 읽을 범위(라이브러리, 시작·목표 버전)와 아래 세 분류로 보고하라는 것만 넘긴다.

릴리즈 노트에서 다음을 뽑아 작업 목록을 만든다.

| 분류 | 할 일 |
| --- | --- |
| 깨지는 변경, 동작 변경 | 컴파일 오류와 테스트 실패를 고친다. 사용자가 관찰하는 동작이 바뀌면 [작업 iterator](../../../CLAUDE.md)의 `spec-wave`부터 돌아간다 |
| deprecated | 이 저장소가 쓰는 API면 대체 API로 옮긴다. 대체가 아직 없거나 실험 API뿐이면 옮기지 않고 tech-debt `보류` 항목으로 남긴다 |
| 새 API, 권장 방식 변경 | 이 저장소에 쓰는 곳이 있으면 리팩토링한다. 아래 `리팩토링 범위`를 따른다 |

노트만 믿지 않고 빌드로 확인한다. 버전을 바꾼 뒤 `./gradlew assemble` 수준의 컴파일을 돌려 deprecation 경고(`w: ... deprecated`)를 모아 목록과 대조한다. 노트에 없던 경고도 같은 방법으로 처리한다. 고칠 수 없는 경고는 tech-debt `수용한 경고` 항목으로 남긴다.

### 리팩토링 범위

- 릴리즈 노트가 새 API나 방식을 권장하고, 같은 일을 하는 코드가 이 저장소에 있으면 옮긴다. 예: Compose 1.13의 `computedStateOf`, 키 있는 `SideEffect`.
- 옮긴 결과가 `.claude/rules`의 규칙과 어긋나면 규칙을 먼저 고친다. 버전에 묶인 규칙(예: [compose.md](../../rules/compose.md)의 Styles API 절, [kotlin.md](../../rules/kotlin.md)의 `도구가 파싱하지 못하는 문법`)은 새 버전의 사실과 맞는지 다시 확인한다.
- 실험 API(`@OptIn`, `@file:OptIn`)를 쓰는 곳은 그 API가 바뀌거나 안정화됐는지 노트에서 확인하고, 안정화됐으면 opt-in을 지운다.
- 동작이 같고 구조만 바뀌는 리팩토링은 테스트가 그대로 통과해야 한다. 리팩토링 때문에 테스트를 고쳐야 한다면 동작이 바뀐 것이므로 멈추고 확인한다.

### tech-debt 해소

[docs/tech-debt](../../../docs/tech-debt/README.md)의 `열림` 항목을 모두 보고, 해소 신호가 이번에 올린 버전에 해당하면 항목의 `해소 방법`대로 처리해 같은 작업에서 닫는다. 닫는 형식은 그 README가 소유한다.

- 해소 신호가 이슈 링크면 이슈 상태와 고쳐진 버전을 확인한다.
- `기준` 버전이 이번에 바뀐 항목은 해소되지 않았어도 새 버전에서 여전히 필요한지 확인하고 `기준`을 새 버전으로 고친다. 필요 없어졌으면 닫는다.
- 해소를 시도했다가 아직 필요하다고 확인하면 확인한 버전을 `근거`에 적는다.

### 버전마다 따로 하는 일

- **iOS SwiftPM 패키지**: firebase-ios-sdk, GoogleSignIn-iOS, ios-maps-sdk, SPM-NMapsMap을 올리면 [ios-swiftpm.md](ios-swiftpm.md)를 따른다. `naverMap`은 Android `map-sdk`와 SPM-NMapsMap이 같은 alias를 쓰므로 두 쪽에 모두 그 버전이 있어야 올린다.
- **Android `targetSdk`**: 그 API 레벨의 [동작 변경](https://developer.android.com/about/versions?hl=en)(대상 앱 전용) 문서를 읽고, 이 앱이 쓰는 기능에 해당하는 것을 작업 목록에 넣는다. 사용자가 관찰하는 동작이 바뀌면 `spec-wave`부터 돌아간다.
- **Gradle wrapper**: `./gradlew wrapper --gradle-version=<버전>`으로 바꾸고, 바뀐 `gradle-wrapper.jar`·`gradlew` 스크립트도 함께 둔다. 손으로 properties만 고치지 않는다.
- **카탈로그 URL 주석**: 새 alias를 더하거나 저장소가 옮겨 갔으면 [gradle.md](../../rules/gradle.md)의 `URL 주석`대로 고친다.

### JDK

사용자가 JDK 버전을 지시했을 때만 읽는다. JDK는 `gradle/gradle-daemon-jvm.properties`의 `toolchainVersion` 하나로 정한다([gradle.md](../../rules/gradle.md)). 바꿀 때는 파일을 손으로 고치지 않고 다시 만든다.

```shell
./gradlew updateDaemonJvm --jvm-version=<버전> --jvm-vendor=AZUL
```

- 배포판은 `jmods`를 함께 배포하는 것으로 고른다. 데스크톱 패키징이 `includeAllModules = true`로 `jdk.jlink`까지 런타임 이미지에 넣는데, jmods 없이 배포하는 JDK([JEP 493](https://openjdk.org/jeps/493), Temurin 24 이후)의 jlink는 `jdk.jlink`를 새 이미지에 넣지 못해 패키징이 실패한다. 배포판을 바꾸면 압축 파일에 `Contents/Home/jmods/jdk.jlink.jmod`가 있는지 먼저 확인한다.
- 데스크톱 앱의 AOT 캐시(`buildTypes.release.aot`의 `AotPrebuild`)는 JDK 25 이상이 필요하므로 25 아래로 내리지 않는다.
- JDK를 바꾸면 `./gradlew :app:jvm:packageReleaseDmg` 수준으로 데스크톱 패키징까지 확인한다. 컴파일과 테스트만으로는 jlink와 AOT 실패를 잡지 못한다.

## 4. 마무리

1. `./gradlew dependencyGuardBaseline`으로 baseline을 갱신하고, 바뀐 전이 의존성이 의도한 것인지 diff로 확인한다([gradle.md](../../rules/gradle.md)의 `의존성 baseline`).
2. 코드를 바꿨으면 작업 iterator대로 `testcode-wave`를 거쳐 `gate`로 끝낸다. 커밋은 사용자가 요청할 때 `ship`이 맡는다.
3. 다음 표로 보고한다.

| 항목 | 이전 | 이후 | 비고 |
| --- | --- | --- | --- |
| 올린 것 | | | 반영한 deprecated·리팩토링 요약 |
| 올리지 않은 것 | | 최신 | 막은 규칙(Kotlin 제약, Compose Multiplatform 짝, 사전 출시) |

표 아래에 해소한 tech-debt, 새로 만든 tech-debt, 고친 규칙 문서, 사용자 결정이 필요한 동작 변경을 따로 적는다.
