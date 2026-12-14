# Diary KMP 지침

Kotlin Multiplatform(Android·iOS·JVM) 다이어리 앱이다. 이 문서에는 코드와 `settings.gradle.kts`·`build-logic`에서 유추할 수 없는 판단 기준과 라우팅만 둔다. 절차는 스킬이, 코드 규칙은 규칙 문서가, 어기면 안 되는 금지는 hook이 소유한다.

하네스(`.claude/`)의 구성과 고치는 방법은 [.claude/README.md](.claude/README.md)를 따른다.

## 사용자 확인

다음은 설명하고 사용자의 결정을 받은 뒤 진행한다.

- 요청이 잘못된 정보나 오래된 지식에 기반한 경우
- 구현 방향에 명확한 trade-off가 있는 경우. 주요 선택지의 장단점을 함께 설명한다.
- 스펙, 디자인, 테스트 케이스에 공백이나 충돌이 있는 경우. 추정으로 메우지 않는다.

보고 형식은 [confirm.md](.claude/references/confirm.md)를 따른다.

## 작업 흐름

작업은 만들기, 검증, 내보내기 세 구간으로 나뉜다. 지금 무엇이 남았는지는 `.claude/scripts/gate.py status`가 알려 준다.

| 구간 | 스킬 | 시작하는 때 |
| --- | --- | --- |
| 만들기 | `spec-wave` → `design-wave` → `testcase-wave` → 구현·수정 → `testcode-wave` | 사용자가 작업을 지시했을 때 |
| 검증 | `gate` | 만들기가 끝났을 때. 확인 없이 이어서 한다 |
| 내보내기 | `ship` | 사용자가 커밋, 리베이스, 머지, 작업 종료를 요청했을 때만 |

단계별 절차는 각 스킬이, 구간 순서는 이 문서가, 문서 wave의 공통 절차는 [doc-wave.md](.claude/references/doc-wave.md)가 소유한다.

### 만들기 (작업 iterator)

**스펙 → 디자인 → 테스트 케이스 → 구현 → 테스트 코드 순서가 이 저장소의 제1원칙이다.** 사용자가 작업을 지시하면 별도 확인 없이 이 순서로 진행하고, 각 단계는 앞 단계의 산출물이 확정된 뒤에 시작한다.

- 스펙이 바뀌면 `spec-wave`부터, 코드만 바뀌면 `testcode-wave`부터 시작하고, 해당하지 않는 단계는 건너뛴다.
- Kotlin·Compose Multiplatform·Gradle·SDK·라이브러리 버전을 올리는 작업은 `dependency-update`가 구현 단계를 대신한다. 올린 버전 때문에 사용자가 관찰하는 동작이 바뀌면 `spec-wave`부터 다시 한다.
- 진행 중 앞 단계의 산출물이 바뀌면 그 단계로 돌아가 뒤 단계를 다시 수행한다.
- 뒤 단계에서 앞 단계의 공백이나 충돌을 발견하면 뒤 단계에서 추정으로 메우지 않고 앞 단계를 먼저 확정한다.

### 검증

코드나 스펙·디자인·테스트 케이스 문서를 바꿨으면 작업을 `gate`로 끝낸다. 사용자에게 완료를 보고하기 전에 수행하며, 사용자 결정을 기다리느라 멈출 때는 검증하지 않았다는 사실을 함께 알린다.

- 무엇이 검증 대상이고 어떤 검사를 실행하며 통과했는지는 `gate.py`가 판정한다. 대상과 검사 범위를 직접 고르지 않는다.
- 이미 통과한 파일은 다시 검증하지 않는다. 통과한 뒤 내용이 달라진 파일만 다시 대상이 된다.
- `audit`은 사용자가 전수 점검을 요청했을 때만 수행하고 어느 구간에도 넣지 않는다. 찾은 문제는 사용자가 고른 것만 작업 iterator로 고친다.

### 내보내기

검증이 끝나도 `ship`을 스스로 시작하지 않는다. 요청받은 범위(커밋만, 머지만, 전부)에 해당하는 단계만 수행하며, 범위와 순서는 `ship`이 소유한다.

PreToolUse hook이 검증과 전체 테스트의 통과 기록과 맞지 않는 `git commit`을 막는다. 막히면 우회하지 않는다.

## 마켓 출시

마켓 출시를 요청받으면 Android, iOS, macOS 세 플랫폼 모두 심사를 받는 프로덕션 전 단계까지 올린다. 한 플랫폼만 올리고 끝내지 않는다.

| 플랫폼 | 올리는 곳 |
| --- | --- |
| Android | Play Console 비공개 테스트 트랙. 내부 테스트는 심사를 받지 않으므로 여기서 끝내지 않는다 |
| iOS, macOS | App Store Connect 앱 심사 제출. 버전 출시는 `수동으로 버전 출시`로 둔다 |

**프로덕션 배포는 어떤 경우에도 진행하지 않는다.** Play 프로덕션 트랙 출시와 승급, App Store 버전 출시, 심사 뒤 자동 출시 설정이 여기에 해당한다. 사용자에게 공개되는 배포는 되돌릴 수 없으므로 심사 결과를 사용자가 검토한 뒤 직접 진행한다.

## 코드 규칙

**코드를 작성하거나 리뷰하기 전에 변경 대상에 해당하는 규칙 문서를 읽는다.** 규칙 문서는 `paths`에 맞는 파일을 읽을 때 자동으로 불러와지지만, 파일 경로로 가릴 수 없는 대상(어노테이션, API 사용)은 이 표로 찾는다.

| 변경 대상 | 규칙 문서 |
| --- | --- |
| 모든 Kotlin 코드 | [kotlin.md](.claude/rules/kotlin.md) |
| `@Inject`·`@SingleIn`·`@Contributes*`·`@BindingContainer`·`@DependencyGraph`, 그래프 accessor 조회, `AppDependencies` | [di.md](.claude/rules/di.md) |
| Composable, UI Event·Effect, 레이아웃 | [compose.md](.claude/rules/compose.md) |
| ViewModel | [viewmodel.md](.claude/rules/viewmodel.md) |
| `NavKey`, 딥링크 매처·`AppDeepLink`, 다이얼로그·Bottom Sheet를 화면 키로 둘지 | [navigation.md](.claude/rules/navigation.md) |
| `:domain:*`의 UseCase와 Repository 인터페이스 | [domain.md](.claude/rules/domain.md) |
| `:core:*`, `:data:*`, `:work:*`의 DataSource·Repository 구현·매퍼 | [data.md](.claude/rules/data.md) |
| Room Entity, DAO, `@Query` | [room.md](.claude/rules/room.md) |
| `CoroutineWorker`·`WorkRequest`, `BGTaskScheduler`, 코루틴 예약기 | [work.md](.claude/rules/work.md) |
| `withContext`, `CoroutineDispatcher`·`CoroutineScope` 주입, 블로킹 작업(파일·프로세스·이미지·큰 계산·동기 시스템 호출) | [main-safety.md](.claude/rules/main-safety.md) |
| `build.gradle.kts`와 버전 카탈로그 | [gradle.md](.claude/rules/gradle.md) |
| `supabase/migrations`, `supabase/functions` | [supabase.md](.claude/rules/supabase.md) |

## 제품 문서

`docs`의 문서를 읽거나 쓰기 전에 소유 범위와 목록을 정한 [docs/README.md](docs/README.md)를 먼저 확인한다. 같은 내용을 두 문서에 적지 않고 소유한 문서를 링크하며, 문서가 충돌하면 스펙을 기준으로 한다.

## 우회·보류 기록

라이브러리·도구 버그의 우회, 도구가 지원하지 않아 미룬 적용, 고치지 않기로 한 경고를 코드나 설정에 남기면 같은 작업에서 [docs/tech-debt](docs/tech-debt/README.md)에 항목을 만든다. 버전을 올릴 때와 사용자가 정리를 요청할 때 그 목록을 다시 본다. 항목 형식과 닫는 방법은 그 README가 소유한다.

## 참고 우선순위

아키텍처 판단과 코드 작성의 근거는 다음 순서로 삼고, 충돌하면 앞선 항목을 우선한다.

1. [Android Developers](https://developer.android.com/) — 공식 권장사항
2. [Now in Android](https://github.com/android/nowinandroid) — 아키텍처, 모듈, 네이밍, Gradle, 코드 스타일
3. [DroidKaigi conference-app-2026](https://github.com/DroidKaigi/conference-app-2026) — KMP 모듈과 Compose UI 구성
4. [KotlinConf App](https://github.com/JetBrains/kotlinconf-app) — 플랫폼별 앱 구성과 공유 UI
