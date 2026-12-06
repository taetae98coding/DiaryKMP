# jmods 없는 JDK 25로 데스크톱 런타임을 만들려고 `jdk.jlink` 계열 모듈을 뺌

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-06, develop |
| 기준 | Temurin 25.0.4.1(`gradle/gradle-daemon-jvm.properties`의 `toolchainVersion=25`), Compose Multiplatform 1.13.0 |
| 해소 신호 | 패키징 JDK가 jmods를 포함하게 될 때(jmods를 함께 배포하는 JDK로 바꾸는 경우 등), 또는 Compose 플러그인이 jmods 없는 JDK에서 모듈을 알아서 거를 때 |

## 현상

Temurin 25는 `jmods` 폴더 없이, 실행 중인 런타임에서 이미지를 만드는 방식([JEP 493](https://openjdk.org/jeps/493))으로 배포된다. 이 방식의 jlink는 `jdk.jlink` 모듈을 새 이미지에 넣지 못하고 다음 오류로 끝난다.

```
Error: This JDK does not contain packaged modules and cannot be used to create another image with the jdk.jlink module
```

데스크톱 앱은 `nativeDistributions.includeAllModules = true`로 JDK의 모든 모듈을 넣고 있었다. 그래서 Gradle daemon JDK를 25로 올린 `9e2957a57` 뒤 처음 실행한 Release(2026-12-06, 2.4.1)의 macOS 잡이 `:app:jvm:createReleaseRuntimeImage`에서 실패했다.

## 지금 처리

`app/jvm/build.gradle.kts`의 `runtimeModuleList`가 패키징 런타임(Gradle daemon JDK)의 시스템 모듈 전체를 `ModuleFinder.ofSystem()`으로 읽는다. 그중 `jdk.jlink`와, 그것을 직접·간접으로 필요로 하는 모듈(Temurin 25.0.4.1에서는 `jdk.jpackage`)만 빼고 `nativeDistributions.modules(...)`로 넘긴다. 앱은 이미지를 만드는 도구 모듈을 쓰지 않는다. 나머지 71개 모듈은 이전과 같이 모두 넣는다.

다음처럼 확인했다(2026-12-06).

- `createReleaseRuntimeImage`가 App Store와 일반 빌드 모두 통과한다.
- 일반 빌드의 `createReleaseDistributable`이 AOT 학습 실행(앱을 실제로 띄움)까지 마치고 `app.aot`를 만든다.

## 해소 방법

1. 패키징 JDK가 jmods를 갖게 되면(`$JAVA_HOME/jmods`가 있으면) `runtimeModuleList`와 그 주석을 지우고 `includeAllModules = true`로 되돌린다.
2. `./gradlew :app:jvm:createReleaseDistributable -Pbuildkonfig.flavor=real`이 통과하는지 확인하고 이 항목을 `해소`로 바꾼다.

## 근거

- Release run `47661346202` macOS 잡: `:app:jvm:createReleaseRuntimeImage FAILED`, jlink 출력은 위 오류
- `~/Library/Java/JavaVirtualMachines/jdk-25.0.4.1+1/Contents/Home`에 `jmods` 폴더 없음
