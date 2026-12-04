# 고칠 수 없는 Gradle·AGP 경고

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 수용한 경고 |
| 기록 | 2026-11-17 경고 정리, 2026-12-03 Kotlin 2.5.0 업그레이드 |
| 기준 | AGP 9.4.1, androidx.baselineprofile 1.5.0(`androidxBenchmark`), Gradle 9.8.2 |
| 해소 신호 | 아래 표의 각 플러그인이 고친 버전 |

## 현상과 지금 처리

| 경고 | 나는 곳 | 그대로 두는 이유 |
| --- | --- | --- |
| Gradle deprecation `Configuration.setVisible` | AGP 9.4.1 내부(`BasePlugin.createAndroidJdkImageConfiguration`) | 플러그인 내부 코드라 우리 코드로 고칠 수 없다 |
| Gradle deprecation: Project 객체로 의존성 표기 | androidx.baselineprofile 1.5.0 내부(`BaselineProfileConsumerAgpPlugin.onVariants`) | 플러그인 내부 코드다. 고친 버전은 1.6.0-alpha뿐이다 |
| AGP "'commonTest' source directory exists, but android host tests are not enabled" | `core:datastore:impl` | commonTest에는 testcode-wave 규칙대로 Arb 생성 규칙만 있다. host test 켜기, `android.sync.suppressAgpWarnings=GENERIC`, Arb를 jvmTest로 옮기기는 사용자가 거절했다(2026-11-17) |

## 해소 방법

- AGP나 androidx.baselineprofile을 올릴 때 경고가 사라졌는지 빌드 출력으로 확인하고, 사라진 줄은 표에서 지운다. 표가 비면 상태를 `해소`로 바꾼다.
- `core:datastore:impl`의 commonTest 경고는 testcode-wave의 Arb 배치 규칙이 바뀔 때만 다시 본다.
