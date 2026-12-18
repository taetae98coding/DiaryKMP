---
paths:
  - "**/*.kt"
  - "**/*.kts"
---

# Kotlin 규칙

## 주석

주석은 코드만으로 알 수 없는 이유(제약, 우회, 플랫폼·라이브러리의 비직관적 동작, 되돌리면 안 되는 결정)만 남긴다. 선언 이름을 되풀이하는 KDoc은 쓰지 않는다.

다음은 이유를 담고 있어도 주석으로 남기지 않는다.

- 제품 결정. 사용자가 관찰하는 결과는 [docs/spec](../../docs/spec/README.md)이, 화면 표현은 [docs/design](../../docs/design/README.md)이 소유한다. 문서에 없으면 `spec-wave`·`design-wave`로 문서에 먼저 적고 주석은 지운다.
- 문서를 가리키기만 하는 주석(`docs/spec/xxx.md가 정한 값`). 문서의 이름과 코드의 식별자를 맞춰 찾을 수 있게 한다.
- 규칙 문서가 이미 이유를 설명하는 처리. 같은 이유를 여러 파일에 적게 되면 규칙 문서에 한 번 적는다.
- 할 일(`TODO`, `FIXME`)을 제외한, 아직 정하지 않았거나 후속 범위라는 메모. 정하지 않은 범위는 스펙이 소유한다.

✅ 남기는 주석 예시:

```kotlin
// 한 종류가 실패해도 나머지가 끝까지 진행하도록 모두 기다린 뒤 첫 실패를 전달한다.
private suspend fun List<Deferred<Unit>>.awaitAllCatching() { ... }
```

## 숫자 리터럴

**의미 있는 숫자는 이름 있는 상수로 두고, 그 값을 판단하는 책임을 가진 모듈에 둔다.** 쓰는 곳마다 따로 두면 정책이 바뀔 때 일부만 고쳐지고, 책임이 없는 모듈에 두면 그 모듈이 정책을 알게 된다.

| 값의 종류 | 예 | 두는 곳 | 문서 |
| --- | --- | --- | --- |
| 제품 정책 | 동기화 주기, 이미지 최대 변 길이·화질 | 정책을 판단하는 `:domain:*`. `data`·`core`·`work`가 그 값으로 동작해야 하면 UseCase가 Repository·Work 함수의 파라미터로 넘긴다 | spec |
| 화면 입력 규칙 | 입력 자리 수, 확대 한도, 기본 시간 단위 | 그 규칙을 적용하는 `feature`·`compose` 코드 | spec |
| 시각 표현 | 여백, 크기, 투명도, 줄 수, 비율 | 공통 값은 `DiaryTheme.dimens`·`DiaryTheme.styles`, 컴포넌트만의 값은 그 컴포넌트의 `XxxDefaults`. [compose.md](compose.md)의 `시각 속성은 Style, 동작과 배치는 Modifier`, `컴포넌트 디자인 값은 XxxDefaults` 절 | design |
| 데이터 정책 | 페이지 크기, 신선도 기준, 업로드 묶음 크기 | 그 절차를 소유하는 `:data:*`·`:work:*`. 여러 `:data:*`가 함께 쓰면 `:data:core` | 사용자가 관찰하면 spec |
| 데이터 소스 제약 | 외부 API의 최대 건수·반경, 응답 간격, 파일 포맷의 표식 값 | 그 소스를 호출하는 `:core:*`의 구현 | 사용자가 관찰하면 spec |
| 단위와 표준 | 한 주의 일수, 진법, 비트 마스크 | 쓰는 곳의 이름 있는 상수. 여러 모듈이 쓰면 `library:*` | 없음 |

- 데이터 정책을 domain으로 올리지 않는다. [domain.md](domain.md)의 `sync·fetch·refresh 어휘` 절이 막는 방향으로 계약이 뒤집힌다.
- 제품 정책과 데이터 계약의 값은 코드에만 두지 않는다. 문서에 없는 값을 발견하면 `spec-wave`로 먼저 적는다.
- 같은 값을 여러 모듈이 각자 상수로 두지 않는다. 위 표의 한 자리에 두고 가져다 쓴다. 예: 저장소마다 `PAGE_SIZE`를 두지 않고 `data:core`의 `PAGE_SIZE` 하나를 쓴다. 프로필 이미지의 최대 변 길이와 화질은 `core:file:impl`이 아니라 `domain:account`의 `ChangeProfileImageUseCase`가 상수로 두고 Repository 파라미터로 넘긴다.
- `iosApp/DiaryApp`의 Swift가 Kotlin 상수와 같은 값을 써야 하면 `app:ios`의 object가 프로퍼티로 내보내고 Swift는 그것을 읽는다(`DiaryDeepLink.notificationDataKey`, `DiaryFileUpload`). Swift에 값을 다시 적으면 두 값이 어긋나도 컴파일이 통과한다. Kotlin을 링크하지 않는 `iosApp/DiaryShare`만 값을 다시 적고, 같아야 하는 대상을 곁에 주석으로 남긴다.
- Preview와 테스트의 예시 값은 대상이 아니다.

## 상속 대신 합성

**프로젝트 클래스는 상속 계층을 만들지 않는다.** 공통 로직은 일반 클래스로 뽑아 `private` 필드로 합성하고, 플랫폼이나 종류마다 달라지는 부분은 인터페이스로 두어 생성자로 받는다(`PermissionManager`가 `PermissionPlatform`을 받는다). 추상 클래스에 공통 절차를 두고 하위 클래스가 빈 자리를 채우는 템플릿 메서드, 상수 하나를 고정하려는 하위 클래스, 모듈마다 다른 싱글턴 타입을 얻으려는 빈 하위 클래스가 모두 해당한다. ViewModel은 [viewmodel.md](viewmodel.md)의 `ViewModel 상속 대신 합성`이 같은 기준을 둔다.

상속을 그대로 두는 것은 다음뿐이다.

- 라이브러리가 요구하는 부모. androidx `ViewModel`, `RoomDatabase`, `CoroutineWorker`, `PagingSource` 등. 인터페이스가 인터페이스를 확장하는 것(`RoomDao<T>`를 확장하는 DAO 등)은 상속 계층이 아니므로 이 규칙의 대상이 아니다
- `Throwable` 계층. 예외는 상속으로만 분류할 수 있으므로 `sealed class`로 하위 종류를 닫는다. 부모 예외 자체를 범용 실패로 직접 던지면서 하위 종류도 두는 경우(`AppleCredentialsException`과 `AppleCredentialsUserCancelException`)는 `open class`로 둔다
- Swift가 Kotlin 인터페이스를 구현하기 위해 함께 상속해야 하는 빈 `open class`
- `:domain:core`의 `UseCase`·`FlowUseCase`. `Result` 래핑과 `CancellationException` 통과, 실패 로깅을 하위 클래스가 빠뜨릴 수 없게 강제하고, `UseCase<Uuid, *>`처럼 타입으로 묶어 넘길 수 있어 유지한다

Kotest에서 여러 구현이 같은 시나리오를 확인하는 테스트는 추상 스펙을 상속하지 않고 `funSpec { }`으로 만든 `TestFactory`를 각 테스트가 `include`한다. 구현마다 다른 부분은 인터페이스로 두고 테스트 파일이 `object`로 구현한다.

✅ 권장 예시 — 모듈마다 다른 싱글턴 타입이 필요하면 빈 하위 클래스(`class LunarFetchedYearSet : FetchedKeySet<Int>()`) 대신 감싼다:

```kotlin
@Single
internal class LunarFetchedYearSet {
    private val keySet = FetchedKeySet<Int>()

    suspend fun <T> fetchOnce(key: Int, cached: suspend () -> T, fetch: suspend () -> T): T = keySet.fetchOnce(key = key, cached = cached, fetch = fetch)
}

internal fun tagEntityTabLocalDataSourceTests(case: TagTabCase): TestFactory = funSpec { ... }

internal class AccountTagQrLocalDataSourceImplTest :
    FunSpec({
        include(tagEntityTabLocalDataSourceTests(case = QrTagTabCase))
    })
```

## 실험적 API Opt-in

`@OptIn(...)`은 클래스나 함수에 선언하지 않고, 해당 API를 사용하는 파일 상단에 `@file:OptIn(...)`으로 선언한다.

## 접근 지정자

**다른 모듈이 쓰는 선언만 `public`으로 두고 나머지는 `internal`이나 `private`으로 둔다.** explicit API 모드에서 `public`은 그 선언을 모듈의 공개 표면에 넣겠다는 뜻이다. 모듈 밖에서 쓰지 않는 `public`은 다른 모듈이 그 구현을 부를 수 있게 열어 두고, 고칠 때 소비자 모듈까지 다시 컴파일하게 한다([Android 모듈화 가이드](https://developer.android.com/topic/modularization/patterns)의 `Expose as little as possible`).

- 새 선언은 `internal`로 시작하고 다른 모듈이 쓰게 될 때 `public`으로 올린다. 모듈 밖의 마지막 사용처가 사라지면 같은 작업에서 `internal`로 내리고, 사용처가 하나도 남지 않으면 지운다.
- 내릴 수 있는지는 이름이 아니라 패키지와 수신자 타입으로 사용처를 찾아 판단한다. 같은 이름의 overload가 여러 모듈에 있다(`toLocal`·`toDomain`, `filterBySearchQuery`, `toCardText`). `iosApp`의 Swift가 쓰는지, 그 선언을 본문에서 부르는 `public inline` 함수가 있는지, 다른 public 선언의 시그니처에 나오는지도 함께 확인한다.
- 같은 모듈의 테스트 소스셋은 `internal`을 볼 수 있으므로 테스트 때문에 `public`으로 두지 않는다. 다른 모듈의 테스트가 그 선언을 쓰고 있으면, 그 테스트가 확인하려는 것을 선언이 있는 모듈의 테스트로 옮긴다.

explicit API 모드가 요구하지 않는 접근 지정자는 선언하지 않는다.

- data class의 주 생성자 프로퍼티에는 `public`을 붙이지 않는다. 클래스 선언 자체의 접근 지정자는 유지한다.
- `internal` 선언의 멤버(함수, 프로퍼티, companion object)에 상위 선언과 같은 `internal`을 다시 붙이지 않는다.

## Explicit backing field

내부에서만 변경하고 외부에는 읽기 전용 상위 타입으로 노출하는 프로퍼티는, 비공개 프로퍼티와 공개 프로퍼티를 쌍으로 선언하지 않고 explicit backing field로 선언한다.

```kotlin
val isLoading: StateFlow<Boolean>
    field = MutableStateFlow(false)
```

field의 타입이 프로퍼티 타입의 하위 타입이어야 하므로, `Channel`을 `receiveAsFlow()`로 바꿔 노출하는 경우처럼 변환이 필요한 쌍에는 적용하지 않고 비공개 프로퍼티를 그대로 둔다.

## nullable 문자열·컬렉션 대체

`String?`, `List<T>?`, `Set<T>?`, `Map<K, V>?`처럼 빈 값으로 대신할 수 있는 nullable 타입은 `orEmpty()`로 not-null 타입으로 바꿔 다룬다. 선언하는 프로퍼티와 파라미터의 타입도 not-null로 두고(`StateFlow<List<Tag>>`, `initialValue = emptyList()`), nullable 값을 받는 경계에서 `orEmpty()`로 변환한다.

null과 빈 값이 서로 다른 의미를 가지면 nullable 타입으로 두 의미를 겹쳐 표현하지 않고, 의미를 드러내는 별도 값으로 표현한다. 예: 목록은 not-null로 두고 조회 완료 여부를 `isTagListLoaded: Boolean` 같은 별도 프로퍼티로 둔다.

## 숫자 문자 판정

숫자로 바꿔 읽을 입력의 문자는 `Char.isDigit` 대신 `'0'..'9'` 범위로 거른다. `Char.isDigit`은 전각 숫자 같은 유니코드 숫자도 받지만 `toIntOrNull`·`toDoubleOrNull`은 0~9만 읽는다.

## enum 선언 순서

enum의 선언 순서는 계약이 아니므로 프로덕션 코드가 그 순서에 의존하지 않게 둔다. 순서에 의존하면 상수를 재배치해도 컴파일과 테스트가 통과한 채 화면의 순서만 바뀐다.

**표시 순서나 인덱스가 필요한 곳에서는 `entries` 순회와 `ordinal`을 쓰지 않고, 순서를 소유하는 `listOf`를 사용하는 모듈에 두고 순회와 인덱스를 그 목록에서 구한다.** 순서는 스펙이나 디자인 문서가 정하고 `순서 단정` 테스트가 지키므로, 목록에 순서의 출처를 주석으로 달지 않는다.

목록마다 `순서 단정`과 `entries 전체를 한 번씩만 담는지` 두 케이스를 테스트로 둔다. 뒤 케이스가 없으면 새 상수를 목록에 빠뜨려도 알려주는 것이 없다.

```kotlin
internal val searchHomeTypeList: List<SearchHomeType> =
    listOf(SearchHomeType.MEMO, SearchHomeType.TAG, SearchHomeType.PLACE, SearchHomeType.WEB)

PrimaryTabRow(selectedTabIndex = searchHomeTypeList.indexOf(state.type)) {
    searchHomeTypeList.forEach { type -> ... }
}
```

순서와 무관한 곳에서는 `entries`를 그대로 쓴다. 키로 상수를 찾거나(`entries.firstOrNull { it.key == key }`), 모든 상수를 한 번씩 훑는 테스트, 목록 완전성을 비교하는 테스트가 그렇다. `rememberSaveable`의 `Saver`처럼 저장과 복원이 같은 빌드 안에서만 짝을 이루는 곳도 `ordinal`과 `entries[index]`를 그대로 쓴다.

## enum 상수 이름

**저장하거나 전송하는 값에는 상수 이름을 쓰지 않고, 이름과 계약을 끊는 매핑을 둔다.** 이름 변경은 컴파일이 통과한 채 이미 저장된 값이나 상대가 기대하는 포맷만 어긋나게 한다.

대상은 Room 컬럼과 DataStore 값, 네트워크 요청과 응답, 딥링크처럼 앱 밖이나 다음 버전으로 값이 넘어가는 경계다. 명시 문자열 프로퍼티(`MapProviderLocalEntity.NAVER("naver")`의 `persistentValue`)나 `when` 매핑으로 옮기고, `@Serializable` enum을 그 경계로 내보낼 때는 `@SerialName`으로 직렬화 이름을 고정한다.

경계를 넘지 않는 값에는 `.name`과 `valueOf`를 그대로 쓴다. `rememberSaveable`의 `Saver`가 그렇다.

## `CancellationException`은 삼키지 않는다

**`suspend` 코드에서 `Throwable`·`Exception`을 잡거나 `runCatching`을 써서 실패를 다른 값이나 예외로 바꾸면 `CancellationException`을 먼저 다시 던진다.** 삼키면 취소된 코루틴이 멈추지 않고 다음 줄을 이어 실행하고, 호출자는 취소를 실패나 부재 값으로 받는다. 잡을 예외 타입을 알면 `Throwable` 대신 그 타입만 잡는다(`IOException`, `GetCredentialCancellationException`).

- `:domain:core`의 `UseCase`가 `Result`로 감싸면서 이미 그렇게 하므로, UseCase의 `execute`는 실패를 다른 결과로 바꿀 때만 직접 잡는다.
- 정리만 하고 잡은 예외를 그대로 다시 던지는 `catch`(쓰다 만 파일을 지우는 `saveNewFile`)와, 중단 지점이 없는 블록(문자열 파싱, 콜백 안의 변환)의 `runCatching`은 대상이 아니다.

```kotlin
private suspend fun fetchCatching(block: suspend () -> List<Holiday>): Result<List<Holiday>> =
    try {
        Result.success(block())
    } catch (exception: CancellationException) {
        throw exception
    } catch (throwable: Throwable) {
        Result.failure(throwable)
    }
```

## `Result`를 곧바로 풀면 `try`·`catch`로 쓴다

**`runCatching { }`의 결과를 곧바로 `getOrNull`·`getOrElse`·`getOrThrow`·`onFailure`로 풀거나 버리면 `try`·`catch`로 쓰고, 잡을 예외 타입을 던지는 쪽이 문서화한 타입으로 좁힌다.** `runCatching`은 모든 `Throwable`을 같은 실패로 만들어, 버그로 난 예외까지 `null`이나 기본값으로 바뀌고 무엇을 실패로 보는지가 코드에 남지 않는다.

```kotlin
private fun String.toTimeZoneOrNull(): TimeZone? =
    try {
        TimeZone.of(this)
    } catch (_: IllegalTimeZoneException) {
        null
    }
```

`Result`를 그대로 두는 것은 다음뿐이다.

- `:domain:core`의 `UseCase`·`FlowUseCase`가 돌려주는 `Result`와 그것을 받는 ViewModel 쪽 처리
- [data.md](data.md)가 허용한, 여러 작업의 실패를 모으는 `Result.failure`
- 받은 `Result`를 그대로 넘기는 콜백(`continuation.resumeWith`)
- 중단 지점이 없는 한 줄에서 던지는 타입이 플랫폼마다 갈리거나 여럿이라 타입별 `catch`가 더 길어지는 곳(`tryOpenUri`), 테스트에서 단정 실패를 Boolean으로 바꾸는 `runCatching { }.isSuccess`

## 버리는 반환값

Kotlin 2.5.0의 반환값 미사용 검사는 기본값인 Check 모드로 쓴다. `@MustUseReturnValues`가 붙은 선언(표준 라이브러리의 `runCatching`, `Result.getOrThrow`, `Lazy.value`, 함수 타입의 `invoke` 등)의 반환값을 버리면 경고한다.

**반환값을 일부러 쓰지 않으면 `val _ = 호출`로 버린다는 것을 드러낸다.** 호출 자체가 목적인 동작이고 그 결과만 필요 없는 경우다. 기록을 남기는 UseCase를 부르고 실패만 예외로 올리는 `getOrThrow()`, Compose 테스트의 `SemanticsAction` Boolean이 그렇다. 경고를 피하려고 `runCatching`·`let`으로 감싸거나 `Unit`을 덧붙이지 않는다. 결과를 버려도 되는 함수를 직접 선언하면 선언에 `@IgnorableReturnValue`를 단다.

값을 읽는 것 자체로 동작을 일으키는 코드(`val _ = lazy.value`, `val _ = state.search?.text`)는 `val _ =`로 정리할 대상이 아니다. 아래 `값 읽기로 동작을 일으키지 않는다`대로 구조를 고친다.

## 값 읽기로 동작을 일으키지 않는다

**쓰지 않을 값을 읽는 것으로 다른 동작(초기화, 등록, 구독, 다시 실행)을 일으키지 않는다. 일으킬 동작은 이름 있는 함수 호출이나 명시적인 입력으로 드러낸다.** 읽기에 기댄 동작은 호출부에서 무엇을 하려는지 보이지 않고, 읽는 줄을 정리하거나 읽는 위치를 옮기면 컴파일과 테스트가 통과한 채 동작만 사라진다.

| 하지 않는 것 | 대신 하는 것 |
| --- | --- |
| `Lazy<T>`·`Provider`의 `.value`를 읽어 객체를 만들고, 생성자나 `init`의 부수 효과(세션 생성, 리스너 등록, 복원)를 일으킨다 | 부수 효과를 생성자에서 빼고 소유한 계층이 이름 있는 함수(`restore()`, `register()`)로 내보낸다. 초기화하는 쪽은 그 함수를 부른다 |
| snapshot state를 쓰지 않고 읽기만 해서 `update`·`SideEffect`·`snapshotFlow`·`derivedStateOf` 블록이 다시 실행되게 한다 | 블록이 실제로 쓰는 값을 블록의 입력으로 만든다. 렌더러나 콜백에 가변 state 홀더를 넘기지 않고, 블록 안에서 읽은 불변 값을 넘긴다 |
| `snapshotFlow`가 내보낸 값을 버리고, 부르는 함수가 같은 state를 다시 읽게 한다 | 내보낸 값을 그 함수의 인자로 넘긴다. 값이 바뀐 것 자체가 계기인 `snapshotFlow { x }.drop(1).collect { 동작() }`은 대상이 아니다 |
| getter나 `by lazy`가 값을 돌려주는 것 말고 다른 일(등록, 쓰기, 시작)을 한다 | 그 일은 함수로 두고 getter는 값만 돌려준다 |

생성자는 받은 의존을 필드에 담고 불변 조건을 확인하는 데까지만 한다. 외부 자원을 열고 `close`로 닫는 `AutoCloseable`도 생성자에서 열지 않고 `start()`·`open()` 같은 팩토리 함수가 연다(`LoopbackRedirectReceiver.start()`). 플랫폼이 객체 생성 시점에 등록을 요구하는 경우(같은 식별자의 백그라운드 세션을 앱 시작 직후 다시 만들어야 하는 경우 등)에도 생성자가 아니라 진입점이 부르는 함수에서 등록한다.

## `when` 가드 조건

**sealed·enum `when`의 한 분기가 `if`·`else` 둘로만 갈리면 `is X if 조건 ->`과 `is X ->` 두 분기로 편다.** `is X -> if (조건) A else <else 분기와 같은 식>`이면 `is X if 조건 -> A`로 펴서 같은 분기를 한 번만 둔다.

```kotlin
is MemoDateTime.AllDay if dateRange.start == dateRange.endInclusive -> dateRange.start.toDisplayText()
is MemoDateTime.AllDay -> "${dateRange.start.toDisplayText()} ~ ${dateRange.endInclusive.toDisplayText()}"
```

다음은 펴지 않는다.

- `else` 없는 `if`만 있는 분기. 남은 경우를 받으려고 `is X -> Unit`이나 `else -> Unit`을 더하면 분기가 늘거나 완전성 검사를 잃는다.
- 조건에서 계산한 값을 분기 안에서 다시 써야 하는 경우(`element.intOrNull ?: invalid(...)`).

## Context parameter

**같은 파일의 함수 여러 단계가 계산에 쓰지 않는 값(오류 메시지에 넣을 원본 식별자 같은 진단용 값, 실행 환경)을 다음 함수로 넘기기만 하면 `context(name: Type)`로 둔다.** 진입점은 명시적 context 인자(`writeCropped(..., uri = source)`, `-Xexplicit-context-arguments`)로 넘긴다. 단계 함수의 파라미터에는 실제 입력만 남는다.

다음은 context로 두지 않는다.

- 계산의 주 입력, 호출마다 바뀌는 데이터(`accountId`, 인자 이름)
- 그래프가 만드는 class의 의존. [di.md](di.md)대로 생성자로 주입한다
- Composable 안의 공통 값. CompositionLocal이 맡는다

## 위치 기반 구조 분해

**`Pair`·`Triple`·`Map.Entry`·`List`처럼 위치가 계약인 타입이 아니면 data class를 위치로 구조 분해하지 않고 프로퍼티로 읽는다**(`{ uiState -> uiState.sort }`, `val detail = ...; detail.title`). 앞에 필드를 더하거나 순서를 바꾸면 같은 타입끼리 값이 바뀐 채 컴파일된다.

## 도구가 파싱하지 못하는 문법

다음 Kotlin 2.5 문법은 컴파일러는 받지만 spotless의 ktlint(1.8.0)가 처리하지 못해 쓰지 않는다. 포맷 단계가 그 파일에서 실패한다. detekt는 2.0.0-alpha.8부터 Kotlin 2.5로 분석하지만 companion block에는 오탐([detekt#9744](https://github.com/detekt/detekt/issues/9744))이 남아 있다.

- 이름 기반 구조 분해 `(val sort) ->`. 대신 위 `위치 기반 구조 분해`대로 프로퍼티로 읽는다
- companion block `companion { }`과 companion 확장. 상수·팩토리만 담은 `companion object`가 옮길 후보다. 확장 멤버를 담은 companion은 컴파일러가 막고(`COMPANION_BLOCK_MEMBER_EXTENSION`), Metro `@Provides`나 `MethodHandles.lookup()`을 쓰는 companion은 옮기지 않는다

다시 볼 조건과 옮길 후보는 [docs/tech-debt](../../docs/tech-debt/kotlin-2-5-syntax-tooling-support.md)가 소유한다.

## 여러 필드 value class

**필드 여러 개의 불변 타입이 정체성 없이 값만 나타내고, `copy`·구조 분해·`===`를 쓰지 않으며, 모듈 안(`internal`)의 계산에만 쓰이면 `value class`로 둔다**(`-Xfull-value-classes`, `PixelRect`·`PixelSize`). Composable 파라미터나 UI 상태로 흐르는 타입(Compose 안정성 추론), Room Entity, `@Serializable` 대상, 모듈 밖으로 공개하는 모델은 data class를 유지한다.

## 코드 포인트 단위 처리

글자 단위로 세거나 자르는 코드는 `isHighSurrogate`·`isLowSurrogate`로 서로게이트 쌍을 직접 판정하지 않고 `kotlin.text.unicode`의 `forEachCodePoint`·`CodePoint`를 쓴다(`@file:OptIn(ExperimentalUnicodeApi::class)`). 사용자에게 보이는 글자 수는 UTF-16 길이가 아니라 `library:kotlin`의 `codePointLength()`로 센다. 그래핌 경계(ZWJ, 이형 선택자, 국기)가 필요하면 `compose:core`의 그래핌 판정을 쓴다.

## 원격 보고에 클래스 이름을 읽어 넣지 않는다

**앱 밖으로 나가는 글(Crashlytics 같은 원격 보고의 메시지·키, AI 도구에 돌려주는 실패 메시지)에 `::class.simpleName`·`qualifiedName`·`::class.java.name`으로 읽은 이름을 넣지 않는다.** Android 배포 빌드는 R8이 클래스 이름을 바꾸고, Crashlytics는 업로드한 매핑 파일로 스택 트레이스만 해독할 뿐 메시지 문자열은 해독하지 않는다. 이름을 남기려고 `-keepnames` 규칙을 더하지 않는다.

- 기능 이름은 문자열 상수로 넘긴다(`logCrashlyticsFailure(name = FEATURE_NAME, ...)`).
- 예외는 종류 이름을 담지 않고 메시지만 담는다. 원격 응답 실패의 읽지 못한 이유처럼 메시지도 담을 수 없으면, 코드 경로나 `is` 검사로 정한 고정 문구를 담는다(`MISMATCHED_STRUCTURE_REASON`).
- 이름을 글로 내보내지 않는 사용은 대상이 아니다. 같은 빌드 안의 클래스 비교(`workerClassName == SyncWorker::class.java.name`), 스택에서 자기 위치를 찾는 비교, 디버그 빌드에서만 등록되는 콘솔 기록의 출처 이름이 그렇다.

## 현재 시각은 `Clock`을 주입받는다

**`domain`·`data`·`work`는 `Clock.System`을 직접 참조하지 않고 `Clock`을 생성자로 주입받는다.** `Clock.System`은 `app:shared`의 `AppModule.providesClock` 한 곳에서만 제공한다. 직접 참조하면 오늘 날짜와 경과 시간에 따라 갈리는 정책을 테스트가 고정된 시각으로 확인할 수 없다. 그래프가 만들지 않는 `feature`·`compose`의 state 홀더는 대상이 아니다.
