# 기술 부채 기록

이 폴더는 지금은 그대로 두지만 나중에 다시 처리할 판단을 모은다. 라이브러리·도구의 버그를 피하려고 넣은 우회, 도구가 지원하지 않아 미룬 적용, 고치지 않기로 한 경고가 대상이다. 처리할 때가 되면 이 목록만 보고 무엇을 언제 되돌리거나 적용할지 고를 수 있게 한다.

[제품 문서](../README.md)가 아니므로 스펙을 대신하지 않는다. 사용자가 관찰하는 결과가 달라지는 판단은 스펙이 소유하고, 여기에는 그 판단을 미룬 기술적 이유만 둔다.

## 기록하는 때

다음 중 하나를 코드나 설정에 남기면 같은 작업에서 항목을 만든다.

| 종류 | 예 |
| --- | --- |
| 우회 | 라이브러리·컴파일러 버그를 피하는 설정이나 코드. 이슈가 고쳐지면 지운다 |
| 보류 | 쓰고 싶은 기능이나 버전을 도구·라이브러리가 지원하지 않아 미룬 것. 지원되면 적용한다 |
| 수용한 경고 | 우리 코드로 고칠 수 없거나, 고치는 비용이 더 커서 그대로 두기로 한 빌드·테스트 경고 |

규칙 문서가 이미 정한 일반 기준(예: [di.md](../../.claude/rules/di.md)의 `@Inject internal constructor`)은 항목으로 만들지 않는다. 언젠가 되돌리거나 다시 볼 조건이 있는 것만 둔다.

## 항목 파일

항목 하나를 파일 하나로 둔다. 여러 worktree에서 동시에 항목을 더해도 같은 파일을 고치지 않고, 해소한 항목을 따로 닫을 수 있다. 파일 이름은 내용을 드러내는 kebab-case로 짓는다. 같은 원인으로 묶이는 우회 여러 개는 한 항목에 둔다.

각 항목은 다음 순서로 쓴다.

```markdown
# <제목>

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 / 해소 |
| 종류 | 우회 / 보류 / 수용한 경고 |
| 기록 | <날짜>, <브랜치나 커밋> |
| 기준 | <판단 근거가 된 버전. 예: Kotlin 2.5.0, spotless 8.12.0> |
| 해소 신호 | <다시 볼 조건. 이슈 링크, 지원 릴리스> |

## 현상
## 지금 처리
<코드·설정 위치를 파일 경로로 적는다>
## 해소 방법
<신호가 오면 할 일과 확인 방법>
## 근거
```

- **기준**에는 판단에 쓴 버전을 적는다. 버전 값은 `gradle/libs.versions.toml`이 소유하므로, 카탈로그의 버전이 기준과 달라지면 그 항목은 다시 볼 대상이다.
- 코드의 주석에는 왜 그렇게 했는지와 이슈 링크만 남기고, 해소 신호와 되돌리는 절차는 항목이 소유한다.
- 해소하면 파일을 지우지 않고 상태를 `해소`로 바꾸고 해소한 날짜와 커밋을 적은 뒤 아래 목록의 `해소` 표로 옮긴다. 같은 문제가 다시 생겼을 때 찾을 수 있게 한다.

## 다시 보는 때

- 라이브러리·도구·Kotlin 버전을 올릴 때 `열림` 항목의 해소 신호가 그 버전에 해당하는지 확인한다.
- 사용자가 기술 부채 정리를 요청하면 `열림` 항목을 종류별로 보고하고, 사용자가 고른 것만 작업 iterator로 처리한다.

## 목록

### 열림

| 항목 | 종류 | 기준 | 해소 신호 |
| --- | --- | --- | --- |
| [Swift export가 binaryTarget xcframework를 찾지 못함](swift-export-binary-target-search-path.md) | 우회 | Kotlin 2.5.0 | [KT-91226](https://youtrack.jetbrains.com/issue/KT-91226) 해결 |
| [Kotlin 2.5 문법을 포맷·정적 분석 도구가 파싱하지 못함](kotlin-2-5-syntax-tooling-support.md) | 보류 | spotless 8.12.0(ktlint 1.8.0), detekt 2.0.0-alpha.8 | spotless의 ktlint 2.x 지원, detekt의 companion block 오탐 수정 |
| [고칠 수 없는 Gradle·AGP 경고](unfixable-build-warnings.md) | 수용한 경고 | AGP 9.5.3, androidx.baselineprofile 1.5.0, Kotlin 2.5.0 | 각 플러그인의 새 버전, `compose:testing`의 테스트나 타깃 추가 |
| [데스크톱 AOT·AppCDS가 Mac App Store 샌드박스 빌드에서 동작하지 않음](desktop-aot-sandbox.md) | 보류 | Compose Multiplatform 1.13.0 | Compose 플러그인이 샌드박스 서명 전 학습 실행이나 번들 밖 아카이브 위치를 지원 |
| [App Store pkg의 최소 OS를 앱과 맞추려고 jpackage에 resource 폴더를 직접 넘김](mac-app-store-pkg-minimum-os.md) | 우회 | Compose Multiplatform 1.13.0 | Compose가 pkg 단계에도 `--resource-dir`을 넘김([compose-multiplatform#5817](https://github.com/JetBrains/compose-multiplatform/pull/5817) master 머지, 1.13.0 다음 릴리스) |
| [Robolectric 테스트 사이에 `AndroidUiDispatcher` 예약 상태를 리플렉션으로 비움](robolectric-android-ui-dispatcher-reset.md) | 우회 | Compose UI 1.13.0, Robolectric 4.18.1 | 테스트 규칙이나 Robolectric이 예약 상태를 초기화 |
| [Robolectric 테스트 사이에 `FileProvider` 경로 캐시를 리플렉션으로 비움](robolectric-file-provider-cache-reset.md) | 우회 | androidx.core(전이), Robolectric 4.18.1 | 공개 초기화 방법, 또는 `sCache` 필드 변경 |
| [MockK agent가 남기는 CDS 경고를 클래스 공유를 꺼서 숨김](mockk-cds-sharing-warning.md) | 수용한 경고 | MockK 1.14.13, JDK 25 | 부트 classpath를 늘리지 않는 MockK 릴리스([mockk#1120](https://github.com/mockk/mockk/issues/1120)) |
| [detekt 집계 태스크에 explicit API 모드를 직접 전달함](detekt-redundant-visibility-explicit-api.md) | 우회 | detekt 2.0.0-alpha.8 | detekt가 explicit API를 집계 태스크에도 전달([detekt#9063](https://github.com/detekt/detekt/issues/9063)은 NOT_PLANNED) |
| [Kotlin Beta 기능 안내를 설정으로 숨김](kotlin-beta-feature-notices.md) | 수용한 경고 | Kotlin 2.5.0 | Swift export·expect/actual 클래스의 Stable 릴리스 |
| [KMP Android 라이브러리가 KSP 리소스를 패키징하지 않아 직접 등록함](ksp-resources-kmp-android-library.md) | 우회 | AGP 9.5.3, KSP 2.3.15 | AGP나 KSP가 KSP 리소스를 자동 등록 |
| [AppFunction 함수를 진입점 클래스 하나에 모아 detekt 크기 경고를 끔](appfunction-single-entry-point.md) | 수용한 경고 | androidx.appfunctions 1.0.0, Android 16 | 여러 클래스의 함수를 모아 주는 컴파일러, 또는 최소 버전 상향 |
| [iOS 공유 확장이 응답자 사슬에서 찾은 앱 객체로 앱을 엶](ios-share-extension-open-app.md) | 우회 | iOS 배포 대상 26.5 | 공유 확장에서 앱을 여는 공개 API, 또는 지금 방식이 막히는 iOS |
| [Swift export가 `Throwable`과 `description` 멤버를 내보내지 않음](swift-export-throwable-description.md) | 우회 | Kotlin 2.5.0 | [KT-90497](https://youtrack.jetbrains.com/issue/KT-90497) 해결. `Throwable`은 Kotlin을 올릴 때 `KotlinError.description` 형식 재확인 |
| [supabase-kt의 내부 API `httpConfig`로 Ktor 플러그인을 설치함](supabase-internal-http-config.md) | 우회 | supabase-kt 3.9.0 | 공개 플러그인 API, 또는 `@SupabaseInternal` 제거 |
| [목록·상세 배치에서 entry의 영역을 공개 API로 알 수 없음](list-detail-pane-role-metadata.md) | 우회 | adaptive-navigation3 1.4.0-alpha01 | entry의 영역을 읽는 공개 API를 내놓는 릴리스 |
| [navigation3의 `rememberNavBackStack`이 요소 타입을 `NavKey`로 고정함](nav-back-stack-element-type.md) | 우회 | Navigation 3 1.2.0 | 요소 타입을 받는 오버로드 |
| [Robolectric NATIVE 픽셀 테스트를 SDK 36으로 고정함](robolectric-sdk-37-marquee-capture.md) | 우회 | Robolectric 4.18.1, Compose foundation 1.13.0 | Robolectric이나 Compose foundation 업데이트 |
| [Compose 1.13에서 다이얼로그 입력 칸을 처음 열 때 키보드가 간헐적으로 열리지 않음](compose-dialog-keyboard-intermittent.md) | 보류 | Compose Multiplatform 1.13.0 | 고쳐진 Compose foundation |
| [iOS 상태 표시줄 누름을 받으려고 Compose 본문마다 대신 받을 스크롤 뷰를 붙임](ios-status-bar-scroll-to-top-mirror.md) | 보류 | Compose Multiplatform 1.13.0 | Compose가 스크롤 영역을 `scrollsToTop` 대상에 올리거나 떠 있는 창을 알려 주는 공개 수단 제공 |
| [데스크톱 웹뷰를 Compose 아래에 그리고 입력 대상만 따로 고름](desktop-webview-below-compose.md) | 우회 | Compose Multiplatform 1.13.0, skiko 0.156.1 | Compose Desktop이 AppKit 뷰를 그리기 순서와 입력 판정 안에 두는 interop 제공 |
| [Style의 크기 속성이 intrinsic 측정에 보고되지 않아 크기를 Modifier로 남김](compose-style-size-intrinsic.md) | 보류 | Compose Multiplatform 1.13.0 | `StyleOuterNode`가 intrinsic 측정을 재정의하는 foundation 릴리스 |
| [Android 파일 올리기가 고른 파일을 영구 읽기 허락으로 다시 읽음](android-file-upload-reread-copy.md) | 보류 | androidx.work, Android 문서 선택 도구 | 50MB 사본 복사의 시간과 공간이 받아들일 만한지 확인 |
| [ProjectGuard가 main·test와 직접·전이 의존을 구분하지 못해 규칙으로 옮기지 못한 금지가 있음](project-guard-main-test-transitive.md) | 보류 | ProjectGuard 1.0.0-rc03 | 구성별 규칙이나 직접 의존만 보는 옵션을 지원하는 릴리스 |
| [ProjectGuard가 경로를 앞부분 일치로만 비교해 모듈 종류를 경로에서 계산함](project-guard-prefix-matching.md) | 우회 | ProjectGuard 1.0.0-rc03 | 경계가 있는 경로 매칭을 지원하는 릴리스 |
| [ProjectGuard가 Gradle 내부 API와 AGP 8.13.2에 기대어 루트의 AGP alias를 유지함](project-guard-gradle-agp-compat.md) | 우회 | ProjectGuard 1.0.0-rc03, Gradle 9.8.2, AGP 9.5.3 | Gradle 9·AGP 9를 지원한다고 밝힌 안정 릴리스. Gradle·AGP를 올릴 때마다 재확인 |

### 해소

| 항목 | 종류 | 해소 |
| --- | --- | --- |
| [coil의 Skia 디코더가 EXIF 방향을 무시함](coil-skia-exif-orientation.md) | 우회 | 2026-12-16, checkTechDebt |
| [목록·상세 배치의 상세 placeholder를 entry decorator가 감싸지 않음](list-detail-placeholder-decorator.md) | 우회 | 2026-12-16, checkTechDebt |
| [Guava가 참조하는 j2objc 주석이 없어 R8 경고를 끔](guava-j2objc-annotations-r8.md) | 수용한 경고 | 2026-12-16, checkTechDebt |
| [데스크톱 WebDetail에서 웹 페이지 영역과 겹친 스낵바가 웹 페이지에 가려짐](desktop-webview-snackbar-overlap.md) | 보류 | 2026-12-16, mapOverlay |
| [coil의 Skiko 버전 불일치 경고 제외](coil-skiko-version-mismatch.md) | 수용한 경고 | 2026-12-14, libUpdate |
| [테스트의 `ExperimentalCoroutinesApi` opt-in 경고](test-coroutines-opt-in-warnings.md) | 수용한 경고 | 2026-12-04, updateTechDebt |
| [Robolectric 테스트를 SDK 36으로 고정함](robolectric-sdk-36-pin.md) | 보류 | 2026-12-04, updateTechDebt |
| [Robolectric의 SDK 37 FileDescriptor 흉내에 `jdk.internal.access`를 열어 줌](robolectric-jdk-internal-access.md) | 우회 | 2026-12-04, updateTechDebt |
| [iOS 릴리스 archive를 공백 없는 스킴 사본으로 실행함](ios-archive-scheme-name-space.md) | 우회 | 2026-12-04, updateTechDebt |
| [맨 위로 돌아간 뒤 첫 스크롤에서 목록이 한 번 튕김](lazy-list-scroll-to-top-placement-bounce.md) | 보류 | 2026-12-04, updateTechDebt |
| [동기화 예약기 테스트가 WorkManager 내부 저장소를 리플렉션으로 읽음](workmanager-test-internal-work-spec.md) | 우회 | 2026-12-04, updateTechDebt |
