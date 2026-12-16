package io.github.taetae98coding.diary.feature.search.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retainRetainedValuesStoreRegistry
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.compose.dday.DDayListEffect
import io.github.taetae98coding.diary.compose.place.PlaceListEffect
import io.github.taetae98coding.diary.compose.routine.RoutineListEffect
import io.github.taetae98coding.diary.compose.tag.list.TagListEffect
import io.github.taetae98coding.diary.compose.testing.viewmodel.TestViewModelFactory
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.web.WebListEffect
import io.github.taetae98coding.diary.core.model.dday.DDay
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.model.routine.RoutineSummary
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.feature.search.api.SearchHomeType
import io.github.taetae98coding.diary.feature.search.ui.home.SearchHomeResultUiState
import io.github.taetae98coding.diary.feature.search.ui.home.dday.SearchHomeDDayViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.memo.SearchHomeMemoEffect
import io.github.taetae98coding.diary.feature.search.ui.home.memo.SearchHomeMemoViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.place.SearchHomePlaceViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.routine.SearchHomeRoutineViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.tag.SearchHomeTagViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.web.SearchHomeWebViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlin.uuid.Uuid

// 대역 ViewModel은 이 흐름들을 붙잡으므로, 조회 결과는 이 흐름의 값으로 테스트마다 바꾼다.
private val memoPagingDataFlow = MutableStateFlow(pagingDataOf<Memo>(emptyList()))
private val tagPagingDataFlow = MutableStateFlow(pagingDataOf<Tag>(emptyList()))
private val placePagingDataFlow = MutableStateFlow(pagingDataOf<Place>(emptyList()))
private val webPagingDataFlow = MutableStateFlow(pagingDataOf<Web>(emptyList()))
private val ddayPagingDataFlow = MutableStateFlow(pagingDataOf<DDay>(emptyList()))
private val routinePagingDataFlow = MutableStateFlow(pagingDataOf<RoutineSummary>(emptyList()))

// 검색어 반영 시점은 ViewModel 테스트가 검증하므로, 화면 테스트에서는 입력한 질의가 곧바로 반영된 것으로 다룬다.
// 반영을 기다리는 상태를 확인하는 테스트만 반영을 멈춘다.
private const val SEARCH_HOME_ENTRY_KEY = "SearchHome"

private val appliedQueryFlow = MutableStateFlow("")
private var isQueryApplied = true

// 화면은 uiState만 읽으므로, 고른 정렬과 반영된 질의를 합친 값을 바로 갱신되는 StateFlow로 만든다.
private fun fakeUiState(sortFlow: StateFlow<ListSort>): StateFlow<SearchHomeResultUiState> =
    combine(sortFlow, appliedQueryFlow) { sort, appliedQuery -> SearchHomeResultUiState(sort = sort, appliedQuery = appliedQuery) }
        .stateIn(CoroutineScope(Dispatchers.Unconfined), SharingStarted.Eagerly, SearchHomeResultUiState())

private var memoEffectChannel = Channel<SearchHomeMemoEffect>(Channel.BUFFERED)
private var tagEffectChannel = Channel<TagListEffect>(Channel.BUFFERED)
private var placeEffectChannel = Channel<PlaceListEffect>(Channel.BUFFERED)
private var webEffectChannel = Channel<WebListEffect>(Channel.BUFFERED)
private var ddayEffectChannel = Channel<DDayListEffect>(Channel.BUFFERED)
private var routineEffectChannel = Channel<RoutineListEffect>(Channel.BUFFERED)

internal var searchMemoViewModelRef: SearchHomeMemoViewModel? = null
    private set
internal var searchTagViewModelRef: SearchHomeTagViewModel? = null
    private set
internal var searchPlaceViewModelRef: SearchHomePlaceViewModel? = null
    private set
internal var searchWebViewModelRef: SearchHomeWebViewModel? = null
    private set
internal var searchDDayViewModelRef: SearchHomeDDayViewModel? = null
    private set
internal var searchRoutineViewModelRef: SearchHomeRoutineViewModel? = null
    private set

private val searchHomeViewModelFactory: MetroViewModelFactory =
    TestViewModelFactory(
        viewModelProviders =
            mapOf(
                SearchHomeMemoViewModel::class to {
                    mockk<SearchHomeMemoViewModel>(relaxed = true).apply {
                        every { pagingData } returns memoPagingDataFlow
                        val sortFlow = MutableStateFlow(ListSort.TITLE)
                        every { uiState } returns fakeUiState(sortFlow)
                        every { select(sort = any()) } answers { sortFlow.value = firstArg() }
                        every { updateQuery(any()) } answers { if (isQueryApplied) appliedQueryFlow.value = firstArg() }
                        every { effect } returns memoEffectChannel.receiveAsFlow()
                        every { finish(id = any()) } answers { memoEffectChannel.trySend(SearchHomeMemoEffect.Finished(id = firstArg())) }
                        every { restart(id = any()) } answers { memoEffectChannel.trySend(SearchHomeMemoEffect.Restarted(id = firstArg())) }
                        every { delete(id = any()) } answers { memoEffectChannel.trySend(SearchHomeMemoEffect.Deleted(id = firstArg())) }
                        searchMemoViewModelRef = this
                    }
                },
                SearchHomeTagViewModel::class to {
                    mockk<SearchHomeTagViewModel>(relaxed = true).apply {
                        every { pagingData } returns tagPagingDataFlow
                        val sortFlow = MutableStateFlow(ListSort.TITLE)
                        every { uiState } returns fakeUiState(sortFlow)
                        every { select(sort = any()) } answers { sortFlow.value = firstArg() }
                        every { updateQuery(any()) } answers { if (isQueryApplied) appliedQueryFlow.value = firstArg() }
                        every { effect } returns tagEffectChannel.receiveAsFlow()
                        every { finish(id = any()) } answers { tagEffectChannel.trySend(TagListEffect.Finished(id = firstArg())) }
                        every { restart(id = any()) } answers { tagEffectChannel.trySend(TagListEffect.Restarted(id = firstArg())) }
                        every { delete(id = any()) } answers { tagEffectChannel.trySend(TagListEffect.Deleted(id = firstArg())) }
                        searchTagViewModelRef = this
                    }
                },
                SearchHomePlaceViewModel::class to {
                    mockk<SearchHomePlaceViewModel>(relaxed = true).apply {
                        every { pagingData } returns placePagingDataFlow
                        val sortFlow = MutableStateFlow(ListSort.TITLE)
                        every { uiState } returns fakeUiState(sortFlow)
                        every { select(sort = any()) } answers { sortFlow.value = firstArg() }
                        every { updateQuery(any()) } answers { if (isQueryApplied) appliedQueryFlow.value = firstArg() }
                        every { effect } returns placeEffectChannel.receiveAsFlow()
                        every { delete(id = any()) } answers { placeEffectChannel.trySend(PlaceListEffect.Deleted(id = firstArg())) }
                        searchPlaceViewModelRef = this
                    }
                },
                SearchHomeWebViewModel::class to {
                    mockk<SearchHomeWebViewModel>(relaxed = true).apply {
                        every { pagingData } returns webPagingDataFlow
                        val sortFlow = MutableStateFlow(ListSort.TITLE)
                        every { uiState } returns fakeUiState(sortFlow)
                        every { select(sort = any()) } answers { sortFlow.value = firstArg() }
                        every { updateQuery(any()) } answers { if (isQueryApplied) appliedQueryFlow.value = firstArg() }
                        every { effect } returns webEffectChannel.receiveAsFlow()
                        every { delete(id = any()) } answers { webEffectChannel.trySend(WebListEffect.Deleted(id = firstArg())) }
                        searchWebViewModelRef = this
                    }
                },
                SearchHomeDDayViewModel::class to {
                    mockk<SearchHomeDDayViewModel>(relaxed = true).apply {
                        every { pagingData } returns ddayPagingDataFlow
                        val sortFlow = MutableStateFlow(ListSort.TITLE)
                        every { uiState } returns fakeUiState(sortFlow)
                        every { select(sort = any()) } answers { sortFlow.value = firstArg() }
                        every { updateQuery(any()) } answers { if (isQueryApplied) appliedQueryFlow.value = firstArg() }
                        every { effect } returns ddayEffectChannel.receiveAsFlow()
                        every { delete(id = any()) } answers { ddayEffectChannel.trySend(DDayListEffect.Deleted(id = firstArg())) }
                        searchDDayViewModelRef = this
                    }
                },
                SearchHomeRoutineViewModel::class to {
                    mockk<SearchHomeRoutineViewModel>(relaxed = true).apply {
                        every { pagingData } returns routinePagingDataFlow
                        every { uiState } returns fakeUiState(MutableStateFlow(ListSort.TITLE))
                        every { updateQuery(any()) } answers { if (isQueryApplied) appliedQueryFlow.value = firstArg() }
                        every { effect } returns routineEffectChannel.receiveAsFlow()
                        every { finish(id = any()) } answers { routineEffectChannel.trySend(RoutineListEffect.Finished(id = firstArg())) }
                        every { restart(id = any()) } answers { routineEffectChannel.trySend(RoutineListEffect.Restarted(id = firstArg())) }
                        every { delete(id = any()) } answers { routineEffectChannel.trySend(RoutineListEffect.Deleted(id = firstArg())) }
                        searchRoutineViewModelRef = this
                    }
                },
            ),
    )

// 유형별 ViewModel은 LocalMetroViewModelFactory로 얻으므로, 조회 결과는 ViewModel을 대신 넣어 정한다.
internal fun ComposeContentTestRule.setSearchHomeScreen(
    isQueryAppliedImmediately: Boolean = true,
    memoList: List<Memo> = emptyList(),
    tagList: List<Tag> = emptyList(),
    placeList: List<Place> = emptyList(),
    webList: List<Web> = emptyList(),
    ddayList: List<DDay> = emptyList(),
    routineList: List<RoutineSummary> = emptyList(),
    initialType: SearchHomeType = SearchHomeType.MEMO,
    initialTypeProvider: () -> SearchHomeType = { initialType },
    entryKeyProvider: () -> Int = { 0 },
    navigateUp: () -> Unit = {},
    navigateToMemoDetail: (Uuid) -> Unit = {},
    navigateToTagDetail: (Uuid) -> Unit = {},
    navigateToPlaceDetail: (Uuid) -> Unit = {},
    navigateToWebDetail: (Uuid) -> Unit = {},
    navigateToDDayDetail: (Uuid) -> Unit = {},
    navigateToRoutineDetail: (Uuid) -> Unit = {},
    isShownProvider: () -> Boolean = { true },
    lifecycleOwner: LifecycleOwner? = null,
    restorationTester: StateRestorationTester? = null,
    viewModelStoreOwner: ViewModelStoreOwner? = null,
) {
    resetSearchHomeViewModelFake(
        isQueryAppliedImmediately = isQueryAppliedImmediately,
        memoList = memoList,
        tagList = tagList,
        placeList = placeList,
        webList = webList,
        ddayList = ddayList,
        routineList = routineList,
    )

    // 메모리 정리 뒤 복원을 흉내 낼 때는 복원 테스트 도구로 화면을 띄운다. 복원하면 화면 상태만 되살아나고 유형별 ViewModel은 새로 만들어진다.
    // 화면 재생성처럼 ViewModel이 남는 경계는 ViewModel 저장소를 복원 범위 밖에서 넘겨 흉내 낸다.
    val setScreenContent: (@Composable () -> Unit) -> Unit =
        if (restorationTester != null) {
            { content -> restorationTester.setContent(content) }
        } else {
            { content -> setContent(content) }
        }
    setScreenContent {
        // 진입 키가 바뀌면 저장 상태와 ViewModel을 남기지 않고 화면을 새로 구성해, 화면을 떠났다가 다시 들어오거나 앱을 다시 실행한 것을 흉내 낸다.
        key(entryKeyProvider()) {
            val screenViewModelStoreOwner = viewModelStoreOwner ?: rememberSearchHomeTestViewModelStoreOwner()

            CompositionLocalProvider(
                LocalViewModelStoreOwner provides screenViewModelStoreOwner,
                LocalLifecycleOwner provides (lifecycleOwner ?: LocalLifecycleOwner.current),
                LocalMetroViewModelFactory provides searchHomeViewModelFactory,
            ) {
                DiaryTheme {
                    // 내비게이션이 뒤에 쌓인 화면을 컴포지션에서 내리고 저장 상태와 유지 값만 보관하는 것을 그대로 따른다.
                    val saveableStateHolder = rememberSaveableStateHolder()
                    val retainedValuesStoreRegistry = retainRetainedValuesStoreRegistry()

                    if (isShownProvider()) {
                        retainedValuesStoreRegistry.LocalRetainedValuesStoreProvider(SEARCH_HOME_ENTRY_KEY) {
                            saveableStateHolder.SaveableStateProvider(key = SEARCH_HOME_ENTRY_KEY) {
                                SearchHomeScreen(
                                    navigateUp = navigateUp,
                                    navigateToMemoDetail = navigateToMemoDetail,
                                    navigateToTagDetail = navigateToTagDetail,
                                    navigateToPlaceDetail = navigateToPlaceDetail,
                                    navigateToWebDetail = navigateToWebDetail,
                                    navigateToDDayDetail = navigateToDDayDetail,
                                    navigateToRoutineDetail = navigateToRoutineDetail,
                                    initialType = initialTypeProvider(),
                                    memoViewModel = metroViewModel(),
                                    tagViewModel = metroViewModel(),
                                    placeViewModel = metroViewModel(),
                                    webViewModel = metroViewModel(),
                                    ddayViewModel = metroViewModel(),
                                    routineViewModel = metroViewModel(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    waitForIdle()
}

// 결과에 반영된 질의를 비워, 이후의 반영이 어디에서 일어났는지 구분한다.
internal fun clearAppliedSearchQuery() {
    appliedQueryFlow.value = ""
}

// 사용자가 입력을 이어 가는 동안처럼 입력한 질의가 아직 결과에 반영되지 않은 상태를 만든다.
internal fun setSearchQueryApplied(isApplied: Boolean) {
    isQueryApplied = isApplied
}

internal fun ComposeContentTestRule.selectSearchHomeTab(label: String) {
    onNodeWithText(label).performClick()
    waitForIdle()
}

internal fun updateSearchMemoResult(memoList: List<Memo>) {
    memoPagingDataFlow.value = pagingDataOf(memoList)
}

internal fun updateSearchTagResult(tagList: List<Tag>) {
    tagPagingDataFlow.value = pagingDataOf(tagList)
}

internal fun updateSearchDDayResult(ddayList: List<DDay>) {
    ddayPagingDataFlow.value = pagingDataOf(ddayList)
}

internal fun updateSearchRoutineResult(routineList: List<RoutineSummary>) {
    routinePagingDataFlow.value = pagingDataOf(routineList)
}

internal fun sendSearchMemoEffect(effect: SearchHomeMemoEffect) {
    memoEffectChannel.trySend(effect).getOrThrow()
}

private fun resetSearchHomeViewModelFake(
    isQueryAppliedImmediately: Boolean,
    memoList: List<Memo>,
    tagList: List<Tag>,
    placeList: List<Place>,
    webList: List<Web>,
    ddayList: List<DDay>,
    routineList: List<RoutineSummary>,
) {
    appliedQueryFlow.value = ""
    isQueryApplied = isQueryAppliedImmediately
    memoPagingDataFlow.value = pagingDataOf(memoList)
    tagPagingDataFlow.value = pagingDataOf(tagList)
    placePagingDataFlow.value = pagingDataOf(placeList)
    webPagingDataFlow.value = pagingDataOf(webList)
    ddayPagingDataFlow.value = pagingDataOf(ddayList)
    routinePagingDataFlow.value = pagingDataOf(routineList)
    memoEffectChannel = Channel(Channel.BUFFERED)
    tagEffectChannel = Channel(Channel.BUFFERED)
    placeEffectChannel = Channel(Channel.BUFFERED)
    webEffectChannel = Channel(Channel.BUFFERED)
    ddayEffectChannel = Channel(Channel.BUFFERED)
    routineEffectChannel = Channel(Channel.BUFFERED)
    searchMemoViewModelRef = null
    searchTagViewModelRef = null
    searchPlaceViewModelRef = null
    searchWebViewModelRef = null
    searchDDayViewModelRef = null
    searchRoutineViewModelRef = null
}

@Composable
internal fun rememberSearchHomeTestViewModelStoreOwner(): ViewModelStoreOwner = remember { searchHomeTestViewModelStoreOwner() }

internal fun searchHomeTestViewModelStoreOwner(): ViewModelStoreOwner =
    object : ViewModelStoreOwner {
        override val viewModelStore: ViewModelStore = ViewModelStore()
    }
