# Swift export가 `Throwable`과 `description` 멤버를 내보내지 않음

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 4025c0031(2026-11-08, App Intents) |
| 기준 | Kotlin 2.5.0(Swift export, `swift-export-embeddable` 2.5.0) |
| 해소 신호 | `description` 멤버: [KT-90497](https://youtrack.jetbrains.com/issue/KT-90497) "Swift Export: member properties named `description` / `debugDescription` / `hash` / `hashValue` are silently dropped" 해결. `Throwable`: Kotlin을 올릴 때마다 아래 `KotlinError` 확인 항목을 다시 본다 |

## 현상

- Swift export는 `NSObject.description`과 이름이 겹치는 Kotlin 멤버 `description`을 조용히 빼, Swift에서 읽으면 `NSObject`의 값이 나온다.
- Swift export는 `kotlin.Throwable`을 내보내지 않아, Swift가 받은 `KotlinError`가 감싼 예외의 `message`를 Swift 타입으로 읽을 수 없다. 대신 Swift export 런타임의 `KotlinError.description`이 감싼 예외의 `message`를 돌려준다. 이 형식은 문서화되지 않았다.

## 지금 처리

- `app/ios/src/commonMain/kotlin/io/github/taetae98coding/diary/DiaryAppActionItem.kt` 등 앱 동작 모델이 설명 필드를 `tagDescription`·`placeDescription`처럼 종류 이름을 붙여 내보낸다(`DiaryAppActionItem.kt`, `DiaryTagAppAction.kt`, `DiaryPlaceAppAction.kt`, `DiaryMemoAppAction.kt`, `DiaryChecklistAppAction.kt`, `DiaryDDayAppAction.kt`, `DiaryRoutineAppAction.kt`, `DiaryQrAppAction.kt`, `DiaryContactAppAction.kt`).
- `iosApp/DiaryApp/AppIntent/Core/AppIntentError.swift`의 `appAction`이 `catch let error as KotlinError`로 잡아 `error.description`을 실패 사유로 쓴다. `Throwable`을 캐스팅해 `message`를 꺼내던 Kotlin 도우미 `DiaryAppActionFailure`는 2026-12-04 사용자 결정으로 지웠다. 이제 코드 우회는 없고, 문서화되지 않은 `KotlinError.description` 형식에 기댄다.

## 해소 방법

1. Kotlin을 올릴 때 KT-90497의 상태와 `swift-export-embeddable`의 `swift/KotlinRuntimeSupport.swift`를 확인한다.
   - `KotlinError.description`이 여전히 `__root____getExceptionMessage__...`로 감싼 예외의 `message`를 돌려주는지(없을 때만 `KotlinException(...)`). 형식이 바뀌면 단축어·Siri 실패 문구가 바뀌므로 `appAction`의 사유 계산을 다시 정한다.
   - `raiseKotlinError`가 감싼 객체가 `Error`가 아닐 때만 `KotlinError`로 감싸는지. 내보낸 API가 `Throwable`을 참조해 `KotlinStdlib`가 생기거나 Swift export가 `Throwable`을 내보내면 예외가 `KotlinError`가 아닌 그 타입으로 던져져 `catch let error as KotlinError`가 잡지 못한다. 그때는 `appAction`이 그 타입에서 `message`를 읽도록 바꾼다.
   - `xcodebuild` DevDebug 빌드의 `ExportedKotlinPackages`에 `Throwable`이 생겼는지.
2. `description`이 해결되면 앱 동작 모델의 필드 이름을 `description`으로 되돌릴지 정한다. Swift 쪽(App Intents) 호출부와 단축어에 노출된 이름이 바뀌므로 함께 고친다.
3. `xcodebuild`로 iOS 빌드를 확인하고, 필드 이름까지 정리했으면 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- [KT-90497](https://youtrack.jetbrains.com/issue/KT-90497)(2026-12-04 기준 Submitted)
- 코드 주석: `AppIntentError.swift`, `DiaryAppActionItem.kt`
- Kotlin 2.5.0 문서([Mappings](https://github.com/JetBrains/kotlin-web-site/blob/master/docs/topics/native/native-swift-export-mappings.md))는 `Throwable`이 `Swift.Error`를 따르고 내보낸 예외는 `catch let error as MyException`으로 잡으며, 내보내지 않은 예외 타입만 `KotlinError`로 온다고 한다. 우리 예외는 도메인 모듈의 타입이라 `KotlinError`로 온다.
- `swift-export-embeddable` 2.4.21·2.5.0의 `KotlinRuntimeSupport.swift`에서 `KotlinError.description`은 감싼 예외의 `message`를 돌려주고, 없으면 `KotlinException(<감싼 객체의 description>)`을 돌려준다. `raiseKotlinError`는 감싼 객체가 `Error`이면 `KotlinError`로 감싸지 않는다.
- 지운 `DiaryAppActionFailure.reason(error: Any)`는 `Any`를 받았으므로 내보낸 API에 `Throwable` 참조를 만들지 않았다. 지워도 예외가 `KotlinError`로 감싸지는 조건은 그대로다.
- 2026-12-04 실측(Kotlin 2.5.0, DevDebug 시뮬레이터 빌드): 임시 코드로 `appAction` 안에서 Kotlin `suspend` 함수가 `IllegalStateException("probe-message 확인")`을 던지게 하자 `AppIntentError.failure`의 사유가 `probe-message 확인`이었다. message가 없는 `IllegalStateException()`은 `KotlinException(kotlin.IllegalStateException)`이었고, 지운 도우미도 이때는 `error.description`으로 넘어갔으므로 같은 값이다. 확인 뒤 임시 코드는 지웠다.
