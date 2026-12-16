---
paths:
  - "core/**/*.kt"
  - "data/**/*.kt"
  - "work/**/*.kt"
---

# Data 계층 규칙

## core와 data, work의 책임 경계

- `core:*`는 저장소·네트워크·플랫폼 기능을 호출할 수 있는 상태로 만들어 주기까지만 한다. DAO, HttpClient, 위치 제공자, FCM 토큰 제공자가 여기 속한다.
  - 예외로, 플랫폼이 메시징 서비스로 전달한 원격 알림을 표시하는 일은 `core:fcm:impl`이 함께 소유한다. 메시지를 받는 서비스(`FcmMessagingService`), 알림 채널(`DailyNotificationChannel`), 표시(`RemoteNotificationPresenter`)가 여기 있다. 서비스가 플랫폼에서 메시지를 받는 즉시 알림을 그려야 하고 domain 계약이나 저장소를 거치지 않기 때문이다. 앱이 작업 진행을 알리는 알림처럼 기기에서 만드는 알림은 그 작업을 소유한 `work:*`에 둔다.
  - 외부 API는 API 하나에 `core:<이름>-network`의 `api`·`impl` 한 쌍을 두고, 그 계약을 쓰는 `data:*`가 하나뿐이어도 둘로 나눈다. `data:*`가 `api`의 `XxxRemoteDataSource`와 그 계약이 주고받는 타입(엔티티, 실패 예외)만 보아 Ktor를 참조하지 않고 `impl`의 요청·응답 처리를 고쳐도 다시 컴파일되지 않게 하고, API마다 DI 구성과 실패 응답 보고를 그 `impl`의 테스트 그래프(`IpNetworkTestGraph`)로 따로 확인하려는 것이다.
  - 화면은 데이터 소스와 직접 주고받지 않는다는 [아키텍처 권장사항](https://developer.android.com/topic/architecture/recommendations)의 예외로, `feature:web:ui`의 `androidMain`만 `core:web-cookie:api`의 `WebViewVisitedUrlRegistry`를 주입받아 WebView가 연 주소를 기록한다. `AndroidWebViewCookieDataSource`가 세션 쿠키를 주소마다 읽어 이번 실행에서 연 주소가 필요한데, 이 주소를 ViewModel·UseCase·Repository로 올리면 WebView 콜백 안에서 바로 끝나던 기록이 코루틴으로 넘어가 세션 쿠키를 보관하기 전에 끝났는지를 따로 보장해야 한다. 기록하는 쪽과 읽는 쪽이 같은 인스턴스를 써야 하므로 둘 다 이 계약 타입으로 받고, 받는 class가 Android에만 있으므로 다른 플랫폼에는 구현을 두지 않는다([di.md](di.md)의 `바인딩 선언`). 이 의존은 `projectGuard`가 `feature:web:ui`에만 허용한다([gradle.md](gradle.md)의 `모듈 의존 규칙`).
- `data:*`는 그 DataSource들을 조합해 domain이 선언한 Repository·Manager 계약을 구현한다. 어떤 종류를 어떤 순서로 주고받는지, 몇 개씩 나눠 보내는지, 커서를 언제 전진시키는지는 data가 소유한다.
- `work:*`는 백그라운드 작업 하나를 기능 단위로 소유한다. domain 계약 구현, 작업 내용, 그 작업을 플랫폼이 깨우는 수단을 한 모듈에 둔다.
  - 앱 화면을 거치지 않고 OS나 외부 클라이언트가 앱 기능과 데이터를 쓰는 외부 진입 어댑터도 `work:*`가 소유한다. 예약기나 주기 작업이 없어도 여기 둔다. `work:appfunction`(Android AppFunctions 서비스와 `AppFunctionXxx` 타입), `work:mcp`(JVM MCP 서버와 도구), `work:spotlight`(iOS Spotlight 색인)가 여기 속한다. iOS AppIntents는 Swift가 부르는 진입점이므로 `app:ios`가 `XxxAppAction`을 감싼다.
  - 어댑터들이 함께 쓰는 공용 액션(`XxxAppAction`과 `AppActionXxx` 인자·결과 타입)은 `work:appaction`의 `commonMain`이 소유한다. 이 모듈에는 어댑터의 외부 형식(AppFunctions·KSP, MCP SDK)을 두지 않고, 어댑터 모듈이 `work:appaction`에 의존한다. work 모듈 사이에서는 `work:appaction`으로 가는 의존만 `projectGuard`가 허용한다([gradle.md](gradle.md)의 `모듈 의존 규칙`).
  - 어댑터는 정책을 다시 구현하지 않는다. 앱 기능은 UseCase나 공용 액션을 불러 실행하고, 어댑터는 외부 형식과 주고받는 인자·결과의 변환만 소유한다. 무엇을 주입할지는 `work의 UseCase 주입`을 따른다.

`work:*` 안에서는 플랫폼 실행 수단(`WorkManager`, `BGTaskScheduler`, 코루틴 타이머)을 플랫폼 소스셋에, 작업 내용과 domain 계약 구현을 `commonMain`에 둔다. 예: `work:sync`의 `SyncWorkImpl`은 `commonMain`에, `SyncWorker`·`AndroidSyncWorkScheduler`는 `androidMain`에 있다.

`WorkManager`를 감싸는 범용 실행 모듈은 두지 않는다. 작업마다 예약 정책, 제약, 상태 관찰 요구가 달라 공통 계약이 `WorkManager`의 표면을 다시 쓰는 것이 된다. 세 번째 작업이 같은 보일러플레이트를 반복하게 되면 그때 Android 전용 위임 Worker를 분리한다.

실행 수단을 어떻게 쓰는지는 [work.md](work.md)가 소유한다.

`core:*`가 `core:database:api`와 `core:network:api`를 함께 참조하고 있으면 그 모듈은 data 책임을 들고 있는 것이므로 `data:*`나 `work:*`로 옮긴다.

### work의 UseCase 주입

`work:*`는 Repository·DataSource뿐 아니라 `domain:*`의 UseCase도 주입받을 수 있다. 어느 쪽을 주입할지는 필요한 것이 정책인지 데이터 조작인지로 가른다.

- 정책 판단이 필요하면 UseCase를 주입한다. 계정 상태 판정, 노출 조건, 기본값 결정이 여기 속한다. 예: `work:sync`는 동기화 대상 계정을 확인할 때 `GetAccountUseCase`를 쓴다.
- 저장소나 원격에 값을 읽고 쓰기만 하면 Repository나 DataSource를 주입한다. 업로드 대기 항목 조회, 커서 갱신, 로컬↔원격 엔티티 변환이 여기 속한다.
- 종류별 push·pull 순서, 청크 크기, 커서 전진 시점은 저장소·원격 사정에서 나오는 데이터 조작 절차이므로 `work:*`가 DataSource 위에서 직접 소유한다. UseCase로 올리면 [domain.md](domain.md)의 `sync·fetch·refresh 어휘` 절이 막는 방향으로 계약이 뒤집힌다.

경계가 애매하면 **이 판단이 바뀔 때 화면(`feature:*`)도 함께 바뀌어야 하는가**를 묻는다. 그렇다면 정책이고 UseCase가 소유한다. 백그라운드 작업만 바뀐다면 `work:*`가 소유한다.

정책 판단에 Repository를 직접 주입하면 같은 정책이 UseCase와 `work:*` 두 곳에 생긴다.

`work:*`가 `core:*:api`를 참조하지 않고 UseCase만 주입받는 구조는 2026-09에 검토했지만, 한 작업이 `domain:sync`·`data:sync`·`work:sync`에 흩어져 택하지 않았다. `work:*`는 data 책임을 겸하고 `core:*:api`를 참조한다.

### 매퍼의 소유

엔티티와 모델 사이의 변환은 그 엔티티를 읽고 쓰는 `data:*` 또는 `work:*`가 소유한다. 매퍼를 별도 `core:*` 모듈에 모으지 않는다.

| 변환 | 소유 모듈 | 예 |
| --- | --- | --- |
| 로컬 엔티티 ↔ 모델 | 그 Repository를 구현하는 `data:*` | `data:memo`의 `MemoExistenceFilterLocalEntity.toDomain()` |
| 로컬 엔티티 ↔ 원격 엔티티 | 그 교환을 수행하는 `work:sync` | `work:sync`의 `TagLocalEntity.toRemote()` |
| 외부 API 응답 → 모델 | 그 API를 호출하는 `data:*` | `data:place`의 `NaverPlaceRemoteEntity.toDomain()` |
| 여러 `data:*`가 함께 쓰는 변환 | `data:core` | `ListSort.toLocal()`, `TagLocalEntity.toDomain()` |

다른 `data:*`가 쓰는 매퍼만 `public`으로 두고, 그 모듈 안에서만 쓰는 매퍼는 `internal`로 둔다.

### DataSource 연산 이름

`core:*`의 DataSource·Transaction은 읽는 연산을 [domain.md](domain.md)의 `UseCase·Repository 네이밍`과 같은 기준으로 부른다. 관찰하면 `get`·`find`(`Flow`), 페이징이면 `page`, 한 번 읽고 끝나면 `read`(`suspend`), 원격 결과를 만들어지는 대로 나누어 받으면 `stream`(`Flow`)이다. `find`를 `suspend`로 선언하지 않는다.

저장소나 원격에 쓰는 연산은 `upsert`로 부른다. 행 하나를 넣거나 갱신하는 연산과 집합 전체를 교체하는 연산이 모두 여기 속한다.

기존 값의 일부만 바꾸는 쓰기는 `upsert`에 넣지 않고 다음 이름으로 부른다.

| 이름 | 쓰는 경우 | 예 |
| --- | --- | --- |
| `updateXxx` | 항상 기존 행의 일부 컬럼만 갱신한다. 무엇을 갱신하는지 접미사로 드러낸다. 원격 자원 하나의 내용을 고치는 연산은 접미사 없이 `update`로 둔다 | `AccountWebTransaction.updateDetail`·`updateDeleted`, `FileRemoteDataSource.update` |
| `addXxx`, `removeXxx` | 집합에서 항목 하나를 넣고 뺀다 | `HolidaySettingLocalDataSource.addHiddenKey`·`removeHiddenKey` |

Repository가 집합 전체 교체를 `submitXxx`([domain.md](domain.md)의 `UseCase·Repository 네이밍`)로 선언하면, 구현하는 `data:*`는 DataSource의 `upsertXxx`로 옮긴다. DataSource나 Transaction에 `submit`을 쓰지 않는다.

| 계층 | 집합 전체 교체 | 예 |
| --- | --- | --- |
| `domain:*` Repository | `submitXxx` | `HolidaySettingRepository.submitHiddenKeySet` |
| `core:*` DataSource·Transaction | `upsertXxx` / `upsert` | `HolidaySettingLocalDataSource.upsertHiddenKeySet`, `HolidayTransaction.upsert` |

외부 API, 플랫폼, 서버 함수의 이름은 그 계약을 그대로 따른다. 예: `BGTaskScheduler.submit`, Supabase 함수 `v1-fcm-token-submit`.

### 원격 엔티티의 버전과 기본값

Supabase 동기화 요청에 담는 `core:network` 원격 엔티티는 버전을 나누지 않고 현재 형식 하나만 두며, 프로퍼티에 기본값을 두지 않는다. 이유와 서버 쪽 버전 규칙은 [supabase.md](supabase.md)의 `동기화 계약의 버전`을 따른다.

## 계층 의존 방향

Repository·Manager 계약은 `domain:*`이 선언하고 `data:*`와 `work:*`가 구현한다. 의존은 `data:* → domain:*`, `work:* → domain:*` 방향이다. 모듈 종류마다 의존할 수 있는 모듈은 루트 `build.gradle.kts`의 `projectGuard`가 정하고 막는다([gradle.md](gradle.md)의 `모듈 의존 규칙`).

Android 공식 가이드와 Now in Android는 반대 방향을 권장하지만, 이 저장소는 Clean Architecture의 의존성 역전을 택했으므로 이 항목에서는 `참고 우선순위`보다 이 문서를 우선한다.

## data 계층 에러 처리

data 계층은 발생한 에러를 삼키지 않고 호출자에게 그대로 전파한다. 에러를 어떻게 다룰지는 제품 정책이므로 UseCase에서 판단한다.

다음처럼 이유가 분명한 경우에는 data 계층에서도 처리할 수 있고, 그 이유를 코드에 드러낸다.

- 라이브러리나 플랫폼이 요구하는 계약에 맞춰 에러 타입을 바꿔 다시 던지는 경우
- 여러 작업의 결과를 모으기 위해 실패 원인을 유지한 채 `Result.failure`로 감싸는 경우
- 플랫폼 API가 성공과 실패만 표현하고 원인을 담을 자리가 없어 실패 결과로 바꾸는 경우
- 함께 수행하는 여러 조회 중 부가 정보의 실패를 스펙이 부재 값으로 다루도록 정한 경우

위 예외에 해당하지 않으면서 실패를 빈 목록, 빈 집합, `null`, 기본값으로 바꿔 성공처럼 내보내는 것을 금지한다. 예: Repository에서 `.catch { emit(emptySet()) }`.

### 부가 정보의 실패를 부재 값으로 다루는 예외

마지막 예외는 다음을 모두 만족할 때만 쓴다. 하나라도 어긋나면 실패를 그대로 전파한다.

- 스펙이 그 실패를 전체 실패로 다루지 않는다고 명시했다.
- 부재 값이 스펙에 정의되어 있고, 호출자에게 "실패"가 아니라 "없음"으로 읽혀도 되는 의미다.
- 부가 정보가 없어도 같은 연산의 나머지 결과가 그대로 성립한다.
- 여러 조회를 한 스코프에서 함께 수행해, 그 자리에서 잡지 않으면 나머지 조회까지 취소된다.

실패를 잡는 자리는 [kotlin.md](kotlin.md)의 `CancellationException은 삼키지 않는다`를 따른다.

예: `data:weather`는 날씨와 함께 조회하는 위치 이름의 실패를 `async` 안에서 잡아 빈 문자열로 바꾼다.

`FlowUseCase`는 `execute`에서 전파된 예외를 `Result.failure`로 감싸므로, data 계층이 에러를 그대로 올려보내면 실패가 실패로 전달된다. UseCase에서 실패를 다른 결과로 바꿀 때는 그 이유를 코드에 남긴다.

✅ 권장 예시:

```kotlin
// 한 년도의 조회 실패는 다른 대상 년도의 공휴일 사용을 막지 않는다.
getHolidayUseCase(parameter = targetYear)
    .map { result -> result.getOrDefault(emptyList()) }
```

## 세션 폐기 판정

저장된 로그인 세션을 직접 갱신하다 실패했을 때 세션을 지울지는 `core:supabase:impl`의 `SupabaseAuthImpl`이 허용 목록(`REVOKED_ERROR_CODE_SET`)으로 판정한다. 서버 응답의 오류 코드가 목록에 있을 때만 세션을 지우고, 그 밖의 모든 실패는 세션을 남긴 채 예외를 그대로 던진다. 목록에 넣을 응답은 [계정 조회 스펙](../../docs/spec/client/account.md)의 `세션 갱신 여부`가 정한다.

- HTTP 상태로 판정하지 않는다. 같은 상태(400)에 폐기와 폐기가 아닌 응답(사용자 정지, 잘못된 요청)이 섞여 있고, 요청이 너무 많다는 응답(429)이나 갱신이 겹쳤다는 응답(409)처럼 세션이 멀쩡한 4xx가 있다.
- 기본값은 세션 유지다. 세션을 잘못 지우면 사용자가 다시 로그인해야 하지만, 폐기를 놓치면 세션이 갱신되지 않은 사용자로 남을 뿐이고 앱이 화면에 보이면 인증 제공자의 자동 갱신이 정리한다. 그래서 모르는 코드, 코드가 없는 응답, 새로 생긴 코드를 폐기로 넘기는 `else` 분기나 상태 기반 보조 판정을 더하지 않는다.
- 인증 제공자의 자동 갱신은 이 목록을 따르지 않고 HTTP 상태로 판정한다(supabase-kt 3.9.0까지 확인). 두 기준을 맞추려고 `SupabaseAuthImpl`의 판정을 상태 기반으로 되돌리지 않는다.
