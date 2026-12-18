# iOS 공유 확장이 응답자 사슬에서 찾은 앱 객체로 앱을 엶

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-16, checkTechDebt (기존 코드 정리). 2026-11-14 c47410275에서 들어간 코드 |
| 기준 | iOS 배포 대상 26.5(`iosApp/DiaryApp.xcodeproj`의 `IPHONEOS_DEPLOYMENT_TARGET`) |
| 해소 신호 | 공유 확장이 포함 앱을 여는 공개 API(공유 확장에서 `NSExtensionContext.open(_:completionHandler:)`가 동작), 또는 새 iOS에서 지금 방식이 막힘 |

## 현상

공유 확장에는 포함 앱을 여는 공개 API가 없다. `NSExtensionContext.open(_:completionHandler:)`는 공유 확장에서 앱을 앞으로 가져오지 않고, `UIApplication.shared`는 확장에서 쓸 수 없다. iOS 18부터는 응답자 사슬에 `openURL:` 선택자를 보내는 예전 방식도 동작하지 않는다.

그래서 공유 확장은 응답자 사슬을 따라 올라가 만난 `UIApplication` 객체의 `open(_:options:completionHandler:)`로 앱의 딥링크를 연다. 문서화된 방식이 아니므로 새 iOS에서 막히거나 App Store 심사가 문제 삼을 수 있다. 막히면 공유한 내용으로 앱이 열리지 않고 공유 확장이 "앱을 열지 못했다"는 안내를 띄운다.

## 지금 처리

- `iosApp/DiaryShare/ShareViewController.swift`의 `openApp(content:)`와 `application(from:)`: 응답자 사슬에서 `UIApplication`을 찾아 딥링크를 열고, 찾지 못하거나 열지 못하면 실패 안내를 띄운다.

## 해소 방법

1. iOS SDK나 배포 대상을 올릴 때 공유 확장에서 포함 앱을 여는 공개 API가 생겼는지 릴리스 노트와 `NSExtensionContext` 문서를 본다.
2. 생겼으면 `openApp(content:)`를 그 API로 바꾸고 `application(from:)`을 지운다. 실제 기기에서 다른 앱(사진, Safari)의 공유 시트로 Diary를 골라 항목 추가 화면이 열리는지 본다.
3. 공개 API가 없어도 새 iOS에서 지금 방식이 막히면 스펙의 공유 진입 동작을 다시 정해야 하므로 `spec-wave`부터 다시 한다.

## 근거

- `ShareViewController.swift`의 주석: 공유 확장에는 앱을 여는 공개 API가 없고 iOS 18부터 `openURL:` 선택자가 동작하지 않는다.
- 2026-12-16 확인한 Apple Developer Forums 글들. Apple의 공식 답변은 없고, 개발자들은 응답자 사슬 방식이 iOS 26에서도 앱을 연다는 보고와 설정에 따라 막힌다는 보고를 함께 남겼다.
  - [Is traversing the responder chain to reach UIApplication.open supported from a Share Extension?](https://developer.apple.com/forums/thread/848791)
  - [Supported public API to open containing iOS app from Share Extension](https://developer.apple.com/forums/thread/824629)
  - [Share Extension stops silently on iOS 26](https://developer.apple.com/forums/thread/839811)
  - [iOS 18 ShareExtension openURL:](https://developer.apple.com/forums/thread/764570)
