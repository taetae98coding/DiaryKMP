---
paths:
  - "core/**/*.kt"
  - "data/**/*.kt"
  - "work/**/*.kt"
  - "library/coroutines/**/*.kt"
---

# Main-safety 규칙

블로킹 작업을 어디서 메인 스레드 밖으로 옮기는지(`withContext`)와, 옮길 `CoroutineDispatcher`·`CoroutineScope`를 어떻게 받는지를 소유한다.

Android의 [코루틴 권장사항](https://developer.android.com/kotlin/coroutines/coroutines-best-practices)과 [도메인 레이어의 Threading](https://developer.android.com/topic/architecture/domain-layer#threading)을 그대로 따르고, 이 문서는 그 권장사항을 이 저장소의 계층·Metro·멀티플랫폼 구성에 어떻게 적용하는지만 적는다. 변경 가능한 상태를 노출하지 않는 일은 [viewmodel.md](viewmodel.md)가, `CancellationException`을 삼키지 않는 일은 [kotlin.md](kotlin.md)의 `CancellationException은 삼키지 않는다`가 소유한다.

## 경계는 dispatcher를 주입받는 컴포넌트가 긋는다

**`withContext`는 다음 두 조건을 모두 만족하는 곳에만 둔다.**

1. dispatcher를 생성자로 주입받는 컴포넌트다. 그래프가 만드는 DataSource, Repository, Manager, Provider, Transport, 변환기가 여기 속한다. UseCase는 아래 `UseCase는 다시 옮기지 않는다`의 예외일 때만 속한다. 그 컴포넌트가 주입받은 dispatcher를 생성자로 넘겨 만드는 보조 class(플랫폼 구현을 나눠 맡는 `JavaFileLocalDataSource` 등)와, 그래프가 만든 `XxxFactory`·`XxxContent` 구현이 주입받은 dispatcher를 생성자로 넘겨 `remember`로 만드는 보조 class(파일·사진 선택기, 자격 증명 요청, 카메라 등. [di.md](di.md)의 `Composable이 만드는 플랫폼 보조 class는 팩토리를 주입받는다`)도 포함한다.
2. 그 컴포넌트가 직접 하거나, 주입받거나 만든 객체로 하는 작업이 호출한 스레드를 막을 수 있다. 파일·`ContentResolver` I/O, 프로세스 실행과 대기, 이미지 디코딩·인코딩, 행마다 하는 복호화나 여러 해의 날짜를 훑는 계산처럼 큰 CPU 작업, 응답을 기다리는 동기 시스템 호출이 그렇다.

컴포넌트는 블로킹 작업을 감싼 `suspend` 함수를 내보내 main-safe한 경계가 된다. Repository, UseCase, ViewModel, Compose effect, `coroutineScope`는 그 함수를 부르기만 하고 다시 옮기지 않는다. 블로킹이 일어나는 가장 낮은 컴포넌트에서 한 번 옮기면 위의 모든 호출 경로가 main-safe해진다.

**`withContext` 안에서 블로킹 호출을 반복하면 반복마다 `ensureActive()`로 취소를 확인한다.** 블로킹 호출에는 중단 지점이 없어 호출자가 취소해도 남은 반복을 끝까지 돈다. 예: 항목마다 아이콘을 그리는 `CoreSpotlightIndex.upsert`, 겹치지 않는 파일 이름을 찾는 `JvmFileDownloadLocalDataSource`의 `createNewFile`.

### UseCase는 다시 옮기지 않는다

UseCase는 기본적으로 `withContext`를 두지 않는다. UseCase가 부르는 Repository·Manager·Provider가 이미 main-safe하므로 UseCase도 main-safe하다.

예외로, 다른 계층에 둘 수 없는 domain 정책 계산이 무거우면 UseCase가 주입받은 dispatcher로 그 계산만 옮긴다. 정책의 결론은 domain이 소유하므로([domain.md](domain.md)) 계산을 data로 내리지 않는다. 다만 Android 가이드가 권하듯, 결과를 여러 화면에서 다시 쓰려고 저장하는 계산이면 data 계층에 두는 것을 먼저 검토한다. 예: 여러 해의 날짜와 연차 조합을 모두 비교하는 `GetGoldenHolidayUseCase`.

다음에도 `withContext`를 두지 않는다.

- Composable, `LaunchedEffect`·`produceState` 같은 effect, ViewModel. 블로킹 작업은 위의 보조 class나 컴포넌트로 옮기고 그 `suspend` 함수를 부른다.
- 컴포넌트가 아닌 내부 객체. 라이브러리가 대신 부르는 객체(Ktor의 `OutgoingContent.writeTo` 등)는 그 라이브러리가 정한 스레드에서 실행된다. dispatcher를 인자로 넘기지 않는다.
- 블로킹 수준이 아닌 작업. 이미 있는 디렉터리 확인, 한 번 읽어 기억하는 작은 표, 브라우저에 넘기기만 하는 호출처럼 몇 ms면 끝나는 작업은 옮기지 않는다. 옮기려고 구조나 프레임워크 기본값을 바꾸지 않는다.

예: iOS `QrScanCamera`는 `AVCaptureSession`의 `startRunning`·`stopRunning`을 주입받은 dispatcher로 옮긴 `suspend` 함수로 내보내고, `LaunchedEffect`는 그 함수를 부르기만 한다. `RawSourceContent`는 Ktor 엔진이 `writeTo`를 이미 IO dispatcher에서 부르므로 dispatcher를 받지 않는다.

## 호출한 쪽보다 오래 가는 작업은 주입받은 scope에서

화면을 떠나도 끝까지 이어야 하는 작업이나 플랫폼 콜백에서 시작하는 작업은 제공 함수가 만든 외부 `CoroutineScope`를 생성자로 주입받아 실행한다. `GlobalScope`를 쓰거나 클래스 안에서 `CoroutineScope(...)`를 직접 만들지 않는다.

scope를 만드는 제공 함수는 `workCoroutineScope(dispatcher = ...)`처럼 dispatcher를 명시하고 qualifier(`SyncScope`, `FileUploadScope`)로 구분한다. 블로킹 작업은 scope에서 시작하더라도 컴포넌트가 주입받은 dispatcher의 `withContext`로 감싼다.

## 그 밖의 작업은 `suspend`로 내보내고 호출자가 scope를 정한다

**위 절에 해당하지 않는 보조 class는 `CoroutineScope`를 생성자로 받지 않고 `suspend` 함수를 내보낸다.** 어디까지 살아야 하는지는 호출자가 안다. Composable은 진입이 계기면 `LaunchedEffect`, 사용자 조작이 계기면 `rememberCoroutineScope().launch`로 부르고, ViewModel은 `viewModelScope`에서 부른다. 호출자의 scope가 취소되면 작업도 함께 끝나고, 실행 중인지 판단하는 가드는 `Job` 대신 `Boolean`과 `try`·`finally`로 둔다.

예: `CalendarSearchOpener`는 `rememberCoroutineScope()`를 받아 안에서 `launch`하지 않고 `suspend fun openHolidaySearch(name)`를 내보내며, 조작을 받은 Composable이 `coroutineScope.launch { ... }`로 부른다.

**최상위 함수와 확장 함수도 같다.** `CoroutineScope`를 수신 객체나 파라미터로 받아 안에서 `launch`하지 않고 `suspend` 함수로 둔다. 포커스 요청이나 입력 초기화처럼 계기와 같은 시점에 끝나야 하는 동기 부분은 `suspend` 함수에 넣지 않고 호출자가 `launch` 전에 수행한다. `launch` 안에 넣으면 다음 dispatch까지 미뤄진다. 예: `showDiaryFormAdded`는 색 전환과 스낵바 표시만 맡고, 제목 포커스 요청은 Add 화면의 Effect가 `launch` 전에 한다.

다음은 scope를 받는 것이 맞는 경우다. 그래도 `GlobalScope`나 클래스 안에서 만든 scope는 쓰지 않는다.

- Paging의 `cachedIn(scope)`처럼 라이브러리가 scope를 요구하는 호출. ViewModel이 `viewModelScope`를 넘긴다([viewmodel.md](viewmodel.md)).
- `approachLayout`의 배치 단계 콜백처럼 코루틴 밖에서 애니메이션을 시작해야 하는 Modifier. `rememberCoroutineScope()`를 넘기고, `Modifier.Node`로 만들면 노드의 `coroutineScope`를 쓴다.
- 스펙이 요구해 공통 계약이 `suspend`가 아닌 콜백형(`FilePicker.open()`처럼 선택 도구가 열린 동안 화면이 재생성돼도 결과를 받아야 하는 경우)이고 플랫폼 구현이 블로킹 대화상자를 띄우는 보조 class. 그 플랫폼 소스셋의 class나 `rememberXxx()` 팩토리가 `rememberCoroutineScope()`로 콜백을 잇는다.

## Dispatcher 주입

**`Dispatchers.IO`·`Dispatchers.Default`를 직접 참조하지 않고, `CoroutineDispatcher`를 생성자로 주입받아 `withContext(dispatcher)`로 쓴다.** Composable이 만드는 보조 class는 qualifier를 public으로 두고 앱 모듈의 플랫폼 binding container가 공급하며, 그래프가 만드는 `XxxFactory` 구현이 생성자로 받아 `rememberXxx()`에서 생성자에 넘긴다([di.md](di.md)). `compose:*`의 보조 class는 qualifier 없이 앱 모듈의 제공 함수가 dispatcher를 팩토리 생성자에 직접 넘긴다. 컴포넌트가 만드는 보조 class는 그 컴포넌트가 주입받은 dispatcher를 그대로 넘긴다.

wasm처럼 `IO`가 없는 플랫폼이 있으므로 어떤 dispatcher를 줄지는 플랫폼 소스셋의 binding container가 소유한다.

1. 모듈의 `di` 패키지에 `internal` `@Qualifier` 어노테이션을 하나 둔다(`FileDispatcher`, `LocationDispatcher`, `DiarySettingDispatcher`, `HolidayDispatcher`). 하나의 모듈 안에서는 dispatcher 하나를 공유한다. `feature:*:ui`에서 Composable이 만드는 보조 class의 qualifier는 위에 적은 대로 public으로 보조 class 곁에 둔다.
2. binding container의 제공 함수가 그 qualifier로 `CoroutineDispatcher`를 제공한다. `Dispatchers.IO`·`Dispatchers.Default`는 제공 함수에서만 참조하고, 기본 인자로도 두지 않는다. `IO`는 wasm에 없으므로 플랫폼 소스셋의 모듈에서, 모든 플랫폼에 있는 `Default`는 `commonMain` 모듈에서 제공해도 된다. 작업 전용 `CoroutineScope`를 만드는 제공 함수도 dispatcher를 명시해 넘긴다.
3. 컴포넌트는 같은 qualifier로 `CoroutineDispatcher`를 주입받는다.
4. 테스트는 `runTest`의 `testScheduler`를 공유하는 `TestDispatcher`를 생성자에 넘기고, scope를 받는 컴포넌트에는 `backgroundScope`를 넘긴다. 실패를 삼키는 `CoroutineExceptionHandler`처럼 제공 함수의 scope와 같은 구성이 필요하면 `CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler) + ...)`로 직접 만들어도 된다. 실제 서버처럼 다른 스레드의 작업을 기다릴 때는 `withTimeout` 대신 `runTest(timeout = ...)`로 한도를 준다. `runTest` 안의 `withTimeout`은 가상 시간으로 흘러 곧바로 시간 초과가 난다.

✅ 권장 예시:

```kotlin
// core:file:impl commonMain di/FileDispatcher.kt
@Qualifier
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
internal annotation class FileDispatcher

// core:file:impl nonWasmMain
@Module
@Configuration
public class NonWasmFileModule {
    @Factory
    @FileDispatcher
    internal fun providesFileDispatcher(): CoroutineDispatcher = Dispatchers.IO
}

// core:file:impl jvmMain
@Factory
internal class JvmFileLocalDataSource(
    @FileDispatcher private val dispatcher: CoroutineDispatcher,
) : FileLocalDataSource {
    override suspend fun size(uri: FileUri): Long = withContext(dispatcher) { uri.toFile().length() }
}
```

## 대상이 아닌 것

- 플랫폼이 특정 스레드를 요구해 `Dispatchers.Main`으로 옮기는 경우. 메인 큐에서만 읽고 쓰는 상태를 다루는 `NSURLSession` 대리 객체처럼 메인 스레드에서만 부를 수 있는 API가 그렇다.
- 콜백을 `suspendCancellableCoroutine`으로 기다리기만 하는 코드. 블로킹이 없어 옮길 것이 없다. 다만 CoreLocation 대리 객체처럼 콜백이 만든 스레드의 런 루프로 오는 API는 런 루프가 있는 호출한 스레드에서 만든다.
- `NonCancellable`만 더하는 `withContext`. 스레드를 옮기지 않는다.
