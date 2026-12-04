# Robolectric의 SDK 37 FileDescriptor 흉내에 `jdk.internal.access`를 열어 줌

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 354eaaa5f(2026-09-19, Robolectric 4.17) |
| 기준 | Robolectric 4.18.1, JDK 25(`gradle/gradle-daemon-jvm.properties`), `BuildLogic.COMPILE_SDK` 37 |
| 해소 신호 | Robolectric이 `jdk.internal.access` 없이 FileDescriptor 내부를 다루는 릴리스, 또는 테스트 JVM 인자를 자동으로 붙이는 릴리스. 관련 이슈 [robolectric/robolectric#11434](https://github.com/robolectric/robolectric/issues/11434)(사용자 쪽 JVM 인자로 안내하고 닫힘) |
| 해소 | 2026-12-04, updateTechDebt (커밋 전). Robolectric [4.18](https://github.com/robolectric/robolectric/releases/tag/robolectric-4.18)의 [#11354](https://github.com/robolectric/robolectric/pull/11354) |

## 현상

Robolectric 4.17부터 SDK 37 android-all jar를 쓰면 `ApplicationSharedMemory`가 `FileDescriptor`의 내부 필드를 바꾸는데, Robolectric의 `AndroidInterceptors$FileDescriptorInterceptor`는 이를 `jdk.internal.access.SharedSecrets`로 흉내 낸다. JDK 17 이상에서는 `java.base`가 이 패키지를 공개하지 않아 `IllegalAccessException: ... does not export jdk.internal.access to unnamed module`로 모든 호스트 테스트가 실패한다.

메인테이너는 #11434에서 Robolectric 자체 빌드의 `TestTaskConfiguration.kt`처럼 사용자가 JVM 인자를 붙이라고 안내하고 이슈를 닫았다.

## 지금 처리

없음. `build-logic/convention/src/main/kotlin/io/github/taetae98coding/diary/buildlogic/primitive/AndroidHostTestPrimitivePlugin.kt`의 `configureTestJvmArgs()`가 `testAndroidHostTest`에 붙이던 `--add-opens=java.base/jdk.internal.access=ALL-UNNAMED`를 지웠다.

## 해소 방법

해소했다. 다시 `IllegalAccessException: ... does not export jdk.internal.access`가 나면 그 테스트가 `ApplicationSharedMemory` 밖의 어느 경로로 `FileDescriptor.setInt$`·`getInt$`·`release$`에 닿는지 스택으로 확인한다. `FileDescriptorInterceptor`는 4.18.1에도 남아 있어 그 경로에서는 여전히 `SharedSecrets`를 쓴다. 우리 코드로 피할 수 없으면 `configureTestJvmArgs()`를 되살리고 이 항목을 다시 연다.

## 근거

- 354eaaa5f 커밋 메시지: `Robolectric은 이를 jdk.internal.access의 SharedSecrets로 흉내 내는데 JDK 17 이상에서는 이 패키지가 닫혀 있어 모든 호스트 테스트가 실패한다.`
- [robolectric/robolectric#11434](https://github.com/robolectric/robolectric/issues/11434) "SDK 37 throws IllegalAccessException"(2026-08-30 닫힘, 2026-12-04 확인)
- [robolectric/robolectric#11354](https://github.com/robolectric/robolectric/pull/11354) "Shadow ApplicationSharedMemory.create() to avoid FileDescriptor.setInt$"(2026-11-03 병합, 4.18 릴리스 노트에 포함). 앱 시작 때 모든 테스트가 지나던 경로를 shadow가 대신해 인터셉터에 닿지 않는다.
- `sandbox-4.18.1.jar`의 `AndroidInterceptors$FileDescriptorInterceptor`는 여전히 `jdk.internal.access.SharedSecrets`를 부른다(`javap`, 2026-12-04 확인). 4.19-beta-1 릴리스 노트에도 관련 변경이 없다.
- 2026-12-04 SDK 고정을 푼 뒤([Robolectric 테스트를 SDK 36으로 고정함](robolectric-sdk-36-pin.md)) JVM 인자 없이 `./gradlew testAndroidHostTest --continue --rerun`을 돌려 `IllegalAccessException`·`jdk.internal.access` 실패가 하나도 없었다.
