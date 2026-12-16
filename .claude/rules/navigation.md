---
paths:
  - "**/*NavKey*.kt"
  - "**/*DeepLink*.kt"
  - "**/*EntryInstaller.kt"
  - "core/navigation/**/*.kt"
---

# Navigation 규칙

화면 키(`NavKey`)와 딥링크를 어느 모듈이 소유하는지와, 화면 사이에 결과를 어떻게 돌려주는지를 소유한다. 코루틴과 생명주기는 [main-safety.md](main-safety.md)와 [compose.md](compose.md)가 소유한다.

## 화면과 딥링크는 feature ui가 그래프에 기여하고 앱이 모은다

**화면 entry와 화면 키 직렬화 등록은 `ScreenEntryInstaller`로, 딥링크는 `DeepLinkNavigation`으로 그 화면의 `feature:*:ui`가 `@ContributesIntoSet(AppScope::class, binding = binding<...>())` 클래스로 기여하고, `app:shared`는 `AppDependencies`의 `Set<ScreenEntryInstaller>`·`Set<DeepLinkNavigation>` 생성자 인자로 모으기만 한다([di.md](di.md)).** [Navigation 3 모듈화 가이드](https://developer.android.com/guide/navigation/navigation-3/modularize)가 DI의 Set으로 entry builder와 `DeepLinkMatcher`를 모으는 구성을 Metro 멀티바인딩으로 옮긴 것이다. 새 feature의 화면과 딥링크를 등록할 때 `app:shared`의 main 코드는 고치지 않는다. 등록 클래스를 더하고 `app/shared/build.gradle.kts`에 의존을 선언하며, 새 화면 키는 `ScreenNameTest`의 화면 이름 목록에 더한다.

- 등록 클래스는 `install`과 함께 `registerNavKeys`에서 자기 `api`의 `xxxNavKeys()`를 불러 화면 키 직렬화 등록을 기여하고, `AppDependencies`가 그것을 모아 백스택 저장 구성(`navKeySavedStateConfiguration`)을 한 번 만든다. 직렬화 등록을 별도 인터페이스로 나누지 않는다. 나누면 feature가 그 기여 클래스를 통째로 빠뜨려도 컴파일이 통과하지만, 같은 인터페이스의 추상 함수로 두면 구현하지 않은 등록 클래스가 컴파일되지 않는다.
- 화면 키 하나를 `xxxNavKeys()`의 `subclass` 목록에 빠뜨리는 것은 컴파일이 잡지 못하고, 그 키가 백스택에 있는 채로 상태를 저장할 때 실패한다. 화면 키를 더하면 같은 작업에서 `xxxNavKeys()`에도 더한다.
- 백스택 저장 구성을 `AppState`까지 넘기는 방법은 [di.md](di.md)의 `앱 루트는 AppDependencies를 받는다`가 소유한다.
- 백스택처럼 Compose가 소유한 앱 상태는 그래프에 넣지 않고, 앱이 구현한 `ScreenNavigator`를 `install`과 `open`의 인자로 넘긴다. 그래프 scope에 넣으면 구성 변경으로 백스택이 다시 만들어질 때 scope 수명을 따로 맞춰야 한다.
- 화면 키의 entry를 빠뜨리면 컴파일이 잡지 못하고 그 화면을 열 때 실패하므로, `AppEntryInstallerTest`가 앱과 같은 그래프에서 꺼낸 `AppDependencies`로 `registerNavKeys`가 등록한 화면 키마다 entry가 있는지 확인한다. 이 테스트의 키 목록과 entry는 같은 `Set<ScreenEntryInstaller>`에서 나오므로, 등록 클래스가 그래프에 들어오지 않으면(`@ContributesIntoSet`이나 `app/shared/build.gradle.kts`의 `ui` 의존 누락) 키와 entry가 함께 빠져 통과한다. 그 경우는 손으로 적은 화면 이름 목록을 등록된 화면 키와 비교하는 `ScreenNameTest`가 잡는다.
- 화면의 플랫폼 보조 class(파일 선택기 등)는 등록 클래스가 `XxxFactory`를 생성자로 받아 entry 함수의 인자로 내려보낸다([di.md](di.md)).
- entry 함수(`fileEntry` 등)는 internal로 두어 앱이 등록을 거치지 않고 부르지 못하게 한다. 여러 feature의 화면을 함께 배치하는 `app:shared` 테스트도 앱과 같은 그래프에서 모은 등록으로 entry와 백스택 저장 구성을 얻는다.
- **앱이 내비게이션 바 표시를 정할 때 필요한 화면의 성질은 `ScreenNavKey`의 getter 프로퍼티로 화면 키가 알린다.** 아래 화면 위에 겹쳐 열리는 화면은 `isOverlay`를, 주요 목적지 목록의 상세 영역에 놓이는 화면은 `topLevelListKey`를 override하고, `AppState`는 feature의 화면 키 타입을 분기하지 않고 이 값만 읽는다. backing field를 두면 저장 상태에 함께 직렬화되므로 `screenName`처럼 getter로만 선언한다.

### 딥링크

- 주소 문자열은 FCM·work·서버처럼 화면 모듈을 모르는 생산자가 쓰므로 `core:navigation`의 `ScreenDeepLink`에 두고 feature 모듈로 옮기지 않는다.
- 매처(`UriDeepLinkMatcher`·`DeepLinkUri`)는 Android 타깃이 있는 모듈에서만 만들므로 `feature:*:api`가 아니라 `feature:*:ui`에 둔다. `DeepLinkUri`는 Android에서 `android.net.Uri`로 typealias되어 JVM 변형과 바이트코드가 다르다. Android 타깃이 없는 `feature:*:api`·`core:navigation`은 Android 앱에 jvm 변형으로 들어가므로, 거기서 만들면 컴파일은 되고 Android 런타임에서 `NoSuchMethodError`가 난다.
- `openXxx` 정책은 등록 클래스 파일의 private 확장으로 둔다. 어느 주요 목적지 아래에 열지는 feature가 정하고, 주요 목적지까지의 백스택은 앱이 정하므로 `ScreenNavigator.topLevelBackStackOf`로 받는다.
- `List<DeepLinkNavigation>`은 순서를 정하지 않으므로 한 주소에는 하나의 `DeepLinkNavigation`만 맞아야 한다. 주소는 host를 달리하고, `AppDeepLinkNavigationTest`가 지원하는 주소마다 하나만 맞는지 확인한다. 겹치는 주소가 생기면 공식 가이드처럼 `MatchResult`의 `Comparable` 비교(`maxOrNull()`)로 바꾼다.

- 딥링크로 여는 상세는 화면 키의 `isStandalone = true`로 연다. 목록·상세 배치는 바로 아래 화면이 그 목록인지만 보고 참여를 판정하므로, 표시 없이 열면 목록을 보던 중 들어온 딥링크의 상세가 그 목록의 상세 영역에 놓인다. 화면 안에서 목록 항목을 눌러 여는 경로는 기본값(`false`)을 쓴다.

새 화면에 딥링크를 더할 때는 `ScreenDeepLink` 상수와 ui의 등록 클래스만 바뀐다. `AppState`에 화면별 분기나 `openXxx` 함수를 두지 않는다.

## `feature:*:api`에는 다른 모듈이 화면을 여는 데 필요한 것만 둔다

**`feature:*:api`에는 화면 키, 저장 상태 직렬화 등록 함수(`xxxNavKeys()`), 결과 타입과 결과 키, 여러 feature가 부르는 `navigateToXxx`만 둔다.** [Navigation 3 모듈화 가이드](https://developer.android.com/guide/navigation/navigation-3/modularize)가 `api` 모듈에는 내비게이션 키를, `impl` 모듈에는 entry와 화면 내용을 두라고 한 구분이다. `api`는 다른 feature와 앱이 의존하므로, 화면 내용을 정하는 코드를 두면 그 코드를 고칠 때 의존하는 모듈이 다시 컴파일되고 다른 feature가 남의 배치 정책을 부를 수 있게 된다.

- 백스택에서 어떤 키가 목록·상세의 상세 영역에 놓이는지 판정하는 함수(`isXxxListDetailPane`, `isXxxAddOnDetailPane`, `findXxxDetailPaneListKey`)는 entry의 metadata를 정하는 화면 내용이므로 그 feature의 `ui` 루트 패키지에 `internal`로 둔다(`XxxListDetailPane.kt`).
- 다른 모듈은 feature의 판정 함수를 부르지 않는다. 앱은 `ScreenNavKey`의 프로퍼티만 읽고, `app:shared`의 테스트는 앱과 같은 그래프에서 모은 entry의 `NavEntry.metadata`에 `ListDetailSceneStrategy.detailPane()`의 키가 있는지로 확인한다(`ShareAddDeepLinkTest`). `topLevelListKey`는 주요 목적지 목록의 상세 영역에 놓이는 화면만 override하므로, 그 밖의 화면이 단독으로 열리는지를 이 값으로 확인하면 단언이 항상 통과한다.

## 화면 간 결과 전달

**다른 화면이 만든 결과(추가한 항목의 id 등)는 Navigation 3의 `ResultEventBus`로 돌려받는다.** `AppNavigation`이 `LocalResultEventBus`로 하나를 제공한다.

- 결과 타입과 결과 키 함수는 결과를 보내는 화면의 `feature:*:api`에 둔다(`ContactAddedResult`, `contactAddedResultKey(requestKey)`). 같은 feature 안에서만 주고받는 결과는 `feature:*:ui`에 `internal`로 둔다(`QrScannedResult`).
- 다른 feature의 화면을 열어 결과를 받는 화면은 entry에서 `compose:core`의 `rememberResultRequestKey()`로 요청 키를 만들어, 여는 화면 키에 실어 보낸다(`TagAddNavKey(requestKey = addRequestKey)`). 결과 키에 요청 키가 들어가므로 같은 결과를 기다리는 화면이 백스택에 둘 이상 있어도 요청한 화면만 받는다.
- 보내는 화면은 화면 키의 `requestKey`가 `null`이 아닐 때만 `resultEventBus.sendResult(resultKey = ..., result = ...)`로 보낸다. 결과를 기다리는 화면 없이 열린 경우다.
- 받는 쪽은 `XxxResultEffect` 컴포저블에서 `ResultEffect<T>(resultKey = ...)`로 받아 콜백으로 넘긴다(`MemoContactAddedResultEffect`). `ResultEventBus`는 `resultEventBus: ResultEventBus = LocalResultEventBus.current` 파라미터로 받는다.

## 다이얼로그와 Bottom Sheet를 화면 키로 둘지

**다이얼로그나 Bottom Sheet는 다음을 모두 만족할 때만 화면 키로 두고, `compose:core`의 `BottomSheetSceneStrategy.bottomSheet()`나 Navigation 3의 `DialogSceneStrategy.dialog()` metadata로 entry에 올린다.** 하나라도 어긋나면 [compose.md](compose.md)의 `XxxDialogHost`와 `rememberDialogState()`로 호출 화면 안에 둔다. 기준 구현은 필터 시트(`CalendarHomeFilterNavKey`, `MemoHomeFilterNavKey` 등)다.

- **자기 ViewModel을 entry에서 얻는다.** entry마다 `ViewModelStore`가 따로 생기므로, 호출 화면의 ViewModel을 함께 써야 하는 다이얼로그(추가 화면의 태그·웹·연락처 선택 목록)는 같은 인스턴스를 얻을 길이 없다. 부모 entry의 owner를 넘기는 것은 [compose.md](compose.md)의 ViewModel 범위를 깨므로 하지 않는다.
- **결과를 UseCase로 저장하거나 `화면 간 결과 전달`로 돌려준다.** 결과가 호출 화면의 지역 state(폼 입력, 표시 방식, 날짜 고르기)로 들어가면 Host로 둔다.
- **진행 중인 처리에 묶이지 않는다.** 백스택은 `rememberSerializable`로 저장되므로 화면 키로 둔 다이얼로그는 종료 뒤 복원에서 다시 열린다. [화면 상태 유지 스펙](../../docs/spec/client/screen-state-retention.md)은 열린 다이얼로그를 되살리지만, 진행 중인 처리가 있어야만 의미가 있는 다이얼로그는 닫히므로 ViewModel의 진행 상태로 표시 여부를 정하는 Host로 둔다.

화면 키로 둔 다이얼로그는 `isOverlay = true`를 override해 내비게이션 바 표시가 아래 화면을 따르게 한다.

## 화면을 여는 콜백의 중복 이동

**사용자 조작으로 불리고 백스택에 화면 키를 더하기만 하는 `navigateToXxx` 콜백은 entry에서 `dropUnlessResumed { }`로 감싸 Screen에 넘긴다.** `NavBackStack.add`는 같은 키도 그대로 쌓고, `NavDisplay`는 전환이 끝나기 전까지 entry의 `LocalLifecycleOwner`를 `STARTED`로 묶어 두므로, 감싼 콜백은 연타나 전환 중 클릭을 버린다. 인자를 받는 콜백은 `compose:core`의 `dropUnlessResumedWithArg { id -> }`를 쓴다. Screen과 Scaffold는 감싸지 않는다.

다음은 감싸지 않는다.

- 여러 번 불려도 화면이 하나만 남는 이동. 상세 영역의 키를 걷어 내고 더하는 `core:navigation`의 `navigateToDetail` 계열(`navigateToMemoDetail` 등)과 `navigateToSettingDetail`, 필터 시트를 닫고 여는 `navigateToTagAddFromFilter`가 그렇다. 목록·상세 배치에서 전환 중에 다른 항목을 고르는 것도 받아야 한다.
- `RESUMED`가 아닐 때도 실행되어야 하는 이동. `navigateUp`, 딥링크, Effect가 부르는 이동(`navigateToCopiedMemo`, `navigateToGeminiSetting`, FileHome의 `navigateToAdd`)과 권한 요청 결과로 부르는 이동(`navigateToScan`)이 그렇다. 시스템 화면에서 돌아오는 중에는 아직 `RESUMED`가 아니다.

## 앱 시작 중 받은 딥링크

앱 밖에서 받은 주소는 `@SingleIn(AppScope::class)`인 `AppDeepLink`에 넣는다. Android `Activity`는 `appGraph.appDeepLink`로, Swift가 부르는 iOS `DiaryDeepLink`는 `DiaryStartupInitializer.startedGraph().appDeepLink`로 같은 인스턴스를 얻고, `App`은 `AppDependencies`로 받아 `OpenDeepLinkEffect`에 넘긴다. 그래프 밖의 전역 object에 두지 않는다. 화면이 아직 없을 때 받은 주소는 `AppDeepLink`가 가장 최근 하나를 남겨 두었다가 `OpenDeepLinkEffect`가 받는다. Android는 재생성(`savedInstanceState != null`)이면 처음 받은 주소를 다시 열지 않고 `onNewIntent`로 새 주소만 받는다.
