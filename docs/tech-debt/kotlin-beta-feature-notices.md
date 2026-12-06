# Kotlin Beta 기능 안내를 설정으로 숨김

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 수용한 경고 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리) |
| 기준 | Kotlin 2.5.0, Room 3.0.3(`androidxRoom3`) |
| 해소 신호 | 아래 표의 각 기능이 Stable이 되는 Kotlin 릴리스 |

## 현상과 지금 처리

Beta 기능을 쓰면 Kotlin이 빌드마다 안내를 출력한다. 쓰기로 한 기능이라 안내만 끄고, 기능이 안정화되면 끄는 설정을 지운다.

| 안내 | 끄는 곳 | 쓰는 이유 | 해소 신호 |
| --- | --- | --- | --- |
| Swift export 실험 기능 안내 | `gradle.properties`의 `kotlin.swift-export.experimental.nowarn=true`(71c366cd8, 2026-10-27) | `app/ios`가 Swift export로 iOS 앱에 Kotlin을 노출한다 | Swift export가 Stable이 되는 Kotlin 릴리스([KT-90740](https://youtrack.jetbrains.com/issue/KT-90740), 2.6.0-Beta1 예정). [Swift export 문서](https://kotlinlang.org/docs/native-swift-export.html)의 안정성 표기 |
| expect/actual 클래스 Beta 경고 | `build-logic/.../primitive/RoomPrimitivePlugin.kt`의 `-Xexpect-actual-classes`(88e6db7e1, 2026-07-19) | Room이 데이터베이스 구현을 `expect`/`actual` 클래스로 생성한다 | expect/actual 클래스 안정화([KT-64130](https://youtrack.jetbrains.com/issue/KT-64130)). [Expected and actual declarations](https://kotlinlang.org/docs/multiplatform/multiplatform-expect-actual.html) 문서의 Beta 표기가 사라질 때 |

`-Xexpect-actual-classes`는 언어 기능을 켜는 플래그가 아니라 Beta 경고를 끄는 플래그라 [gradle.md](../../.claude/rules/gradle.md)의 `Kotlin 실험 언어 기능 플래그`(모든 모듈에 `KotlinPrimitivePlugin`에서 켬)와 달리 Room 모듈에만 둔다.

## 해소 방법

Kotlin을 올릴 때 릴리스 노트와 위 문서의 안정성 표기를 본다. 해당 기능이 Stable이 되었으면 다음을 한다.

1. 해당 설정 줄을 지운다.
2. Swift export: `./gradlew :app:ios:embedSwiftExportForXcode`나 iOS 빌드 출력에 안내가 다시 나오지 않는지 본다. expect/actual: Room 모듈(`core:database:impl` 등)의 컴파일 출력에 Beta 경고가 없는지 `--rerun`으로 본다.
3. 표에서 그 줄을 지우고, 표가 비면 상태를 `해소`로 바꾼다.

## 근거

- 71c366cd8 커밋 메시지: `Swift Export 실험 기능 안내는 로컬과 CI 모두 숨긴다.`
- [Expected and actual declarations](https://kotlinlang.org/docs/multiplatform/multiplatform-expect-actual.html): expect/actual 클래스는 Beta이며 `-Xexpect-actual-classes`로 경고를 끈다
- [Swift export](https://kotlinlang.org/docs/native-swift-export.html): 2026-12-04 기준 Stable 아님
- 2026-12-04 확인: 최신 Kotlin은 2.5.0(2026-12-02)이다. Swift export는 2.5.0-Beta2에서 Beta가 되었고([KT-86791](https://youtrack.jetbrains.com/issue/KT-86791)), 안정화([KT-90740](https://youtrack.jetbrains.com/issue/KT-90740))는 Backlog·2.6.0-Beta1 예정이다. KGP 2.5.0의 `SwiftExportTask`는 여전히 `kotlin.swift-export.experimental.nowarn`이 없으면 실험 기능 안내를 낸다. expect/actual 클래스 안정화 로드맵([KT-64130](https://youtrack.jetbrains.com/issue/KT-64130))은 Open이다. 경고를 낸 이슈 KT-61573은 2023년에 닫힌 작업이라 해소 신호로 쓰지 않는다.
