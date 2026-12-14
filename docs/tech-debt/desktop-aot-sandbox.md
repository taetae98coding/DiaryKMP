# 데스크톱 AOT·AppCDS가 Mac App Store 샌드박스 빌드에서 동작하지 않음

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 보류 |
| 기록 | 2026-12-04, `libUpdate` 브랜치(Compose Multiplatform 1.13.0 업그레이드) |
| 기준 | Compose Multiplatform 1.13.0(Gradle 플러그인 `compose.desktop.application.buildTypes.release.aot`), JDK 25 |
| 해소 신호 | Compose Gradle 플러그인이 샌드박스 서명 전에 학습 실행을 하거나, 아카이브를 번들 밖의 쓸 수 있는 위치에 만들 수 있게 될 때 |

## 현상

Compose Multiplatform 1.13.0이 데스크톱 앱 시작을 빠르게 하는 `aot { mode = ... }`를 추가했다([#5644](https://github.com/JetBrains/compose-multiplatform/pull/5644)). 샌드박스 없이 만드는 빌드(`.app`·dmg로 직접 공유)에는 `AotPrebuild`를 켰지만, Mac App Store pkg(`release.yml`의 `packageReleasePkg -Pdiary.mac.appStore=true`)에서는 어느 모드도 동작하지 않는다.

플러그인은 다음 순서로 패키징한다.

1. `createReleaseDistributable`이 앱 이미지를 만들면서 서명한다. App Store 빌드는 `app/jvm/macos/app.entitlements`의 `com.apple.security.app-sandbox`로 서명된다. 이때 jar 안의 dylib까지 서명해 jar 파일이 바뀐다.
2. `createReleaseAotArchive`가 서명된 앱을 `-Dcompose.aot.training-run=true`로 실행해 `$APPDIR`(`Contents/app`)에 아카이브를 쓴다.
3. pkg로 묶는다.

아카이브는 만들 때와 실행할 때 jar가 같아야 쓰이므로 서명을 학습 실행 뒤로 옮길 수 없다. 그런데 학습 실행이 서명된 샌드박스 앱으로 돌아, 샌드박스가 자기 번들에 쓰는 것을 막는다.

| 모드 | 아카이브를 쓰는 때 | 샌드박스에서의 결과 |
| --- | --- | --- |
| `AotPrebuild`(JDK 25) | 패키징 중 학습 실행 | `IOException: Encountered error while dumping`, 캐시 없음 |
| `AppCdsPrebuild`(JDK 21+) | 패키징 중 학습 실행 | `Unable to create shared archive file .../app.jsa: (Operation not permitted)` |
| `AppCdsAuto`(JDK 19+) | 사용자가 앱을 끌 때마다 | 같은 오류. 끌 때마다 기록을 시도하다 실패해 `Error occurred during initialization of VM`을 남긴다 |

`AotPrebuild`는 런타임이 JDK 25여야 한다. 이 저장소는 Gradle daemon JDK를 25로 올리고 macOS 바인딩(`library:objc`)의 FFM 호출을 정식 API로 바꿔 이 조건을 맞췄다([dependency-update](../../.claude/skills/dependency-update/SKILL.md)의 `JDK`).

## 지금 처리

- `app/jvm/build.gradle.kts`가 `diary.mac.appStore`가 꺼진 빌드에만 `buildTypes.release.aot`의 `AotPrebuild`를 켠다. App Store 빌드에서 켜면 학습 실행이 실패해 릴리스가 깨진다.
- `JvmApp.kt`는 `compose.aot.training-run` 속성이 켜져 있으면 시작하고 10초 뒤 `exitApplication()`을 불러 학습 실행을 끝낸다.
- 비서명 `createReleaseDistributable`로 만든 `.app`(캐시 128MB 포함, 전체 473MB)을 다른 폴더로 복사해 확인했다. 캐시를 경고 없이 열었고, 실행부터 창이 화면에 뜨기까지 AOT 없음 2.27~2.63초, AOT 0.82~1.03초였다(4회).
- 샌드박스에서도 쓸 수 있는 것은 런타임 이미지의 JRE 클래스 아카이브(`lib/server/classes.jsa`)뿐이다. jlink가 서명 전에 만드는 읽기 전용 파일이라 매핑은 되지만, App Store 빌드에는 넣지 않았다. 앱이 `--enable-native-access=ALL-UNNAMED`로 실행되어 아카이브의 모듈 그래프 부분이 `Mismatched values for property jdk.module.enable.native.access`로 쓰이지 않아 이득이 없었다. 샌드박스 앱에서 `ComposeWindow`가 로드되기까지 기본 공유는 1.37~1.77초, `-Xshare:off`는 1.23~1.34초였다(3회).
- Developer ID로 서명한 `.app`은 서명 뒤 학습 실행이 번들에 캐시를 더하므로 서명 검증과 공증을 통과하는지 확인하지 않았다.

## 해소 방법

1. Compose Multiplatform을 올릴 때 릴리스 노트와 `AotMode`·`AbstractCreateAotArchiveTask`에서 학습 실행 순서나 아카이브 위치를 바꿀 수 있게 됐는지 본다.
2. 바뀌었으면 `app/jvm/build.gradle.kts`의 `isMacAppStore` 조건을 지워 App Store 빌드에도 `AotPrebuild`를 켠다.
3. 샌드박스 재현으로 확인한다. `createReleaseDistributable`로 만든 `.app`을 복사하고, `.cfg`의 `java-options`를 학습 실행 인자로 바꾼다. 그다음 `app.entitlements`에서 `application-identifier`·`team-identifier`를 뺀 파일로 `codesign --force --deep -s - --entitlements`해서 실행한다. 번들의 `Contents/app`에 아카이브가 생기고 오류가 없어야 한다.
4. 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- [Compose Multiplatform 1.13.0 릴리스 노트](https://github.com/JetBrains/compose-multiplatform/releases), [#5644](https://github.com/JetBrains/compose-multiplatform/pull/5644)(모드별 JDK 조건, 학습 실행)
- `compose-gradle-plugin-1.13.0.jar`의 `AotMode`(`-XX:AOTCacheOutput=$APPDIR/app.aot`, `-XX:ArchiveClassesAtExit=$APPDIR/app.jsa`, `-XX:SharedArchiveFile=$APPDIR/app.jsa -XX:+AutoCreateSharedArchive`)와 `AbstractJPackageTask`의 jar 내부 dylib 서명(`MacJarSignFileCopyingProcessor`)
- 2026-12-04 ad-hoc 샌드박스 서명 재현: 세 모드의 오류 출력, JRE 아카이브 매핑 로그
- [JEP 514](https://openjdk.org/jeps/514), [AppCDS](https://dev.java/learn/jvm/cds-appcds/)
- 2026-12-04 신호 점검: [compose-multiplatform#5811](https://github.com/JetBrains/compose-multiplatform/pull/5811) "Sign package after AOT training run"이 2026-11-30 master에 머지되어 1.13.0에는 없고 1.14.0-alpha01 dev 빌드에만 있다. 학습 실행을 `AbstractJPackageTask.checkResult`에서 재서명(`modifyRuntimeOnMacOsIfNeeded`) 앞으로 옮겨 Developer ID 서명이 깨지지 않게 할 뿐, jpackage가 `--mac-sign --mac-entitlements`로 먼저 서명하므로 App Store 빌드의 학습 실행은 여전히 샌드박스 안에서 돌 것으로 보인다. 1.14로 올릴 때 위 3의 재현으로 확인한다.
