# Swift export가 binaryTarget xcframework를 찾지 못함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-03, `advanced-kotlin-feature` 브랜치(Kotlin 2.5.0 업그레이드) |
| 기준 | Kotlin 2.5.0, Google Maps iOS SDK(`googleMapIos`) 11.4.0 |
| 해소 신호 | [KT-91226](https://youtrack.jetbrains.com/issue/KT-91226) "Swift Export fails for an spm dependency with binaryTarget" 해결 |

## 현상

Kotlin 2.5.0으로 올리면 Xcode 빌드가 `:app:ios:iosSimulatorArm64DebugBuildSPMPackage`에서 `GMSEmpty.m: error: Module 'GoogleMaps' not found`로 실패한다. Kotlin 2.4.21에서는 같은 Google Maps 버전으로 성공한다.

- 2.5.0부터 Swift export의 내부 SPM 패키지가 SwiftPM import의 `KotlinMultiplatformLinkedPackage`에 의존해, 내부 xcodebuild가 GoogleMaps를 함께 빌드한다.
- KGP는 내부 xcodebuild에 `TARGET_BUILD_DIR=dd-o-files`, `BUILT_PRODUCTS_DIR=dd-interfaces`를 따로 넘긴다. xcframework 헤더는 `dd-o-files/include`에 풀리는데 clang은 `dd-interfaces`만 찾는다.
- 소스가 있는 binaryTarget 래퍼는 GoogleMaps의 `GoogleMapsTarget` 하나라 이 타깃만 실패한다.
- KT-90005(Swift package 생성의 SwiftPM import 미지원, 2.5.20 예정)는 `swiftPackageIntegration`의 제약이고, 이 저장소가 쓰는 `xcodeIntegration`과는 관계없다.

## 지금 처리

- `iosApp/Config/SwiftExportPackage.xcconfig`: `HEADER_SEARCH_PATHS`와 `FRAMEWORK_SEARCH_PATHS`에 `$(TARGET_BUILD_DIR)`을 더한다.
- `iosApp/DiaryApp.xcodeproj/project.pbxproj`의 `embedSwiftExportForXcode` run script: gradlew 앞에서 `export XCODE_XCCONFIG_FILE="$SRCROOT/Config/SwiftExportPackage.xcconfig"`를 한다. run script 안에서만 살아 있어 Gradle이 띄우는 내부 xcodebuild에만 적용되고 앱 빌드 설정은 바뀌지 않는다.

환경변수로 `HEADER_SEARCH_PATHS`를 넘기는 방법은 내부 xcodebuild가 build setting으로 반영하지 않아 쓰지 않았다. GoogleMaps를 `swiftPMDependencies`에서 빼고 Xcode 프로젝트와 cinterop으로 직접 연결하는 방법은 구조 변경이 커서 택하지 않았다.

## 해소 방법

KT-91226이 고쳐진 Kotlin으로 올릴 때 다음을 한다.

1. `iosApp/Config/SwiftExportPackage.xcconfig`를 지우고 run script의 `XCODE_XCCONFIG_FILE` export 줄을 지운다.
2. `xcodebuild -project iosApp/DiaryApp.xcodeproj -scheme "DiaryApp Dev" -configuration DevDebug -destination 'generic/platform=iOS Simulator' build`가 성공하는지 확인한다.
3. 이 항목의 상태를 `해소`로 바꾼다.

KGP가 내부 디렉터리 배치(`dd-o-files`, `dd-interfaces`)를 바꾸면 이슈가 고쳐지기 전에도 우회가 깨질 수 있다. Kotlin을 올린 뒤 Xcode 빌드가 다시 실패하면 이 항목부터 본다.

## 근거

- KGP 2.5.0 `BuildSPMSwiftExportPackage.kt`, `SwiftExport.kt`(`swiftPMImportHasDependencies`일 때 linked package 의존을 붙인다. 끄는 옵션은 `disableSwiftPMImport`뿐)
- [Swift export 설정](https://kotlinlang.org/docs/native-swift-export-setup.html), [SwiftPM import](https://kotlinlang.org/docs/multiplatform/multiplatform-spm-import.html)
- 2026-12-03 대조 빌드: Kotlin 2.4.21 + Maps 11.4.0 성공, 2.5.0 + 11.4.0 실패, 2.5.0 + 11.3.0 실패, 2.5.0 + 우회 성공. 시뮬레이터 실행과 `iosArm64` Release 빌드는 확인하지 않았다.
- 2026-12-04 신호 점검: KT-91226은 Backlog(수정 버전 없음), Kotlin 최신 릴리스는 2.5.0이다.
