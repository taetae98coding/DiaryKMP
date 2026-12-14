# iOS SwiftPM 패키지 올리기

`swiftPMDependencies`로 받는 iOS SDK(firebase-ios-sdk, GoogleSignIn-iOS, ios-maps-sdk, SPM-NMapsMap)를 올릴 때 읽는다. Gradle과 Xcode가 자동으로 맞추지 않는 파일을 함께 갱신하고 `xcodebuild`로 확인한다. 카탈로그만 올리면 Kotlin 컴파일은 통과한 채 Xcode 빌드만 실패한다.

1. `libs.versions.toml`, firebase는 `iosApp/DiaryApp.xcodeproj/project.pbxproj`의 exactVersion도 바꾼다.
2. `compileKotlinIosSimulatorArm64`로 `.swiftpm-locks/**`를 다시 만든다.
3. `iosApp/KotlinMultiplatformLinkedPackage/subpackages/*/Package.swift`를 `.swiftpm-locks/default/swiftImport/subpackages`의 같은 파일로 바꾼다. 읽기 전용 파일이다.
4. `xcodebuild -resolvePackageDependencies -project iosApp/DiaryApp.xcodeproj`로 `Package.resolved`를 갱신한다.
5. `xcodebuild`에 실제 구성 이름(`-configuration DevDebug`)과 `-destination 'generic/platform=iOS Simulator'`를 넘겨 빌드한다.

`iosApp/Config/SwiftExportPackage.xcconfig`는 Swift export 버그의 우회다. 지우는 조건과 절차는 [docs/tech-debt](../../../docs/tech-debt/swift-export-binary-target-search-path.md)가 소유한다.
