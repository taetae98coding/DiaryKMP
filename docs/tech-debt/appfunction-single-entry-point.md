# AppFunction 함수를 진입점 클래스 하나에 모아 detekt 크기 경고를 끔

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 수용한 경고 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 4025c0031(2026-11-08) |
| 기준 | androidx.appfunctions 1.0.0(`androidxAppfunctions`), Android 16(API 36) |
| 해소 신호 | AppFunction 컴파일러가 진입점 밖(다른 클래스·파일)에 선언한 함수를 한 서비스로 모아 주는 릴리스, 또는 AppFunction을 켜는 최소 Android 버전이 앱마다 서비스 여러 개를 색인하는 버전이 될 때 |

## 현상

AppFunction 컴파일러는 `@AppFunctionServiceEntryPoint`를 단 클래스에 직접 선언한 함수만 읽고, Android 16은 앱마다 AppFunction 서비스 하나만 색인한다. 그래서 MCP 도구와 같은 97개 동작의 함수를 모두 한 클래스에 둬야 하고, 이 클래스가 2,282줄이 되어 detekt의 `TooManyFunctions`·`LargeClass`에 걸린다.

## 지금 처리

- `work/appfunction/src/androidMain/kotlin/io/github/taetae98coding/diary/work/appfunction/DiaryAppFunctionServiceEntryPoint.kt`가 `@Suppress("TooManyFunctions", "LargeClass")`를 달고, 도메인마다 region 하나로 나눈다. 함수 본문은 `work:appaction`의 `XxxAppAction`을 부르고 결과·오류 타입만 바꾸게 해 클래스에 로직을 두지 않는다.
- 같은 이유로 Android 16이 v1 XML만 읽으므로 `work/appfunction/build.gradle.kts`가 `appfunctions:generateV1Xml`을 켜 v1·v2 XML을 함께 만든다.

## 해소 방법

androidx.appfunctions를 올리거나 AppFunction의 최소 Android 버전을 올릴 때 다음을 본다.

1. 릴리스 노트에서 여러 클래스에 나눈 함수를 한 서비스로 모으는 방법(다른 클래스의 `@AppFunction` 수집, 여러 진입점 색인)이 생겼는지 확인한다.
2. 생겼으면 도메인 region마다 클래스를 나누고 `@Suppress`를 지운다. 생성된 `diary_app_functions` XML의 함수 수가 바뀌지 않는지와 `work:appfunction` 테스트로 확인한다.
3. 최소 버전이 v2 XML만으로 색인되는 버전이 되면 `generateV1Xml`도 지운다.
4. 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- 4025c0031 커밋 메시지: `Android 16은 앱마다 AppFunction 서비스 하나만 색인하고 v1 XML만 읽으므로 진입점 하나에 모든 함수를 두고 v1·v2 XML을 함께 만든다.`
- [AppFunctions 릴리스 노트](https://developer.android.com/jetpack/androidx/releases/appfunctions): `All AppFunction annotation must be declared within the AppFunctionService that is annotated with AppFunctionServiceEntryPoint`(1.0.0-alpha10)
- 2026-12-04 신호 점검: 최신은 1.1.0-alpha01(2026-12-02)이고 릴리스 노트는 `@AppFunctionBehaviorHints`, `AppInteractionSession` 오버로드, API 36 메타데이터 이벤트 수정뿐이라 여러 클래스 수집이나 여러 진입점 색인은 없다.
