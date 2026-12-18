# Guava가 참조하는 j2objc 주석이 없어 R8 경고를 끔

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 수용한 경고 |
| 기록 | 2026-12-06, develop. 해소 2026-12-16, checkTechDebt |
| 기준 | Guava 33.2.1(`androidx.camera:camera-compose` 1.7.0의 전이 의존성, Android 런타임 변형), AGP 9.5.3 |
| 해소 신호 | 전이 Guava가 바뀔 때. Android 런타임 변형이 `com.google.j2objc:j2objc-annotations`를 다시 의존성에 넣으면 규칙이 필요 없다 |

## 현상

CameraX 1.7.0으로 올리면서 전이 Guava가 32.0.1-android에서 33.2.1로 바뀌었다. 33.2.1은 Gradle 모듈 메타데이터로 Android 런타임 변형을 고르는데, 이 변형은 `j2objc-annotations`를 의존성에 넣지 않는다. 그런데 Guava 클래스(`AbstractFuture`, `ImmutableMap`, `MapMakerInternalMap` 등)는 여전히 `com.google.j2objc.annotations.ReflectionSupport`·`RetainedWith`·`Weak`를 참조한다. 그래서 `:app:android:minifyRealReleaseWithR8`이 `Missing classes detected while running R8`로 실패했다. Release run `47661346202`의 Android 잡에서 드러났다. 단위 테스트 CI는 릴리스 축소를 하지 않아 잡지 못했다.

## 지금 처리

`app/android/proguard-rules.pro`에 `-dontwarn com.google.j2objc.annotations.**`를 두고 `app/android/build.gradle.kts`의 release `proguardFiles`에 더했다. 이 주석들은 J2ObjC 변환용 표시라 Android 런타임에서 읽지 않는다.

## 해소 방법

1. CameraX나 Guava 전이 버전이 바뀌면 `app/android/dependencies/realReleaseRuntimeClasspath.txt`에 `com.google.j2objc:j2objc-annotations`가 다시 들어왔는지 본다.
2. 들어왔으면 규칙을 지우고 `./gradlew :app:android:bundleRealRelease -Pbuildkonfig.flavor=real`이 통과하는지 확인한 뒤 이 항목을 `해소`로 바꾼다. 다른 규칙이 남지 않으면 `proguard-rules.pro`와 `proguardFiles`의 참조도 지운다.

## 근거

- `./gradlew :app:android:dependencyInsight --configuration realReleaseRuntimeClasspath --dependency com.google.guava:guava`: `androidRuntimeElements` 변형, `androidx.camera:camera-compose:1.7.0`이 끌어옴
- `realReleaseRuntimeClasspath.txt` baseline 비교: `com.google.j2objc:j2objc-annotations:2.8` 제거, `guava:32.0.1-android` → `33.2.1-jre`
- 2026-12-16 해소: QR 스캔을 시스템 스캐너로 바꾼 866855606에서 CameraX가 빠져 `realReleaseRuntimeClasspath.txt`의 Guava가 `32.0.1-android`로 돌아왔고 `com.google.j2objc:j2objc-annotations:2.8`이 다시 들어왔다. 규칙을 지우고 `./gradlew :app:android:minifyRealReleaseWithR8 -Pbuildkonfig.flavor=real`이 통과했다. 같은 날 UseCase 이름 유지 규칙도 지워 남은 규칙이 없으므로 `proguard-rules.pro`와 `proguardFiles`의 참조도 지웠다.
