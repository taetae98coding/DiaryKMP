# iOS 릴리스 archive를 공백 없는 스킴 사본으로 실행함

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 해소 | 2026-12-04, updateTechDebt (커밋 전) |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 7f432d690(2026-09-25, Kotlin 2.4.20) |
| 기준 | Kotlin 2.5.0(Swift export `xcodeIntegration`, SwiftPM import), 러너 기본 Xcode |
| 해소 신호 | Kotlin Gradle 플러그인이 공백이 든 Xcode 중간 경로를 처리하는 릴리스. 추적 이슈는 찾지 못했다 |

## 현상

스킴 이름 `DiaryApp Real`의 공백이 `xcodebuild archive`의 중간 경로에 들어가면, Kotlin이 Xcode 빌드 안에서 돌리는 SPM 빌드가 경로를 공백에서 끊어 modulemap을 찾지 못하고 실패한다. 로컬 `build`(DerivedData 경로)에서는 드러나지 않고 archive 경로에서만 실패한다.

## 지금 처리

`.github/workflows/release.yml`의 iOS 잡이 `📋 공백 없는 archive용 스킴 준비` 단계에서 `DiaryApp Real.xcscheme`을 `DiaryAppRealCI.xcscheme`으로 복사하고, `🏗️ RealRelease archive`가 `-scheme DiaryAppRealCI`로 archive한다. 저장소의 스킴 이름은 그대로 둔다.

도입 당시는 Kotlin 2.4.20의 `swiftExport {}` DSL이었고, 그 뒤 2.5.0의 `export { swift { xcodeIntegration {} } }`와 SwiftPM import로 바뀌어 지금도 실패하는지는 다시 확인하지 않았다.

## 해소 방법

Kotlin을 올릴 때, 또는 이 우회가 아직 필요한지 확인할 때 다음을 한다.

1. 로컬에서 `xcodebuild archive -project iosApp/DiaryApp.xcodeproj -scheme "DiaryApp Real" -configuration RealRelease -destination 'generic/platform=iOS' -archivePath <임시 경로>`를 서명 없이(`CODE_SIGNING_ALLOWED=NO`) 돌린다.
2. modulemap 오류 없이 끝나면 `release.yml`의 스킴 복사 단계를 지우고 archive의 `-scheme`을 `"DiaryApp Real"`로 바꾼다. 다음 수동 배포 실행에서 iOS 잡이 통과하는지 본다.
3. 이 항목의 상태를 `해소`로 바꾼다.

실패가 그대로면 오류 출력과 함께 JetBrains YouTrack에 이슈를 올리고 링크를 해소 신호에 적는다.

## 해소 기록

2026-12-04 로컬(Xcode 27.2, Kotlin 2.5.0)에서 원래 스킴으로 서명 없이 archive했다.

```sh
xcodebuild archive -project iosApp/DiaryApp.xcodeproj -scheme "DiaryApp Real" -configuration RealRelease \
  -destination 'generic/platform=iOS' -derivedDataPath "<공백 든 임시 경로>" -archivePath <임시 경로>/Diary.xcarchive CODE_SIGNING_ALLOWED=NO
```

중간 경로가 `ArchiveIntermediates/DiaryApp Real/...`이고 DerivedData 경로에도 공백이 있었지만, Xcode 빌드 안의 `:app:ios:embedSwiftExportForXcode`(SwiftPM import `fetchSyntheticImportProjectPackages`, `iosArm64SwiftExport`, `linkSwiftExportBinaryReleaseStaticIosArm64` 포함)가 modulemap 오류 없이 끝나고 `** ARCHIVE SUCCEEDED **`가 나왔다. Kotlin 2.5.0의 `export { swift { xcodeIntegration {} } }`·SwiftPM import 구성에서는 더 실패하지 않으므로 `.github/workflows/release.yml`의 스킴 복사 단계를 지우고 archive의 `-scheme`을 `"DiaryApp Real"`로 바꿨다.

서명(임시 키체인·`-allowProvisioningUpdates`)은 경로에 영향을 주지 않지만 로컬에서 확인하지 않았다. 다음 수동 배포 실행에서 iOS 잡의 `🏗️ RealRelease archive`가 통과하는지 본다. 실패하면 이 항목을 다시 열고 스킴 사본 단계를 되돌린다.

## 근거

- `.github/workflows/release.yml`의 주석: `스킴 이름의 공백이 archive 중간 경로를 가르면 Kotlin SPM 빌드가 modulemap을 찾지 못하므로 공백 없는 사본으로 archive한다.`
- JetBrains YouTrack과 웹 검색에서 같은 증상의 이슈를 찾지 못했다(2026-12-04).
