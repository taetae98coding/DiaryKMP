# KMP Android 라이브러리가 KSP 리소스를 패키징하지 않아 직접 등록함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 4025c0031(2026-11-08) |
| 기준 | AGP 9.5.3(`com.android.kotlin.multiplatform.library`), KSP 2.3.15, androidx.appfunctions 1.0.0 |
| 해소 신호 | AGP의 KMP Android 라이브러리 플러그인이나 KSP가 KSP 리소스 출력(`generated/ksp/<target>/<sourceSet>/resources`)을 `androidMain` 리소스로 자동 등록하는 릴리스. 추적 이슈는 찾지 못했다 |

## 현상

AppFunction 컴파일러는 서비스 설명 XML(`assets/`)을 KSP 리소스로 만든다. `com.android.library`에서는 KSP가 이 출력을 variant 리소스로 붙이지만, `com.android.kotlin.multiplatform.library`에서는 붙지 않아 AAR·APK에 XML이 빠지고 시스템이 AppFunction을 색인하지 못한다.

## 지금 처리

`work/appfunction/build.gradle.kts`의 `androidMain`이 `resources.srcDir(files(layout.buildDirectory.dir("generated/ksp/android/androidMain/resources")).builtBy("kspAndroidMain"))`로 KSP 리소스 출력 폴더를 직접 등록한다. KSP의 출력 경로 배치가 바뀌면 조용히 빈 폴더를 가리키게 되므로, KSP를 올린 뒤에는 결과물에 XML이 들어 있는지 본다.

## 해소 방법

AGP나 KSP를 올릴 때 릴리스 노트에서 KMP Android 라이브러리의 KSP 리소스 처리를 본다. 지원되면 다음을 한다.

1. `resources.srcDir(...)` 줄을 지운다.
2. `./gradlew :app:android:assembleDevDebug` 결과 APK의 `assets/`에 AppFunction XML(v1·v2)이 들어 있는지 `unzip -l`로 확인하고, `work:appfunction`의 `testAndroidHostTest`를 돌린다.
3. 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- `work/appfunction/build.gradle.kts`의 주석: `AppFunction 컴파일러가 서비스 설명 XML을 KSP 리소스(assets/)로 만들지만, KMP Android 라이브러리는 KSP 리소스를 패키징하지 않으므로 직접 등록한다.`
- [Android Gradle Library Plugin for KMP 설정](https://developer.android.com/kotlin/multiplatform/plugin): KSP 리소스 연결에 대한 안내 없음(2026-12-04 확인)
- google/ksp, JetBrains YouTrack에서 같은 증상의 이슈를 찾지 못했다(2026-12-04). 해소 신호를 구체화하려면 이슈를 새로 올리는 것을 고려한다.
- 2026-12-04 확인(AGP 9.4.1, KSP 2.3.15): `srcDir` 줄을 지우고 `./gradlew :work:appfunction:bundleAndroidMainAar :app:android:assembleDevDebug`를 돌리면 KSP는 `build/generated/ksp/android/androidMain/resources/assets/`에 `diary_app_functions.xml`·`diary_app_functions-v1.xml`을 만들지만, AAR의 `classes.jar`와 APK의 `assets/`에는 빠지고 라이브러리의 `assets/app_functions_schema.xsd`만 남는다. 줄을 되돌리면 AAR `classes.jar`와 APK `assets/`에 두 XML이 들어간다. 우회는 아직 필요하다.
- 2026-12-04 기준 KSP 최신은 2.3.15, AGP 최신 안정은 9.5.3이다(둘 다 사용 중). [AGP 9.5.0 릴리스 노트](https://developer.android.com/build/releases/agp-9-5-0-release-notes?hl=en)(9.5.1~9.5.3 포함)에서 KMP 라이브러리의 KSP 리소스 처리에 대한 언급은 찾지 못했다.
- 2026-12-04 AGP 9.5.3 상향 뒤 재확인: `srcDir` 줄을 지우고 `./gradlew :work:appfunction:bundleAndroidMainAar :app:android:assembleDevDebug`를 돌리면 9.4.1과 같이 KSP 출력에는 두 XML이 생기지만 AAR(`classes.jar`)과 APK `assets/`에는 `app_functions_schema.xsd`만 남는다. 줄을 되돌리면 두 곳 모두에 `diary_app_functions.xml`·`diary_app_functions-v1.xml`이 들어간다. 우회는 여전히 필요하다.
