# coil의 Skiko 버전 불일치 경고 제외

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 수용한 경고 |
| 기록 | 2026-12-04, `libUpdate` 브랜치(Compose Multiplatform 1.13.0 업그레이드) |
| 기준 | Compose Multiplatform 1.13.0(Skiko 0.156.1), coil 3.6.3(Skiko 0.150.1) |
| 해소 신호 | Compose Multiplatform 1.13의 Skiko(0.156.x)로 빌드한 coil 릴리스 |
| 해소 | 2026-12-14, libUpdate (커밋 전). coil 3.7.0 |

## 현상

Compose Multiplatform 1.13.0의 Gradle 플러그인이 JVM·iOS 클래스패스의 Skiko 버전이 서로 다르면 모듈마다 `Skiko dependencies' versions are incompatible`를 출력한다. 최신 coil 3.6.3의 `coil-core`가 Skiko 0.150.1을 요구하고 Compose가 0.156.1로 올려, Compose 모듈을 컴파일할 때마다 경고가 난다(전체 컴파일에서 74건). 1.13.0-rc01에서도 같은 조합이었고, 그 뒤로 앱은 0.156.1로 실행되어 왔다.

## 지금 처리

`build-logic`의 `ComposePrimitivePlugin.configureDependencyCompatibility()`가 1.13.0에 추가된 `compose { dependencyCompatibility { exclude("io.coil-kt.coil3") } }`로 coil만 검사에서 뺀다. 다른 라이브러리의 Skiko 불일치는 계속 경고한다.

## 해소 방법

coil을 올릴 때 `coil-core-jvm` POM의 `skiko-awt` 버전이 카탈로그의 `jetbrainsCompose`가 쓰는 Skiko와 같은지 본다. 같으면 다음을 한다.

1. `configureDependencyCompatibility()`와 그 호출을 지운다.
2. `./gradlew :app:jvm:compileKotlinJvm --no-build-cache`의 출력에 Skiko 경고가 없는지 확인한다.
3. 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- [Compose Multiplatform 1.13.0 릴리스 노트](https://github.com/JetBrains/compose-multiplatform/releases): `Allow excluding libraries from the dependency compatibility check via compose { dependencyCompatibility { } } extension` ([#5694](https://github.com/JetBrains/compose-multiplatform/pull/5694))
- `io.coil-kt.coil3:coil-core-jvm:3.6.3` POM의 `org.jetbrains.skiko:skiko-awt:0.150.1` 의존(2026-12-04 확인)
- 2026-12-04 신호 점검: coil 최신 릴리스는 3.6.3이다. coil `main`은 2026-12-02 Compose Multiplatform 1.13.0·Skiko 0.156.1로 올렸으므로([coil-kt/coil#3579](https://github.com/coil-kt/coil/pull/3579)) 그다음 coil 릴리스가 해소 신호다.
- 2026-12-14 해소: `io.coil-kt.coil3:coil-core-jvm:3.7.0` POM이 `skiko-awt:0.156.1`을 의존해 Compose Multiplatform 1.13.0(`ui-graphics-desktop` POM의 Skiko 0.156.1)과 같다. `configureDependencyCompatibility()`를 지운 뒤 `./gradlew :app:jvm:compileKotlinJvm --no-build-cache --rerun-tasks` 출력에 Skiko 경고가 없었다.
