# App Store pkg의 최소 OS를 앱과 맞추려고 jpackage에 resource 폴더를 직접 넘김

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-07, develop |
| 기준 | Compose Multiplatform 1.13.0(`AbstractJPackageTask`), jpackage(Zulu 25.0.5.1) |
| 해소 신호 | Compose 플러그인이 앱 이미지로 pkg를 만드는 단계(`package*Pkg`)에도 `--resource-dir`을 넘길 때. [compose-multiplatform#5817](https://github.com/JetBrains/compose-multiplatform/pull/5817)이 master에 머지됐고 1.13.0 다음 릴리스(1.14.0 예상)에 들어간다 |

## 현상

2.4.1 Release(run `47665985853`)의 macOS 잡이 TestFlight 업로드에서 다음 오류로 거절됐다.

```
Invalid product archive. The lowest minimum system version in the product definition property list, 10.11, must equal the LSMinimumSystemVersion value, 12.0. (90264)
```

- Compose는 `macOS.appStore = true`이면 `minimumSystemVersion`을 담은 `product-def.plist`를 jpackage resource 폴더에 쓴다. 하지만 `--resource-dir`은 앱 이미지를 만드는 단계(`createDistributable`)에만 넘기고, 그 앱 이미지로 pkg를 만드는 단계에는 넘기지 않는다.
- 그래서 pkg 단계의 jpackage가 자기 기본 `product-def.plist`(최소 OS 10.11)를 `productbuild --product`로 넘긴다. 그 결과 Distribution의 `allowed-os-versions`에 `12.0`과 `10.11`이 함께 들어간다.
- 같은 설정으로 2.4.0(2026-11-21)은 업로드가 통과했다. 그 사이 App Store 검증이 바뀐 것으로 보지만 확인하지 못했다. JDK 21과 25의 jpackage는 모두 같은 기본 파일을 쓰므로 JDK 교체와는 관계없다.

## 지금 처리

`app/jvm/build.gradle.kts`의 처리는 다음과 같다.

- `prepareMacPkgResources`가 `macMinimumSystemVersion`(iOS 배포 대상과 같은 값, 카탈로그의 `iosDeploymentTarget`)을 최소 OS로 담은 `build/macPkgResources/product-def.plist`를 만든다.
- App Store 빌드(`-Pdiary.mac.appStore=true`)일 때만 이름이 `Pkg`로 끝나는 `AbstractJPackageTask`의 `freeArgs`에 `--resource-dir`을 더한다.
- `macOS.minimumSystemVersion`도 같은 `macMinimumSystemVersion`을 쓴다.

2026-12-07에 App Store 메타데이터로 바꾼 앱 이미지로 jpackage pkg를 만들어 비교했다. 기본값은 `<os-version min="12.0"/>`과 `<os-version min="10.11" before="10.12"/>`를 함께 담고, resource 폴더를 넘기면 `12.0`만 담는다(당시 최소 OS 12.0 기준).

## 해소 방법

1. Compose를 올릴 때 `package*Pkg` 태스크가 만드는 `build/compose/tmp/packageReleasePkg.args.txt`에 `--resource-dir`이 들어가는지 본다.
2. 들어가면 `prepareMacPkgResources`와 `freeArgs` 설정을 지운다. 그다음 App Store pkg의 `Distribution`에 앱의 최소 OS만 남는지 `pkgutil --expand`로 확인하고 이 항목을 `해소`로 바꾼다.

## 근거

- `org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask`(compose-gradle-plugin 1.13.0): `--resource-dir`은 `appImage`가 없을 때만 추가하고, `product-def.plist`는 `macAppStore`일 때 `jpackageResources`에 쓴다(`javap -c`).
- jpackage `MacPkgPackager`(Zulu 25)와 `MacPkgBundler`(Temurin 21): App Store면 resource `product-def.plist`를 `--product`로 넘긴다. 기본 리소스의 `os`는 `10.11`이다.
