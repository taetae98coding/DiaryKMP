---
paths:
  - "compose/**/*.kt"
  - "feature/**/*.kt"
  - "app/**/*.kt"
  - "library/compose-ui/**/*.kt"
---

# Compose UI 규칙

## 파라미터 기본값과 선언 순서

**동작에 필수인 파라미터에는 어느 계층에서도 기본값을 두지 않는다.** no-op 기본값은 콜백을 빠뜨린 호출부를 컴파일러가 잡지 못하게 한다. 반환 타입이 `Unit`인 콜백(`onEvent`, `onClick`, `navigateUp`)은 필수로 두고, nullable 콜백은 `null`을 기본값으로 둔다.

**Screen 컴포저블은 `modifier` 외에 기본값을 두지 않는다.** 진입점마다 무엇이 주입되는지가 선언에 드러나야 하고, `metroViewModel()`처럼 호출부 문맥이 필요한 값이 컴포저블 안에 숨지 않아야 한다.

**Scaffold 이하 컴포저블은 표현에 관한 파라미터에 모두 기본값을 둔다.** preview와 테스트가 보여주려는 상태만 넘기게 하기 위해서다.

| 파라미터 | 기본값 |
| --- | --- |
| `rememberXxx()` 팩토리가 있는 state 홀더 | 그 팩토리 호출 |
| UI state provider | 기본값으로 생성한 state를 반환하는 람다. sealed UI state면 초기 상태(`Loading`, `Idle`) |
| nullable 콜백 | `null` |
| `Boolean` 플래그 | 비활성·기본 표현에 해당하는 값 |
| 목록·`Flow`·`LazyPagingItems` | 비어 있는 값 |

기본값으로 표현할 수 없는 도메인 데이터(식별자, 모델, 조회 결과)와 ViewModel, 내용을 채우는 `@Composable` trailing 슬롯은 필수로 남긴다.

선언 순서는 `필수 파라미터` → `modifier` → `나머지 선택 파라미터` → `trailing 슬롯`이다. 호출부는 기본값과 같은 값을 다시 넘기지 않는다.

```kotlin
@Composable
internal fun MemoHomeScreen(
    navigateToAdd: () -> Unit,
    componentVisibleProvider: () -> MemoHomeScaffoldComponentVisible,
    memoViewModel: MemoHomeViewModel,
    syncViewModel: SyncRefreshViewModel,
    modifier: Modifier = Modifier,
)

@Composable
internal fun MemoHomeScaffold(
    onEvent: (MemoHomeScaffoldEvent) -> Unit,
    onMemoListEvent: (MemoListEvent) -> Unit,
    modifier: Modifier = Modifier,
    memoListState: MemoListState = rememberMemoListState(),
    memoPagingItems: LazyPagingItems<MemoListItem> = remember { flowOf(PagingData.empty<MemoListItem>()) }.collectAsLazyPagingItems(),
    syncUiStateProvider: () -> SyncRefreshUiState = { SyncRefreshUiState() },
)
```

## state 읽기 지연

**상위 컴포저블 본문에서 state를 읽어 값으로 내려보내지 않고, 읽지 않은 채로 넘겨 그 값을 실제로 쓰는 컴포저블에서 읽는다.** ([defer reads](https://developer.android.com/develop/ui/compose/performance/bestpractices#defer-reads))

**미루는 방법은 state 홀더를 넘기는 것과 `xxxProvider`를 넘기는 것 둘이고, 홀더를 넘길 수 있으면 홀더를 넘긴다.** 쓰는 값이 하나여도 그렇게 한다.

**`xxxProvider`는 홀더를 넘길 수 없을 때 쓴다.** 다음 셋이 그렇다.

- 그 홀더를 모르는 컴포저블. `compose:*`의 공용 컴포넌트가 그렇다.
- 홀더에 없는 값. ViewModel이 노출해 `collectAsStateWithLifecycle`로 얻은 UI state와 거기에서 파생한 값이 그렇다.
- 홀더의 프로퍼티를 가공해 넘기는 값. 목록의 각 항목이 선택되었는지 같은 값이 그렇다.

홀더를 받은 컴포저블은 본문에서 필요한 프로퍼티만 읽는다. `xxxProvider`를 받은 컴포저블은 본문에서 한 번 호출해 지역 변수로 두고 쓴다. 호출부는 `xxxProvider = { state.value }`처럼 읽는 코드를 람다에 담고, 람다 밖에서 미리 읽지 않는다. 홀더를 넘기면서 그 프로퍼티를 값으로도 함께 넘기지 않는다(`state = state`와 `isSheetVisible = state.sheetState.isVisible`을 함께 넘기면 그 한 줄 때문에 호출부가 다시 구성된다).

다음은 값으로 그대로 넘긴다.

- 그 값이 바뀌면 어차피 그 컴포저블 전체가 다시 그려져야 하는 경우. 예: `DiaryCrossfade`의 `targetState`, `when` 분기의 대상
- 호출부가 state가 아닌 상수나 파라미터를 넘기는 경우

```kotlin
WebDetailPage(
    // 표시 방식은 홀더가 소유하므로 홀더를 넘긴다.
    state = state,
    // 조회 결과의 URL은 어느 홀더에도 없으므로 provider로 넘긴다.
    urlProvider = { uiStateProvider().urlOrEmpty() },
)
```

무엇을 읽을지는 `자주 바뀌는 state의 파생 값`이 정한다.

### 그리기·배치 단계로 미루기

값을 그리기나 배치에만 쓰면 composition에서 읽지 않고 람다 Modifier 안에서 읽는다. ([state reads](https://developer.android.com/develop/ui/compose/phases#state-reads))

**Modifier 확장 함수를 만들 때는 읽은 값이 아니라 state 홀더를 파라미터로 받는다.** 값으로 받으면 람다 Modifier를 써도 호출부가 composition에서 읽게 된다. 색이나 크기처럼 state가 아닌 값은 그대로 값으로 받는다.

```kotlin
// dateRange: LocalDateRange?가 아니라 홀더를 받아 그리기 단계에서 읽는다.
internal fun Modifier.calendarSelectBackground(state: CalendarSelectState, color: Color, /* ... */): Modifier =
    drawBehind {
        val dateRange = state.dateRange ?: return@drawBehind
        // ...
    }
```

레이아웃 결과를 state에 기록해 다른 컴포저블의 크기나 배치를 정하는 경우는 `Recomposition Loop (Cyclic Phase Dependency) 금지`를 따른다.

### 부수 효과는 코루틴에서 읽기

**state 변화를 계기로 부수 효과를 실행할 때는 그 값을 composition에서 읽어 `LaunchedEffect`의 key로 넘기지 않고, `snapshotFlow`로 코루틴 안에서 읽는다.** key에는 state 홀더와 ViewModel처럼 Effect 자체가 다시 시작되어야 할 때만 바뀌는 것을 둔다.

```kotlin
LaunchedEffect(state, pageViewModel) {
    snapshotFlow { state.viewMode }
        .filter { viewMode -> viewMode == WebDetailViewMode.RESPONSE }
        .collect { pageViewModel.load() }
}
```

값을 key로 두는 것은 값이 바뀌면 진행 중이던 작업을 취소하고 새 값으로 다시 시작해야 하고, 취소 경계가 코루틴 전체인 편이 `snapshotFlow { }.collectLatest { }`보다 읽기 쉬울 때뿐이다.

ViewModel의 `Flow<XxxEffect>`를 받는 방향은 `UI Effect 수집`을 따른다.

### 중단하지 않는 일회성 작업은 key 있는 `SideEffect`로 한다

**본문이 중단하지 않고 취소하거나 정리할 것도 없는 작업은 `LaunchedEffect(key)`가 아니라 `SideEffect(key)`로 실행한다.** key 있는 `SideEffect`(Compose runtime 1.12부터, key 4개는 1.13부터)는 key가 새 값일 때만, composition을 적용한 직후 메인 스레드에서 바로 실행한다. 처음 composition될 때도 실행한다. `LaunchedEffect`는 같은 일에 코루틴을 만들고 디스패처를 거쳐 나중에 실행한다. 외부 객체에 값을 설정하거나(`GoogleMapMyLocationEffect`), ViewModel의 일반 함수를 한 번 부르거나(`RestoreWebLoginEffect`), composition이 만든 launcher를 보조 객체에 연결하는 일(`rememberPermissionManager`)이 그렇다. ([SideEffect KDoc](https://developer.android.com/reference/kotlin/androidx/compose/runtime/package-summary))

- key 없는 `SideEffect`는 재구성될 때마다 실행하므로, 값이 바뀔 때만 반영하면 되는 설정에는 그 값을 key로 준다. 서로 다른 값에 따라 바뀌는 설정은 effect를 나눠 각자의 key를 준다(iOS `TopLevelTabBarEffect`).
- `snapshotFlow`·`collect`·`delay`·`withFrameNanos`·`withResumed`처럼 중단하는 호출이 있거나, key가 바뀔 때 진행 중인 일을 취소해야 하면 `LaunchedEffect`를 쓴다. 정리가 필요하면 `DisposableEffect`를 쓴다.
- 초점 요청은 `SideEffect`로 옮기지 않고 `RequestFocusEffect`를 쓴다. 적용 직후에는 대상 노드가 아직 창에 붙지 않았을 수 있고, `RequestFocusEffect`는 화면이 resumed가 될 때까지 기다린다.

## 표시 여부는 호출부가 정한다

**컴포넌트는 자기 자신을 그릴지를 파라미터로 받지 않는다.** `isVisible`, `isVisibleProvider`를 받아 본문을 비우거나 `DiaryScaleVisibility`로 자신을 감추지 않고, 호출부가 `if`나 `DiaryScaleVisibility`로 컴포넌트를 감싼다. 컴포넌트가 받으면 호출부에서 그려지는지가 보이지 않는다.

**호출부 본문에서 표시 여부를 읽으면 `state 읽기 지연`을 어기게 될 때는 `XxxHost` 컴포저블로 감싼다.** Host는 표시 여부를 state 홀더나 provider로 받아 자기 본문에서 읽고, 보일 때만 컴포넌트를 호출한다(`DiaryListSortBottomSheetHost`, `DiaryDatePickerDialogHost`). Scaffold의 `floatingActionButton`이나 상단 바의 `actions`처럼 따로 다시 구성되는 슬롯 람다 안에서는 Host 없이 그 람다 안에서 읽어도 된다. 다이얼로그와 Bottom Sheet를 Host 대신 화면 키로 둘지는 [navigation.md](navigation.md)의 `다이얼로그와 Bottom Sheet를 화면 키로 둘지`가 정한다.

**컴포넌트의 일부만 감춰야 하면 컴포넌트에 부분 표시 플래그를 더하지 않고, Host가 감추지 않는 부분만 따로 그린다.** `DiaryListSortBarHost`는 정렬 컨트롤을 감출 때 끝 쪽 컨트롤만 `DiaryListSortBarTrailing`으로 그린다.

다음은 이 규칙의 대상이 아니다.

- 부모 컴포저블이 자식의 표시 여부를 정하는 것(Scaffold가 `componentVisibleProvider`로 떠 있는 버튼을 넣을지, 상단 바가 뒤로가기 버튼을 넣을지). 단, 그 결정으로 부모 자신이 통째로 비면 대상이 된다.
- `DiaryScaleVisibility`, `DiaryScaleFadeVisibility`처럼 표시 전환 자체가 역할인 래퍼.

### 표시 전환은 `CapturedAnimatedVisibility`로 한다

**나타나고 사라지는 전환은 `AnimatedVisibility` 대신 `CapturedAnimatedVisibility`로 그린다(`DiaryScaleVisibility`, `DiaryScaleFadeVisibility`도 그렇게 그린다).** `CapturedAnimatedVisibility`는 `visible`이 false가 되는 즉시 콘텐츠의 composition을 없애고, 마지막으로 그린 프레임을 그래픽 레이어로 사라지게 한다. 그래서 사라지는 동안 콘텐츠가 읽는 값이 null이나 다른 값으로 바뀌어도 화면에는 사라지기 직전의 모습이 남고, 호출부는 마지막 값을 붙잡아 두는 `remember`를 따로 두지 않는다. ([CapturedAnimatedVisibility KDoc](https://developer.android.com/reference/kotlin/androidx/compose/animation/package-summary), [2026년 11월 릴리스 블로그](https://developer.android.com/blog/posts/jetpack-compose-november-2026-release))

- 사라지는 동안의 콘텐츠는 그림일 뿐이라 누르기·포커스·접근성에 반응하지 않고, 안의 애니메이션도 멈춘다.
- `AnimatedVisibility`는 사라지는 동안에도 콘텐츠가 살아 있어야 할 때(자식에 `Modifier.animateEnterExit`가 필요하거나, 끝날 때까지 입력을 받거나 애니메이션을 이어야 할 때)만 쓴다.
- `CapturedAnimatedVisibility`에는 `RowScope`·`ColumnScope` 오버로드가 없고 기본 전환이 `fadeIn() + expandIn()`, `shrinkOut() + fadeOut()`이다. Row·Column 안에서 바꿀 때는 그 오버로드의 기본값(`expandHorizontally`·`shrinkHorizontally`, `expandVertically`·`shrinkVertically`와 fade)을 명시해 모양을 유지한다.

## ViewModel을 꺼내는 자리

**`metroViewModel`·`assistedMetroViewModel`은 entry 함수(`XxxEntry.kt`), Content, 앱 루트 `App` 세 곳에서만 부른다.** entry 함수는 얻은 ViewModel을 Screen의 인자로 넘기고, Screen·Scaffold·컴포넌트는 부르지 않고 파라미터로 받는다. 그 밖의 그래프 조회는 [di.md](di.md)의 `그래프 조회는 진입점에서만 한다`가 막는다.

## `compose:*`의 domain 의존

**`compose:*`는 `core:model`의 모델을 받아 그리고, `domain:*`에서는 표시 값을 계산하는 순수 함수만 쓴다.** UseCase와 Repository는 주입받지 않고, 조회하거나 저장한 결과는 `feature:*`의 ViewModel이 만들어 파라미터로 넘긴다. 같은 계산을 화면과 다른 진입점이 함께 써야 하므로 계산은 domain이 소유하고 컴포넌트는 그 함수를 부르기만 한다. 예: `DDayCard`의 `DDayDetail.count(today)`, `MusicCard`의 `toYoutubeVideoThumbnailOrNull()`, `RoutineCardText`의 `progress`·`achievementRate`·`hasCycleProgress`.

## 공용 컴포넌트의 상태만 다루는 Effect의 자리

**`compose:*`의 상태 홀더만 인자로 받고 feature의 타입(ViewModel, 화면 키)을 쓰지 않는 Effect는 그 상태 홀더가 있는 `compose:*` 모듈에 둔다.** `feature:core`에 두면 그 Effect 하나 때문에 `feature:core`가 해당 `compose:*`를 `api`로 넘기게 되어, 그 컴포넌트를 쓰지 않는 feature까지 그 모듈을 보게 된다. 예: `RoutineListState`의 `today`가 바뀔 때 호출자에게 알리는 `UpdateRoutineTodayEffect`는 `compose:routine`에 있다.

## ViewModel 파라미터 이름

Screen 컴포저블이 받는 ViewModel 파라미터의 이름은 개수에 따라 정한다.

- **하나만 받으면 `viewModel`로 둔다.**
- **둘 이상 받으면 각각 그 ViewModel이 맡은 관심사를 이름으로 둔다**(`memoViewModel`, `syncViewModel`, `placeMapViewModel`). 화면 이름은 접두사로 붙이지 않는다.

Screen 안의 private Effect 컴포저블은 ViewModel을 하나만 받더라도 화면이 여러 ViewModel을 쓰면 관심사 이름을 그대로 쓴다(`FetchCurrentLocationEffect(mapViewModel: PlaceHomeMapViewModel)`).

## UI Event 전달

Scaffold처럼 사용자 상호작용이 있는 화면 컴포저블은 상호작용마다 개별 콜백 파라미터를 나열하지 않고, sealed interface로 선언한 Event와 단일 `onEvent` 콜백으로 전달한다.

- Event 타입은 `XxxScaffoldEvent`처럼 컴포저블 이름을 접두사로 한다.
- Event에는 처리에 필요한 최소 데이터만 담는다. 모델 전체 대신 식별자(id)처럼 처리 측이 실제로 사용하는 값만 전달한다.
- Event의 해석(내비게이션, ViewModel 호출)은 Screen 컴포저블에서 `when` 분기로 처리한다.

### 재사용 컴포저블의 Event

**`public`, `internal`로 재사용하는 컴포저블이 콜백을 3개 이상 노출하면 그 컴포저블이 소유하는 Event를 선언하고 `onEvent` 하나로 받는다.**

- Event 이름은 그 컴포저블 묶음을 가리키는 이름으로 두고(`MemoListEvent`, `PrimaryTagPickerEvent`), 같은 묶음의 하위 컴포저블(목록, 행, 버튼)은 콜백이 3개 미만이어도 새 Event를 만들지 않고 그 Event를 그대로 올린다.
- 다이얼로그의 표시 여부를 Host 컴포저블이 소유하면 `onDismissRequest`는 Event에 넣지 않고 파라미터로 남긴다.
- 처리에 필요한 값을 그 컴포저블이 모르면 `xxxProvider: () -> T` 파라미터로 받아 Event를 만들 때 읽는다. 상위에서 Event를 다시 감싸 값을 채우지 않는다.

**Scaffold가 그런 컴포저블을 쓰면 자기 `XxxScaffoldEvent`와 섞지 않고 `onEvent`, `onXxxEvent`를 따로 받아 그대로 넘긴다.** Scaffold는 하위 컴포저블의 Event를 자기 Event로 번역하지 않고, 해석은 Screen이 각 Event별 핸들러에서 한다. 여러 Scaffold가 같은 컴포저블을 쓰면 해석에 ViewModel이 필요 없는 핸들러는 그 컴포저블과 같은 패키지에 두고 함께 쓴다.

```kotlin
// Scaffold: PrimaryTagPickerDialogHost(dialogState = state.tagPickerDialogState, onEvent = onTagPickerEvent)
MemoAddScaffold(
    onEvent = { event -> handleMemoAddEvent(event = event, ...) },
    onTagPickerEvent = { event -> handlePrimaryTagPickerEvent(event = event, ...) },
)
```

## UI Effect 수집

ViewModel이 노출하는 one-shot Effect(`Flow<XxxEffect>`)를 UI에서 수집할 때는 다음을 따른다.

- Effect 수집 로직은 화면 컴포저블 본문에 두지 않고, 의도가 드러나는 이름의 별도 컴포저블 함수(`LoginHomeScreenEffect`)로 분리한다.
- Effect를 수집할 때는 `compose:core`의 `CollectEffect(effect) { value -> ... }`를 쓴다. 라이프사이클 인지 수집은 `CollectEffect`가 소유하므로 `flowWithLifecycle`을 직접 이어 붙이지 않는다.
- 값이 바뀔 때 작업을 실행하는 트리거 `StateFlow`([viewmodel.md](viewmodel.md)의 `노출하는 Flow`)도 `CollectEffect`로 수집한다. 넘기는 Flow가 바뀌면 수집을 다시 시작하므로 `filterIsInstance()` 같은 연산자를 컴포저블 본문에서 이어 붙이지 않고 `onEffect`에서 UiState를 구분한다.

## 생명주기는 호출자가 소유한다

**`Lifecycle`·`LifecycleOwner`·`lifecycleScope`는 Composable 안에서 `LocalLifecycleOwner.current`로 읽는다. 일반 class, ViewModel, state 홀더는 이들을 생성자로 받지 않는다.** 어느 생명주기를 따를지는 호스트(Activity, `ComposeUIViewController`, `NavDisplay`의 entry)가 CompositionLocal로 정하고, 테스트는 `CompositionLocalProvider(LocalLifecycleOwner provides TestLifecycleOwner(...))`로 바꿔 끼운다. 생명주기 외의 작업을 어디서 시작하는지는 [main-safety.md](main-safety.md)의 `그 밖의 작업은 suspend로 내보내고 호출자가 scope를 정한다`가 소유한다.

관찰 수단은 계기에 따라 고른다.

| 계기 | 수단 |
| --- | --- |
| ViewModel의 UI state | `collectAsStateWithLifecycle` |
| ViewModel의 one-shot Effect·트리거 Flow | `CollectEffect` (`UI Effect 수집`) |
| Flow가 아닌 반복(타이머 등)을 활성 상태에서만 | `repeatOnLifecycle` |
| 화면 진입·이탈 자체 | `LifecycleEventEffect`, key가 필요하면 `LifecycleStartEffect`·`LifecycleResumeEffect` |
| 플랫폼 View의 생명주기 전달(지도 등) | `DisposableEffect(lifecycle, view)` 안에서 `LifecycleEventObserver`를 붙이고 `onDispose`에서 뗀다 |

CameraX의 `bindToLifecycle(owner, ...)`처럼 플랫폼 API가 `LifecycleOwner`를 요구하면 Composable이 읽은 값을 private 함수의 인자로 넘기기만 한다. 그 함수가 owner를 저장하거나 observer를 스스로 붙이지 않는다.

## Preview

**UI를 그리는 `public`, `internal` 컴포저블에는 Preview를 하나 이상 둔다.** `private` 컴포저블은 필수가 아니지만, 표현이 상태에 따라 갈리면 둔다.

- Preview 함수는 대상과 같은 파일에 `private`으로 두고 이름을 `대상이름Preview`로 한다.
- 화면 단위는 `@ScreenPreview`, 그 이하 표현 단위는 `@ComponentPreview`, 아이콘 하나만 그리는 컴포저블은 `@IconPreview`(모두 `compose:theme`)를 붙이고 본문을 `DiaryTheme`으로 감싼다.

### Preview를 두지 않는 컴포저블

다음은 UI를 그리지 않으므로 Preview를 두지 않는다.

- **Screen**: ViewModel과 내비게이션을 Scaffold에 연결하는 배선이다. 대신 Scaffold에는 Preview를 반드시 둔다.
- **Content**: Scaffold 슬롯 안에서 자기 ViewModel을 얻어 표현 컴포저블에 연결하는 배선이다.
- **Connector**: Screen이나 Content가 얻은 ViewModel을 파라미터로 받아 표현 컴포저블에 연결하는 배선이다. Screen이 여러 ViewModel을 함께 조율해야 해서 Content가 자기 ViewModel을 직접 얻을 수 없거나(`SearchHomeScreen`이 검색어를 함께 넘기는 `SearchHomeMemoConnector` 등), 여러 화면이 ViewModel만 다른 같은 배선을 함께 쓸 때(`EntityDetailMemoConnector`)만 둔다. Content와 마찬가지로 자기 자신은 아무것도 그리지 않고, 위임받는 표현 컴포저블(`SearchHomeMemoList`, `EntityDetailMemoTab`)에 Preview를 둔다.
- **Effect**, **`rememberXxx` 팩토리**: 아무것도 그리지 않는다.

Content를 빼는 것은 다음 둘을 모두 만족할 때만이다. 하나라도 어긋나면 Preview를 둔다.

- 자기 ViewModel을 직접 얻는다. Screen이 주입해 주는 것을 받기만 하면 Content가 아니라 Connector다.
- 자기 자신은 아무것도 그리지 않고 Preview가 있는 표현 컴포저블에 전부 위임한다. 레이아웃, 여백, 분기 표현이 Content 본문에 있으면 안 된다.

**탭이나 페이지처럼 한 entry 안에서 갈리는 Content는 ViewModel 범위를 자기 것으로 좁힌다.** Screen이 `rememberViewModelStoreProvider()`를 만들어 내려보내고, Content가 `rememberViewModelStoreOwner(key = 탭 또는 페이지, provider = viewModelStoreProvider)`로 얻은 owner를 `LocalViewModelStoreOwner`로 제공한 안에서 `metroViewModel`·`assistedMetroViewModel`을 부른다(`WebDetailMemoContent`, `HolidayHomeYearContent`). entry의 범위에서 그대로 얻으면 같은 타입의 ViewModel(`SyncRefreshViewModel`, 연도마다 다른 `HolidayHomeYearViewModel`)이 탭과 페이지 사이에 하나로 공유된다. 필터 Bottom Sheet처럼 화면에 하나뿐인 Content(`MemoHomeFilterContent`)는 좁히지 않는다.

### 상태별 Preview는 @PreviewParameter로 공급

**표현이 상태에 따라 갈리면 상태마다 Preview 함수를 만들지 않고 `@PreviewParameter`로 값을 공급한다.**

- Provider 이름은 값이 되는 타입에 `PreviewParameter`를 붙인다(`MemoDetailUiStatePreviewParameter`). 한 파일에서만 쓰면 그 파일에 `private`으로, 여러 파일이 공유하면 별도 파일에 `internal`로 둔다.
- `Boolean` 하나로 갈리는 표현은 `compose:theme`의 `BooleanPreviewParameter`를 쓴다.
- 두 개 이상의 값이 함께 달라지면 Provider 타입을 `Pair`로 두지 않고 의미가 드러나는 `private data class`로 묶는다.
- 공급한 값에서 파생되는 나머지 인자는 Preview 본문에서 계산한다.

Provider의 `values`에 넣을 도메인 모델은 Preview마다 새로 만들지 않고 모듈의 Preview 팩토리 파일에 `previewXxx()` 팩토리로 두고 함께 쓴다. 파일 이름은 `feature:*:ui` 모듈은 `PreviewModel.kt`, `compose:*` 모듈은 `Preview<모듈명>.kt`(예: `PreviewMemo.kt`)다.

## 권한 관리자 공유

**한 Screen에서 `rememberPermissionManager()`는 한 번만 호출하고, 그 인스턴스를 권한 요청과 허용 여부 조회(`rememberIsPermissionGranted(permission, permissionManager)`)에 함께 넘긴다.** 호출한 자리마다 새 인스턴스가 생기므로, 요청과 조회가 다른 인스턴스를 쓰면 요청 결과가 조회 쪽 `isGranted`에 반영되지 않는다.

Screen이 만든 인스턴스는 파라미터로 내려보낸다. 요청과 조회를 함께 쓰는 컴포저블은 `PermissionManager`를 파라미터로 받고, 기본값에만 `rememberPermissionManager()`를 둔다.

## 테스트를 위한 슬롯·파라미터 금지

운영 코드가 쓰지 않는 슬롯이나 파라미터를 테스트를 위해 컴포저블에 열지 않는다. 슬롯은 운영에서 서로 다른 내용을 넣는 호출자가 둘 이상일 때만 연다.

테스트하기 어려운 컴포저블은 다음 순서로 해결한다.

1. 검증할 규칙을 담은 부분을 의도가 드러나는 이름의 컴포저블이나 함수로 분리하고 그것을 직접 테스트한다. 기다림, 재실행 판정, 조건 분기처럼 표현이 아닌 규칙은 Effect 컴포저블로 분리한다.
2. 분리한 조각을 `internal`로 두어 같은 모듈의 테스트가 직접 구성하게 한다. 파라미터를 늘리지 않는다.
3. 지도, 웹 표시 수단, 카메라 미리보기처럼 플랫폼 표시 요소를 그리는 부분 때문에 화면을 구성할 수 없으면, 그 부분이 운영에서 플랫폼별 구현을 바꿔 끼우는 경계로 그려지는지 확인하고 테스트에서 그 경계에 대체 구현을 넣는다. 지도는 `플랫폼별 표현은 Override로 바꿔 끼운다`의 Override라 CompositionLocal(`LocalDiaryMapContentOverride`)에 넣고, 웹 표시 수단과 카메라 미리보기는 [di.md](di.md)의 `XxxContent`(`WebViewContent`, `QrScanCameraPreviewContent`)라 화면 컴포저블의 인자로 넘긴다. 둘 다 운영이 쓰는 경계라 테스트를 위한 슬롯이 아니다. 대체 구현으로 판정하는 것은 그 경계 바깥의 결과뿐이며, 경계 안쪽(실제 렌더링, 플랫폼 입력 처리, 플랫폼이 정하는 생명주기)의 결과는 대체 구현으로 판정하지 않는다.
4. 그래도 결정적으로 자동화할 수 없으면 자동화하지 않는다. 테스트 케이스 문서에 `작성하지 않는 이유`를 남기고, 통과시키려고 운영 코드의 구조를 바꾸지 않는다. 테스트만을 위해 새 Override나 `XxxContent`를 만들지 않는다.

## 플랫폼별 표현은 Override로 바꿔 끼운다

**플랫폼마다 다른 표현으로 그리는 공통 컴포넌트와 플랫폼 표시 요소를 그리는 컴포넌트는 Material3의 Component Override API와 같은 모양으로 둔다(`DiaryFloatingActionButtonOverride`가 기준 구현이다).** `expect`/`actual`이나 전역 레지스트리로 갈라 두면 첫 composition 전에 세팅되었는지에 기대게 되고, 테스트와 Preview에서 바꿔 끼울 수 없다.

- `commonMain`에 `XxxOverride` 인터페이스(`@Composable fun XxxOverrideScope.Xxx()`)와 `XxxOverrideScope`(`internal constructor`), 기본 구현, `staticCompositionLocalOf`로 만든 `LocalXxxOverride`를 같은 패키지에 둔다. 기본 구현은 Android·데스크톱·웹의 표현(`MaterialXxxOverride`)이나 실제 플랫폼 구현(`PlatformXxxOverride`)이다.
- 공개 컴포저블은 받은 파라미터로 Scope를 만들어 `with(LocalXxxOverride.current) { scope.Xxx() }`로 그리고, 그 밖의 일은 하지 않는다.
- iOS 구현은 `iosMain`의 `UiKitXxxOverride`로 두고, iOS Compose 루트에서 `ProvideUiKitComponentOverrides`가 한 번에 제공한다. 화면 코드는 플랫폼을 분기하지 않는다.
- Scope에는 모든 구현이 그리는 데 필요한 값만 둔다. 테스트에서만 읽는 값을 Scope에 더하지 않는다.
- 플랫폼 API를 부르는 일(권한, 파일 선택, 로그인 등)처럼 화면 표현이 아닌 갈래는 이 규칙의 대상이 아니다. Composable이 만드는 보조 class는 [di.md](di.md)의 `XxxFactory`로, 그 밖의 갈래는 `expect`/`actual`로 나눈다.
- 플랫폼 구현이 dispatcher나 서버 같은 그래프 의존을 가지면(지도) 그 구현은 의존을 생성자로 받는 class로 두고, `App` 루트가 `AppDependencies`로 받아 제공한다. 한 feature 안에서만 쓰는 표시 요소(QR 카메라 미리보기, 웹 상세의 웹 표시 수단)는 그래프 의존이 없어도 Override 대신 [di.md](di.md)의 `XxxContent`로 등록 클래스가 주입받는다. 표시 요소가 읽는 앱 범위 상태(웹 로그인을 되돌리는 중인지 알리는 `DiaryWebSession`)는 전역 `object`에 두지 않고 `App` 루트가 CompositionLocal(`LocalDiaryWebSession`)로 한 번 제공하며, 기본값은 `App` 없이 그리는 Preview와 테스트가 그대로 동작하는 값으로 둔다. 그 플랫폼의 `PlatformXxxOverride` 기본값은 제공이 빠졌음을 알리는 구현으로 둔다([di.md](di.md)의 `플랫폼 표시 요소의 그래프 의존은 Override 구현이 받는다`).
- 플랫폼별 표현을 두는 공통 컴포넌트는 [플랫폼별 컴포넌트 표현 범위](../../docs/design/platform-presentation.md)의 허용 목록에 있는 것뿐이다. 목록에 없는 컴포넌트는 모든 플랫폼에서 Material 3 컴포넌트를 그대로 쓰고 Override를 만들지 않는다. 새 컴포넌트에 플랫폼별 표현이 필요하면 그 문서의 목록에 먼저 더한다. 지도처럼 플랫폼 표시 요소를 그리는 컴포넌트는 이 목록과 관계없이 Override로 둔다.

### 네이티브 뷰의 `update`에는 불변 값을 넘긴다

**`UIKitView`·`UIKitViewController`·`AndroidView`의 `update`는 블록 안에서 state를 읽어 불변 값으로 만든 뒤 네이티브 렌더러에 넘긴다. 렌더러(Swift 포함)가 Kotlin snapshot state를 provider로 다시 읽게 하지 않는다.** 렌더러가 추적 밖에서 state를 읽으면 `update`가 다시 실행되지 않아, 값을 억지로 한 번 읽는 줄을 두게 된다([kotlin.md](kotlin.md)의 `값 읽기로 동작을 일으키지 않는다`).

- 글자마다 바뀌는 값 때문에 항목 목록을 다시 모으지 않으려면, 항목에는 state 홀더를 담고 `update` 안의 변환 함수가 값을 복사해 넘긴다(`UiKitTopBarSearchSource.toUiKitTopBarSearch()`).
- 네이티브 쪽에서 같은 값인지 판단해야 하면 복사한 값과 비교하지 않고, 쓰기 콜백을 받은 Kotlin이 현재 state와 비교한다. 복사한 값은 마지막 `update` 시점의 값이라 그 사이에 바뀐 값을 잘못 거를 수 있다.

### 네이티브 뷰가 약하게 참조하는 대리 객체는 Kotlin 쪽이 붙잡는다

**`WKWebView.navigationDelegate`처럼 네이티브 뷰가 대리 객체를 약하게 참조하면, 뷰를 쓰는 동안 Kotlin 쪽 소유자가 대리 객체를 붙잡아 둔다.** 컴포저블은 `remember`로(`rememberOtherAppUrlNavigationDelegate`), 뷰를 감싼 클래스는 뷰를 떼어 낼 때까지 필드로(`WebKitWebViewBridge`) 둔다. 붙잡지 않으면 대리 객체가 먼저 해제되어 콜백이 오지 않는다. 이 이유는 여기에만 적고 호출부에 주석으로 반복하지 않는다.

### 데스크톱 웹뷰는 Compose 아래에 그리고 입력만 Compose로 넘긴다

**데스크톱(macOS)의 WKWebView는 창의 contentView에 붙이고 레이어를 Compose(Skia) 레이어 아래에 둔다(`WebKitWebViewBridge.placeBelowCompose`).** 그대로 두면 나중에 붙은 웹뷰가 Compose 위에 그려져 같은 창의 다이얼로그·팝업·스낵바를 가린다. `compose.interop.blending`을 켜 두어야 Compose가 `SwingPanel` 자리를 투명하게 비워 그 자리로 웹뷰가 보인다(`JvmApp`).

**AppKit은 그리기 순서가 아니라 뷰 계층으로 마우스 입력의 대상을 정하므로, 웹뷰 위에 그린 Compose 내용을 눌러도 입력은 웹뷰로 간다.** 그래서 웹뷰가 `hitTest:`에서 nil을 돌려 입력을 contentView(AWT를 거쳐 Compose)로 넘기는 자리를 따로 정한다(`WebKitInputPassThrough`).

- 웹뷰보다 위에 Compose 레이어(다이얼로그, 팝업)가 열리면 웹뷰 전체가 입력을 넘긴다(`ignoreInputWhileCoveredByOverlay`).
- 같은 레이어에서 웹뷰 위에 겹쳐 그린 요소는 `compose:core`의 `Modifier.nativeViewInputOverlay()`를 단 자리만 입력을 넘긴다. 웹뷰 위에 겹치는 요소를 새로 두면 이 modifier를 함께 단다(지도 제공자 전환 컨트롤, WebDetail 스낵바). 모바일에서는 아무 일도 하지 않는다.

다시 볼 조건과 남은 제약은 [tech-debt](../../docs/tech-debt/desktop-webview-below-compose.md)가 소유한다.

## Recomposition Loop (Cyclic Phase Dependency) 금지

`onSizeChanged`로 기록한 크기를 형제의 크기나 배치에 쓰지 않고 custom `Layout`으로 한 measure pass 안에서 해결한다. ([recomposition loop](https://developer.android.com/develop/ui/compose/phases#recomp-loop))

- `IntrinsicSize`는 실측과 다를 수 있으므로(예: Material3 `TextField`의 intrinsic 높이) 쓰면 크기 일치를 검증하는 테스트를 함께 둔다.
- lazy 컨테이너처럼 custom `Layout`으로 표현할 수 없을 때만 state로 넘기고, `Modifier.layout`이나 `Modifier.offset { }`처럼 배치 단계에서만 읽는다.
- **`onGloballyPositioned`로 받은 좌표를 state에 저장해 다른 노드를 배치하지 않는다.** 콜백은 배치가 끝난 뒤에 불리므로 첫 프레임은 좌표 없이 배치되고 다음 프레임에 다시 배치된다. 자식을 부모 좌표 기준으로 배치할 때는 부모에 `Modifier.onPlaced`를 붙여 `LayoutCoordinates`를 state가 아닌 `Ref`에 담고 자식의 `Modifier.offset { }`에서 읽는다(`CalendarHomeMoveGhost`). `onPlaced`는 자식이 배치되기 전에 불린다.
- 제스처처럼 이벤트 시점에만 좌표가 필요하거나 composition 밖 객체에 경계를 기록하는 `Modifier.Node`는 좌표를 노드의 필드나 일반 프로퍼티에 두고 state에 쓰지 않는다(`CalendarDragNode`, `CalendarMoveItem`).

## 시스템 영역 회피는 Scaffold inset이 맡는다

**화면 단위의 시스템 영역 회피는 `Scaffold`의 `contentWindowInsets`와 `innerPadding`이 맡는다.**

**소프트 키보드를 여는 입력이 있는 화면은 `contentWindowInsets`에 `DiaryScaffoldDefaults.contentWindowInsets`를 넘겨 본문 전체를 키보드 위로 줄인다.** `ScaffoldDefaults.contentWindowInsets`는 키보드를 포함하지 않는다. 떠 있는 버튼, `FloatingActionButtonMenu`, `snackbarHost` 슬롯의 스낵바도 본문과 함께 키보드 위로 올라간다. 슬롯 안에서 `imePadding()`처럼 inset을 다시 읽지 않는다. 조상이 소비하지 않은 시스템 내비게이션 바 높이가 한 번 더 빠진다.

**가로 시스템 영역은 `AppNavigation`이 `NavDisplay`에 `Modifier.navigationHorizontalInsetsPadding()`으로 한 번 피하고 소비한다.** 목록·상세 배치처럼 화면 여럿이 가로로 나란히 놓이면 각 화면의 `Scaffold`가 같은 가로 inset을 따로 피해 시작 쪽이 아닌 화면의 본문이 그만큼 밀린다. iPad의 탭 사이드바는 사이드바 너비를 시작 쪽 safe area로 보고하므로 상세 영역이 사이드바 너비만큼 밀렸다. 화면은 `DiaryScaffoldDefaults.contentWindowInsets`를 그대로 쓰고 가로 inset을 따로 피하거나 소비하지 않는다.

**목록·상세 배치에서 두 영역을 함께 표시하는 동안의 소프트 키보드는 `AppNavigation`의 `ListDetailImePaddingNavEntryDecorator`가 entry마다 한 번 피하고 소비한다.** 입력이 없는 목록 화면은 `ScaffoldDefaults.contentWindowInsets`를 써서, 상세 영역의 입력이 연 키보드가 목록 아래쪽을 가리고 끝까지 스크롤할 수 없었다. 목록 화면의 `Scaffold`를 화면마다 바꾸지 않으며, 한 영역만 표시할 때는 decorator가 아무것도 하지 않는다. 소비한 높이는 안쪽 `Scaffold`의 아래쪽 inset에서 빠지므로 `DiaryScaffoldDefaults.contentWindowInsets`를 쓰는 화면도 여백이 두 번 들어가지 않는다. entry 안에서 `WindowInsets.ime`의 값을 직접 읽어(`asPaddingValues()`, `getBottom()`) 여백으로 쓰면 소비가 반영되지 않아 두 번 들어간다.

**`Modifier.fitInside(WindowInsetsRulers.Xxx.current)`는 본문 일부만 시스템 영역을 피하고 나머지는 그대로 두어야 할 때만 쓴다.** 예: 소프트 키보드가 열릴 때 결과 영역만 줄이고 상단 바와 탭 행은 키보드와 관계없이 제자리에 두는 경우. 여러 영역을 함께 피할 때는 `RectRulers.innermostOf(...)`로 묶고, 붙이는 노드는 `fillMaxSize`나 `weight`처럼 앞선 modifier나 부모가 크기를 정한 자리에 둔다. ([WindowInsetsRulers](https://developer.android.com/develop/ui/compose/system/evaluate-rulers))

rulers는 배치 단계에서만 값을 주므로 다음을 품는 영역에는 쓰지 않고 `DiaryScaffoldDefaults.contentWindowInsets`나 `innerPadding`을 쓴다.

| 대상 | 이유 |
| --- | --- |
| lazy 목록의 `contentPadding`처럼 측정에 필요한 여백 | 측정 단계에서는 rulers 값을 읽을 수 없다 |
| `verticalScroll`, lazy 목록의 항목처럼 높이가 제한되지 않은 자리 | `fitInside`는 크기가 정해진 제약에서만 영역에 맞춘다 |
| Material 3 `FloatingActionButtonMenu`를 자손으로 두는 영역 | 메뉴를 펼칠 때 새 항목과 닫기 버튼이 배치되지 않아 누를 수 없다(`SettingHoliday`에서 확인) |
| 나중에 나타나 높이가 커지는 스낵바를 자손으로 두는 영역 | 스낵바가 커진 뒤 다시 배치되지 않아 화면 밖에 놓인다(`SearchHome`에서 확인). 스낵바는 `Scaffold`의 `snackbarHost` 슬롯에 둔다 |

Robolectric 테스트에서는 `ViewCompat.dispatchApplyWindowInsets`를 `LocalView.current.rootView`에 보내 `WindowInsets`와 rulers를 함께 갱신한다. rulers의 inset은 `AndroidComposeView`의 부모가 받는다.

## 화면 본문은 맨 위로 돌아가기에 반응한다

**화면 본문의 세로 스크롤 컨테이너에는 `compose:core`의 `Modifier.systemScroll(state) { state.animateScrollToItem(0) }`를 붙인다.** iOS에서 상태 표시줄을 누르면 실행되고 다른 플랫폼에서는 아무 일도 하지 않는다. 대상과 돌아가는 자리는 [맨 위로 돌아가기 스펙](../../docs/spec/client/scroll-to-top.md)이 정한다.

- iOS는 스크롤 영역의 자리와 맨 위 여부를 보고 한 번에 하나를 골라 돌린다. 이 modifier는 붙은 노드의 자리와 `state`의 맨 위 여부를 iOS에 그대로 알린다. 그래서 `verticalScroll`을 쓰는 본문에서는 `verticalScroll`보다 앞에 붙여, 스크롤되는 내용이 아니라 보이는 영역의 자리를 알리게 한다.
- `DiaryRefreshableGrid`, `DiaryRefreshableStaggeredGrid`, `DiaryInputColumn`, `MemoList`는 안에서 붙이므로 이 컴포넌트를 쓰는 화면은 다시 붙이지 않는다.
- 본문 안이나 곁의 작은 스크롤 영역에는 붙이지 않는다. 다이얼로그와 Bottom Sheet 안에서는 붙여도 반응하지 않는다. iOS 구현이 화면 위에 창이 떠 있는 동안에는 실행하지 않기 때문이다.

## lazy 목록의 `key`와 `contentType`

**lazy 목록의 반복 항목(`items`, `itemsIndexed`)에는 항목의 안정적인 id로 `key`를 준다.** key는 Android에서 `Bundle`에 저장할 수 있는 타입이어야 하고, paging의 `itemKey { }`가 돌려주는 값도 그대로 key가 되므로 같은 제약을 받는다. `kotlin.uuid.Uuid`는 JVM에서 `java.io.Serializable`이라 `toString()`으로 바꾸지 않아도 저장되고, 문자열은 여러 값을 합쳐야 유일해질 때만 만든다(`CalendarDDay.itemKey()`의 `"$ddayId/$date"`). ([item keys](https://developer.android.com/develop/ui/compose/lists#item-keys))

**`contentType`은 한 목록에 반복 항목과 종류가 다른 항목(`item` 머리글·빈 상태, 다른 `items` 블록)이 섞일 때만 주고, 그때는 그 목록의 모든 항목에 준다.** 한 번만 놓이는 `item`에는 key 상수를 그대로, 반복 항목에는 `XXX_CONTENT_TYPE` 상수를 넘기고 paging 항목은 `itemContentType { }`으로 감싼다(`ChecklistDetailContent`, `FileHomeList`). 한 종류뿐인 목록에는 주지 않는다. ([content type](https://developer.android.com/develop/ui/compose/lists#content-type))

## state 수명은 `remember`·`retain`·`rememberSaveable`·ViewModel·`SavedStateHandle`로 고른다

**화면 상태가 어느 경계까지 남는지는 [화면 상태 유지 스펙](../../docs/spec/client/screen-state-retention.md)의 분류가 정하고, 코드는 그 분류와 소유자로 저장 수단을 고른다.** 사용자에게 수명을 묻지 않는다. 기준은 공식 문서의 [state lifespans](https://developer.android.com/develop/ui/compose/state-lifespans), [SavedStateHandle](https://developer.android.com/topic/libraries/architecture/viewmodel/viewmodel-savedstate#savedstate-stateflow), [Save UI state](https://developer.android.com/topic/libraries/architecture/saving-states)다.

| API | 재생성(구성 변경) | 종료 뒤 복원(프로세스 종료) | 담는 값 |
| --- | --- | --- | --- |
| `remember` | 버린다 | 버린다 | composition에 붙은 객체, 다시 만들어도 사용자가 잃는 것이 없는 값 |
| `retain` | 같은 인스턴스를 남긴다 | 버린다 | 직렬화하지 않는 큰 객체·캐시·관리 객체. `Activity`·`Context`·`Lifecycle`·`View`·ViewModel을 참조하지 않는다 |
| `rememberSaveable`·`rememberSerializable` | 같은 값으로 복원 | 복원 | 작은 값: 원시 타입, `String`, 그 `List`·`Set`·`Map`, 작은 `@Serializable` 타입 |
| ViewModel 메모리 | 남긴다 | 버린다 | 화면 상태, 불러온 내용, 진행 중인 처리, 크거나 복잡한 작업 상태 |
| `SavedStateHandle` | 남긴다 | 복원 | ViewModel이 소유한 작은 값. 불러온 내용은 넣지 않고 다시 불러올 id만 넣는다 |

| 스펙 분류 | 컴포저블이 소유 | ViewModel이 소유 |
| --- | --- | --- |
| 사용자 입력과 선택, 열린 다이얼로그와 선택 목록 | `rememberSaveable`. `@Serializable` 타입은 `rememberSerializable`(`rememberDialogState`, `rememberScreenNavBackStack`, `rememberLazyListState`) | `SavedStateHandle`([viewmodel.md](viewmodel.md)의 `프로세스 종료 뒤에도 남는 상태`) |
| 복잡한 작업 상태 | `retain` | ViewModel 메모리 |
| 불러온 내용, 진행 중인 처리 | 두지 않는다. ViewModel이 소유한다 | ViewModel 메모리(`stateIn`, `cachedIn`, `MutableStateFlow`) |
| 한 번만 보이는 알림 | 두지 않는다 | Effect([viewmodel.md](viewmodel.md)의 `노출하는 Flow`). state로 두지 않는다 |
| 진입할 때 한 번 하는 일 | `retain`(`RequestFocusEffect`, `RequestPermissionEffect`) | ViewModel 메모리 플래그 |
| 조작 중인 손짓과 보기 조정, composition에 붙은 표시 객체 | `remember`(`SnackbarHostState`, `FocusRequester`) | 두지 않는다 |

- **소유자는 그 상태를 쓰는 로직이 정한다.** 저장·검증·조회 조건처럼 UseCase 호출에 쓰는 값(비즈니스 로직)은 ViewModel이, 화면 표현에만 쓰는 값(UI 로직: 열린 다이얼로그, 탭, 스크롤, 지도 카메라)은 컴포저블이 소유한다. 같은 값을 양쪽에 두지 않는다.
- **저장 상태에는 작은 값만 둔다.** 저장 상태는 구성 변경 때 메인 스레드에서 직렬화되므로 큰 값이나 직렬화가 오래 걸리는 구조는 프레임을 떨어뜨린다. 저장하려면 여러 홀더를 엮는 Saver나 중첩 구조가 필요한 상태, 불러온 내용에서 파생되는 상태, 쓸수록 커지는 상태는 스펙에 `복잡한 작업 상태`로 적고 ViewModel 메모리나 `retain`에 둔다. 스펙이 정하지 않았는데 저장이 복잡해지면 스펙부터 `복잡한 작업 상태`로 고친다.
- **`retain`은 컴포저블이 소유한 UI 쪽 상태와 객체에만 쓴다.** 비즈니스 로직이 쓰는 상태와 화면 전체가 함께 쓰는 상태는 ViewModel에 둔다. ViewModel에 두지 않을 객체는 `retain`에도 두지 않는다. `remember`·`rememberSaveable`이 만든 값을 다시 `retain`하지 않는다.
- 플랫폼마다 다른 저장 수단을 두지 않는다. 위 API는 Android·iOS·JVM의 `commonMain`에서 같은 모양으로 쓰고, 경계가 일어나지 않는 플랫폼에서는 아무 일도 하지 않을 뿐이다.

- 홀더가 다른 saveable 홀더(`DialogState`, `TextFieldState`)를 품으면 그 홀더는 `rememberDialogState()`처럼 따로 저장하고, 상위 홀더의 Saver는 그 홀더를 인자로 받아 복원할 때 이미 복원된 인스턴스를 다시 연결한다(`WebDetailScaffoldState.saver(viewModeSheetState)`). 상위 홀더 안에서 `DialogState()`를 직접 만들면 Saver가 그 값을 저장하지 않아 회전하면 다이얼로그가 닫힌다.
- `retain`한 값은 `AppNavigation`의 `RetainedValuesStoreNavEntryDecorator`가 entry마다 따로 보관하고, entry가 백스택에서 빠지면 버린다.
- `retain`에는 수명을 따로 가진 ViewModel이나, 구성 변경으로 다시 만들어지는 `Context`·`Lifecycle`을 참조하는 객체를 두지 않는다. 다시 만들어진 뒤에도 이전 것을 붙잡는다.

## 자주 바뀌는 state의 파생 값

**자주 바뀌는 state(`TextFieldState.text`, 스크롤·드래그 오프셋, 애니메이션 진행값)를 드물게 바뀌는 값으로 줄여 composition에서 읽으면 `computedStateOf`로 감싸고, 계산에 캐시가 필요할 때만 `derivedStateOf`를 쓴다.** 둘 다 결과가 바뀔 때만 읽는 쪽을 무효화한다. `derivedStateOf`는 결과와 의존성 목록을 저장해 두고 입력이 바뀔 때만 다시 계산하는 대신 재계산마다 그 기록을 관리하는 비용을 치른다. `computedStateOf`는 아무것도 저장하지 않고 읽을 때마다 계산하며, 무효화를 판정할 때도 한 번 더 계산한다. ([Compose runtime 1.13.0 릴리스 노트](https://developer.android.com/jetpack/androidx/releases/compose-runtime), [best practices](https://developer.android.com/develop/ui/compose/performance/bestpractices))

| 고르는 것 | 계산이 이럴 때 | 예 |
| --- | --- | --- |
| 일반 getter | 입력이 자주 바뀌지 않거나, 결과가 입력만큼 자주 바뀌어 걸러 낼 것이 없다 | `backStack.lastOrNull()`, `list.size` |
| `computedStateOf` | 비교·`isNotEmpty`·작은 매핑처럼 값싸고, 읽는 state가 적고, 한 composition에서 몇 번만 읽힌다 | `text.isNotBlank()`, `checkedProgress > 0.5F`, `nowProvider()?.date == date` |
| `derivedStateOf` | 결과 객체의 identity에 기대거나, 큰 객체를 할당하거나, 여러 state를 읽거나, 한 composition에서 여러 번 읽히거나, 알고리즘이 무겁다 | QR 인코딩, URL·정규식 파싱, 폼 전체를 data class로 만들어 저장값과 비교하는 `isChanged`, 목록을 `filter`·`map`한 뒤 찾는 계산 |

- 읽히는 횟수의 경계는 한 composition에서 약 `10 / 계산이 읽는 state 수`번이다. 이보다 자주 읽히면 계산이 값싸도 `derivedStateOf`가 낫다. 목록 항목마다 같은 파생 값을 읽는 경우(`AppState.currentTopLevelNavigation`)가 그렇다.
- **상태 홀더가 그 값을 소유하면 홀더 안에서 `by computedStateOf`(또는 `by derivedStateOf`)로 선언한다**(`PlaceSearchDialogState.hasQuery`). 홀더가 한 번만 만들어지므로 따로 `remember`로 감싸지 않는다.
- 홀더 밖에서 만드는 지역 파생 값은 `remember(...) { computedStateOf { ... } }`로 감싼다. 두 함수 모두 `@StateFactoryMarker`라 `remember` 없이 만들면 lint가 막는다. `remember` key에는 람다가 캡처한 일반 값만 넣고, 람다 안에서 읽는 snapshot state 값은 넣지 않는다.
- `computedStateOf`의 계산은 읽기 전용이다. state에 쓰면 `IllegalStateException`이 나고, `neverEqualPolicy`를 넘기면 무효화를 걸러 내지 못해 오류로 본다.

## 시각 속성은 Style, 동작과 배치는 Modifier

**자체 컴포넌트의 한 노드에 시각 속성이 둘 이상 모이거나 시각 속성이 상태에 따라 달라지면 `Modifier.background`, `clip`, `padding`, `graphicsLayer`, `drawBehind`를 이어 붙이지 않고 `Modifier.styleable { }` 한 블록으로 선언한다.** 실험적 API이므로 파일 상단에 `@file:OptIn(ExperimentalFoundationStyleApi::class)`를 둔다.

- 이 버전에서 쓸 수 있는 속성과 되지 않는 것은 [Compose Styles API 조사](../../docs/reference/compose-styles.md)가 소유한다.
- 공식 문서는 속성 정의를 디자인 시스템 계층으로 옮기는 재설계가 진행 중이라 [Styles 가이드](https://developer.android.com/develop/ui/compose/styles/styles-vs-modifiers)의 본문을 내렸고, Compose 1.13에서도 실험적 API로 남는다(2026-11 확인).

Style로 옮기는 것은 모양, 배경, 테두리, 안쪽·바깥 여백, 투명도, 변형처럼 그 노드 자신의 보이는 속성이다. 다음은 Modifier로 남긴다.

| 남기는 것 | 이유 |
| --- | --- |
| `clickable`, `toggleable`, `semantics`, `testTag`, 제스처, 스크롤 | 동작과 의미는 Style이 표현하지 않는다 |
| `weight`, `align`, `animateItem`, `animatePlacement`, custom `Layout` | 부모 배치 규칙과 배치 전환은 Style 속성이 아니다 |
| 속성이 하나뿐인 노드의 `clip`, `padding` | Modifier 한 줄이 Style 블록보다 짧다 |
| `clickable` 앞의 `clip`과 뒤의 `padding` | Style의 `contentPadding`은 뒤에 붙는 Modifier보다 바깥에 적용되어 클릭 영역에서 여백이 빠진다 |
| `size`, `width`, `height`, `fillMaxWidth`, `fillMaxHeight` 같은 크기 | 이 버전의 Style은 크기를 intrinsic 측정에 보고하지 않아 형제가 좁게 측정된다. 다시 볼 조건은 [tech-debt](../../docs/tech-debt/compose-style-size-intrinsic.md)가 소유한다 |
| Material 3 컴포넌트의 `colors`, `shape`, `border` 파라미터 | 이 버전의 Material 3는 `style` 파라미터를 받지 않는다 |
| `Modifier.shadow(elevation)` | Style의 `dropShadow`는 elevation 그림자와 모양이 다르다 |

**글자색과 글자 스타일은 Style로 내려보내지 않는다.** `LocalContentColor`, `LocalTextStyle`, `Text`의 파라미터로 다룬다.

**`DiaryTheme.colorScheme`처럼 `@Composable` getter로만 읽는 값은 composition에서 지역 변수로 읽어 블록에 캡처한다.** 반대로 state 홀더의 값은 블록 밖에서 읽어 넘기지 않고 블록 안에서 읽는다.

**상태에 따라 달라지는 시각 속성은 상태 블록으로 선언한다.** 활성 여부는 `rememberUpdatedStyleState(interactionSource) { it.isEnabled = enabled }`로 넘기고 `disabled { }` 안에 비활성 표현을 둔다. 누름·호버·초점 표현이 필요하면 같은 `InteractionSource`를 `clickable`과 `rememberUpdatedStyleState`에 함께 넘긴다. 상태 사이의 전환은 디자인 문서가 정한 경우에만 `animate { }`로 감싼다.

**[공통 스타일](../../docs/design/styles.md)이 이름 붙인 묶음은 `compose:theme`의 `DiaryStyles`에 같은 이름의 `Style` 값으로 두고, 호출부는 숫자를 다시 적지 않고 `DiaryTheme.styles`로 그 값을 쓴다.** 묶음이 [공통 여백과 간격](../../docs/design/dimens.md)의 값을 쓰면 `DiaryDimens`에 같은 이름의 값을 두고 `Style { }` 안에서 `LocalDiaryDimens.currentValue`로 읽는다. 여러 상태 블록 안에서 되풀이되는 묶음(`흐림`)은 `StyleScope` 확장 함수로 둔다. 예외로, 묶음이 `Shape`나 `Color` 하나라 `Style` 값으로 담을 수 없으면 `DiaryStyles`에 두지 않고 그 묶음을 쓰는 컴포넌트 모듈의 `XxxDefaults`에 두며 `컴포넌트 디자인 값은 XxxDefaults`를 따른다. `선택 배경`은 `CalendarDefaults.selectBackgroundColor()`와 `SELECT_BACKGROUND_ALPHA`, `캘린더 아이템 모양`은 `CalendarDefaults.itemShape`가 그 예다. 코드가 두 곳 이상에서 같은 시각 속성을 반복하게 되면 코드에 상수를 늘리지 않고 `design-wave`로 문서에 이름을 붙인 뒤 여기로 옮긴다.

**컴포넌트에 `style: Style` 파라미터는 다른 모양을 요구하는 두 번째 호출자가 생길 때 연다.** 기본값은 `Style`로 두고, 컴포넌트 안에서 `Modifier.styleable(styleState, 기본 Style, style)`처럼 기본 Style 뒤에 붙여 호출자가 속성 단위로 덮어쓰게 한다.

```kotlin
@file:OptIn(ExperimentalFoundationStyleApi::class)

Text(
    text = text,
    modifier =
        modifier
            .styleable {
                shape(RoundedCornerShape(4.dp))
                clip()
                background(color)
                contentPadding(1.dp)
            }.basicMarquee(iterations = Int.MAX_VALUE),
)

val styleState = rememberUpdatedStyleState(interactionSource = null) { it.isEnabled = isEnabled }

DiaryFlexBox(
    modifier = modifier.styleable(styleState) { disabled { dimmed() } },
)

Row(
    modifier =
        modifier
            .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
            .styleable(style = DiaryTheme.styles.bottomSheetRow),
)
```

## 컴포넌트 디자인 값은 XxxDefaults

**디자인 문서에 자기 절이 있는 컴포넌트는 그 절이 정한 크기, 간격, 모양, 불투명도, 줄 수 같은 값을 `XxxDefaults` 객체 하나에 모은다(`CalendarBarTextDefaults`).** 이름은 컴포넌트 이름에 `Defaults`를 붙이고, 프로퍼티 이름은 디자인 문서의 표현과 맞춘다. 파일마다 `private val`로 흩어 두지 않는다.

- 여러 모듈이 쓰는 `compose:*` 컴포넌트는 `public object`, 한 모듈 안에서만 쓰는 컴포넌트는 `internal object`로 두고, 컴포넌트와 같은 패키지의 `XxxDefaults.kt`에 둔다.
- `Dp`, `TextUnit`, `Shape`처럼 객체인 값은 PascalCase 프로퍼티(`CornerSize`)로, `Int`, `Float`인 값은 `const val`과 SCREAMING_SNAKE_CASE(`MAX_HEIGHT_IN_LINES`)로 둔다.
- 컴포지션에서만 얻을 수 있는 값(`MaterialShapes`의 `toShape()`, 테마 색)은 `@Composable` getter로 둔다. 속성이 둘 이상 모인 컴포넌트 전용 묶음은 `Style` 값으로 둘 수 있다.
- [공통 여백과 간격](../../docs/design/dimens.md)과 [공통 스타일](../../docs/design/styles.md)이 이름 붙인 값과 뜻이 같으면 Defaults에 숫자를 다시 두지 않고 `DiaryTheme.dimens`, `DiaryTheme.styles`를 그대로 쓴다.
- 디자인 문서에 없는 값을 Defaults에 먼저 넣지 않는다. `design-wave`로 그 컴포넌트 절에 적은 뒤 옮긴다.
- 테스트는 Defaults를 기대값으로 쓰지 않고 디자인 문서의 숫자를 그대로 적는다.
- Preview의 예시 크기와 벡터 아이콘 경로의 숫자는 대상이 아니다.

## 클릭 동작의 접근성 이름

컴포넌트가 이미 가진 클릭 동작에 접근성 이름만 붙일 때는 `Modifier.semantics { onClick(label = ..., action = null) }`로 `action`을 비워 둔다. `action`을 넘기면 컴포넌트의 클릭 동작을 덮어쓴다.

## 아이콘은 Material Symbols Rounded를 Kotlin `ImageVector`로 옮긴다

**아이콘은 [Google Fonts의 Material Symbols](https://fonts.google.com/icons)에서 `Rounded` 스타일로 내려받은 Android XML을 `compose:icon`의 `DiaryIcons.<PascalCase 이름>` Kotlin 파일로 옮겨 두고, `compose:icon`의 아이콘 컴포저블이 감싼다(`ArrowBack.kt`와 `NavigateUpIcon`이 기준 구현이다).** `compose:icon`은 Preview에 쓰는 `compose:theme`에만 의존하고 `compose:core`에는 의존하지 않는다. 컴포넌트를 고칠 때 아이콘을 다시 컴파일하지 않게 하기 위해서다. Material Icons 라이브러리(`material-icons-core`, `material-icons-extended`)는 [더 이상 유지되지 않아](https://developer.android.com/develop/ui/compose/graphics/images/material) `projectGuard`가 의존을 막는다([gradle.md](gradle.md)의 `모듈 의존 규칙`). `composeResources/drawable`에 두지 않는다. 리소스는 실행 중에 XML을 읽어 파싱하고, 웹에서는 비동기로 읽혀 첫 프레임에 아이콘이 빌 수 있다.

- 스타일은 `Rounded`, 나머지 축은 기본값(Weight 400, Grade 0, Optical size 24)으로 둔 XML을 받는다. 파일과 프로퍼티 이름은 옛 Material Icons 이름(`clear`, `place`, `error_outline`)이 아니라 Material Symbols의 현재 이름(`close`, `location_on`, `error`)을 PascalCase로 쓴다(`location_on` → `DiaryIcons.LocationOn`, `LocationOn.kt`).
- Fill 축은 기본값 0으로 둔다. 선택·활성 상태를 채운 모양으로 구분하는 짝의 채운 쪽(즐겨찾기 별)과 채운 도형 자체가 뜻인 아이콘(swipe 자리표시 원)만 Fill 1을 쓰고, 이름 끝에 `Fill`을 붙인다(`Star`와 `StarFill`).
- XML의 `width`·`height`·`viewport*`·`autoMirrored`는 `ImageVector.Builder` 인자로, `pathData`는 `path { moveTo(...) }` DSL 호출로 옮긴다. 실행 중에 문자열을 파싱하지 않도록 `addPathNodes`나 `PathParser`를 쓰지 않는다. `fillColor`는 `Icon`이 tint로 덮어쓰므로 `SolidColor(Color.Black)`로 둔다. XML은 옮긴 뒤 저장소에 남기지 않는다.
- 벡터는 처음 읽을 때 한 번만 만들도록 `by lazy`로 선언한다.
- 화면과 컴포넌트는 `compose:icon`의 `XxxIcon` 컴포저블을 쓴다. `DiaryIcons`의 아이콘은 기본으로 `internal`로 두어 `compose:icon` 안에서만 쓰인다. 다른 모듈이 벡터 자체를 넘겨야 할 때만(예: iOS `UITab`이 `UIImage`를 요구하는 탭 아이콘, 상단 바 액션과 떠 있는 버튼 메뉴 항목처럼 iOS가 SwiftUI로 그리려고 `ImageVector`를 받는 컴포넌트에 화면이 넘기는 아이콘) 그 프로퍼티를 `public`으로 둔다. 아이콘 컴포저블은 쓰는 화면이나 컴포넌트가 생길 때 만들고, 벡터로만 넘겨지는 아이콘에는 두지 않는다. 마지막 사용처가 사라진 아이콘 컴포저블은 같은 작업에서 지우고, 벡터는 다른 사용처가 있으면 남긴다. 컴포저블 이름은 화면이 부르는 뜻으로 짓고, 심벌과 뜻이 같으면 심벌 이름을 그대로 쓴다(`SearchIcon`), 다르면 뜻을 쓴다(`arrow_back`을 감싸는 `NavigateUpIcon`).
- Google, Apple처럼 브랜드 가이드가 모양과 색을 정하는 로고는 Material Symbols가 아니므로 각 `XxxIcon` 파일 안에서 `ImageVector.Builder`로 직접 그린다.

## 수정 가능 판단은 다듬은 값으로 비교한다

상세·설정 화면이 입력이 저장된 값과 다른지 판단할 때는 입력과 저장된 값을 모두 `:core:model`의 `trimmed()`로 다듬어 비교한다(`state.detail.trimmed() != content.detail.trimmed()`). UseCase가 기록할 때 다듬으므로, 다듬지 않고 비교하면 앞뒤 공백만 더한 입력에 바뀌지 않는 수정 동작을 계속 제공한다. 입력 칸의 글자와 임시 저장한 입력은 다듬지 않고 사용자가 적은 그대로 둔다. 기록할 때의 다듬기는 [domain.md](domain.md)의 `사용자가 적은 글자의 다듬기`를 따른다.
