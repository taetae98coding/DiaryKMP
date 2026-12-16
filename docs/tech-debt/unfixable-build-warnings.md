# 고칠 수 없는 Gradle·AGP 경고

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 수용한 경고 |
| 기록 | 2026-11-17 경고 정리, 2026-12-03 Kotlin 2.5.0 업그레이드, 2026-12-04 AGP 9.5.3 상향, 2026-12-15 `compose:testing` 신설(modulization) |
| 기준 | AGP 9.5.3, androidx.baselineprofile 1.5.0(`androidxBenchmark`), Gradle 9.8.2, Kotlin 2.5.0 |
| 해소 신호 | 아래 표의 각 플러그인이 고친 버전. `compose:testing`의 줄은 그 모듈에 테스트나 Android 밖 타깃이 생길 때 |

## 현상과 지금 처리

| 경고 | 나는 곳 | 그대로 두는 이유 |
| --- | --- | --- |
| Gradle deprecation: Project 객체로 의존성 표기 | androidx.baselineprofile 1.5.0 내부(`BaselineProfileConsumerAgpPlugin.onVariants`) | 플러그인 내부 코드다. 고친 버전은 1.6.0-alpha뿐이다 |
| AGP "'commonTest' source directory exists, but android host tests are not enabled" | `core:datastore:impl` | commonTest에는 testcode-wave 규칙대로 Arb 생성 규칙만 있다. host test 켜기, `android.sync.suppressAgpWarnings=GENERIC`, Arb를 jvmTest로 옮기기는 사용자가 거절했다(2026-11-17) |
| Kotlin Gradle 플러그인 "Unused Kotlin Source Sets: The Kotlin source set commonTest was configured but not added to any Kotlin compilation" | `compose:testing` | Android 타깃만 두고 테스트가 없는 테스트 지원 모듈이라 기본 `commonTest`가 어느 컴파일에도 들지 않는다. host test를 켜면 사라지지만 테스트가 없는 모듈에 Robolectric·kotlin-test 의존과 빈 `testAndroidHostTest` 태스크가 생긴다 |

## 해소 방법

- AGP나 androidx.baselineprofile을 올릴 때 경고가 사라졌는지 빌드 출력으로 확인하고, 사라진 줄은 표에서 지운다. 표가 비면 상태를 `해소`로 바꾼다.
- `core:datastore:impl`의 commonTest 경고는 testcode-wave의 Arb 배치 규칙이 바뀔 때만 다시 본다.
- `compose:testing`의 commonTest 경고는 그 모듈에 테스트를 두어 host test를 켜거나 Android 밖 타깃을 더하면 사라진다. Kotlin을 올릴 때는 타깃이 하나뿐인 모듈의 기본 `commonTest`를 여전히 경고하는지 빌드 출력으로 확인한다.

## 근거

- 2026-12-04 신호 점검: AGP 9.5.3(최신 안정)의 `gradle-9.5.3.jar`에는 `Configuration.setVisible` 호출이 한 곳도 없다(9.4.1은 `BasePlugin$Companion`·`createAndroidJdkImageConfiguration$1` 등에 있음, `javap`으로 확인). AGP를 9.5.x로 올리면 첫 줄이 사라질 것으로 보이며 빌드 출력 확인은 버전을 올릴 때 한다. androidx.baselineprofile은 1.6.0-alpha03이 최신이고 안정판은 여전히 1.5.0이다.
- 2026-12-04 AGP 9.5.3 상향: `./gradlew :work:appfunction:bundleAndroidMainAar :app:android:assembleDevDebug :app:jvm:assemble --warning-mode all`과 `testAndroidHostTest jvmTest --warning-mode all`의 출력에 `Configuration.setVisible` deprecation이 없어 표에서 지웠다([AGP 9.5.0 릴리스 노트](https://developer.android.com/build/releases/agp-9-5-0-release-notes?hl=en)의 9.5.0-alpha09 수정). 남은 두 경고(`:app:android`의 Project 객체 의존성 표기, `core:datastore:impl`의 commonTest 경고)는 그대로 난다.
- 2026-12-15 `compose:testing` 신설: `./gradlew :compose:testing:compileAndroidMain`의 구성 단계 출력에 `compose:testing`의 commonTest 경고가 난다. `compose/testing/build.gradle.kts`의 플러그인을 `primitive.android.host.test`로 바꿔 같은 태스크를 돌리면 경고가 없고 `testAndroidHostTest` 태스크가 생긴다. 모든 모듈을 구성하는 `./gradlew compileAndroidHostTest compileTestKotlinJvm`의 출력에서 이 경고를 내는 모듈은 `compose:testing` 하나다.
