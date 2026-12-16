@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.web.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.navigation3.ui.NavDisplay
import androidx.paging.PagingData
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import io.github.taetae98coding.diary.compose.core.scene.LocalListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.rememberDiaryListDetailSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.testing.refreshableList
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.testing.viewmodel.TestViewModelFactory
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.web.WEB_CARD_TEST_TAG
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoDetailNavKey
import io.github.taetae98coding.diary.feature.search.api.SearchHomeNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey
import io.github.taetae98coding.diary.feature.web.api.WebDetailNavKey
import io.github.taetae98coding.diary.feature.web.api.WebHomeNavKey
import io.github.taetae98coding.diary.feature.web.api.WebMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.web.ui.add.WebAddUiState
import io.github.taetae98coding.diary.feature.web.ui.add.WebAddViewModel
import io.github.taetae98coding.diary.feature.web.ui.add.detailTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_MEMO_ADD_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.WebDetailViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.memo.WebDetailMemoViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.memoScreenPageViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.memoScreenWebViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebDetailPageViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.selectWebDetailTab
import io.github.taetae98coding.diary.feature.web.ui.detail.testContentSharerFactory
import io.github.taetae98coding.diary.feature.web.ui.detail.testContentUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.testWebViewContent
import io.github.taetae98coding.diary.feature.web.ui.detail.webMemo
import io.github.taetae98coding.diary.feature.web.ui.detail.webMemoPagingData
import io.github.taetae98coding.diary.feature.web.ui.home.WebHomeViewModel
import io.github.taetae98coding.diary.feature.web.ui.home.testWeb
import io.github.taetae98coding.diary.feature.web.ui.home.webPagingDataOf
import io.github.taetae98coding.diary.feature.web.ui.memo.finished.WebMemoFinishedListViewModel
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

// 웹 목록과 그 목록에서 이어 가는 화면 사이의 전환을 제품 entry로 구성한 NavDisplay 위에서 검증한다.
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class WebNavDisplayTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val backStack = NavBackStack<ScreenNavKey>(WebNavDisplayMoreNavKey, WebHomeNavKey)
    private var homeWebList: List<Web> = emptyList()
    private var memoTitleByWebId: Map<Uuid, String> = emptyMap()
    private var launchCount by mutableIntStateOf(0)

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-b04cba88-7973-42e2-87c7-f46ff6166ae8 웹 추가로 이동한 뒤 뒤로가도 보던 목록 위치를 유지한다`() {
        assertPositionRetained { composeRule.onNodeWithContentDescription(DEFAULT_ADD_WEB_DESCRIPTION).performClick() }
    }

    @Test
    fun `TC-b04cba88-7973-42e2-87c7-f46ff6166ae8 웹 상세로 이동한 뒤 뒤로가도 보던 목록 위치를 유지한다`() {
        assertPositionRetained { webList -> composeRule.onNode(webCard(webList[POSITION_SCROLL_INDEX])).performClick() }
    }

    @Test
    fun `TC-b04cba88-7973-42e2-87c7-f46ff6166ae8 검색으로 이동한 뒤 뒤로가도 보던 목록 위치를 유지한다`() {
        assertPositionRetained { composeRule.onNodeWithContentDescription(DEFAULT_SEARCH_DESCRIPTION).performClick() }
    }

    @Test
    fun `TC-acd256e8-179e-468c-8575-e46609d638f6 더보기로 나갔다 다시 진입하면 목록의 맨 위부터 보여 준다`() {
        val webList = positionWebList()
        setWebNavDisplay(webList = webList)
        scrollToPositionWeb(webList)

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MORE_CONTENT).assertIsDisplayed()
        composeRule.runOnIdle { backStack.add(WebHomeNavKey) }
        composeRule.waitForIdle()

        composeRule.onNode(webCard(webList.first())).assertIsDisplayed()
        composeRule.onNode(webCard(webList[POSITION_SCROLL_INDEX])).assertDoesNotExist()
    }

    @Test
    fun `TC-acd256e8-179e-468c-8575-e46609d638f6 앱을 다시 실행해 진입하면 목록의 맨 위부터 보여 준다`() {
        val webList = positionWebList()
        setWebNavDisplay(webList = webList)
        scrollToPositionWeb(webList)

        composeRule.runOnIdle { launchCount += 1 }
        waitUntilWebIsDisplayed(webList.first())

        composeRule.onNode(webCard(webList.first())).assertIsDisplayed()
        composeRule.onNode(webCard(webList[POSITION_SCROLL_INDEX])).assertDoesNotExist()
    }

    @Test
    fun `TC-90d8f866-86e9-4286-9a54-885e416c1536 WebHome이 단독으로 표시된 상태에서 뒤로가면 더보기로 돌아간다`() {
        setWebNavDisplay(webList = listOf(listedWeb()))

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(WebNavDisplayMoreNavKey)
        composeRule.onNodeWithText(MORE_CONTENT).assertIsDisplayed()
    }

    @Test
    fun `TC-2abd8f05-8da5-456b-9ca0-ded1534afe50 상세 대상이 다른 웹 항목으로 바뀌면 메모 탭 목록이 새 웹 항목의 메모로 바뀐다`() {
        val firstWeb = listedWeb()
        val secondWeb = listedWeb()
        memoTitleByWebId = mapOf(firstWeb.id to FIRST_WEB_MEMO_TITLE, secondWeb.id to SECOND_WEB_MEMO_TITLE)
        setWebNavDisplay(webList = listOf(firstWeb, secondWeb))
        composeRule.onNode(webCard(firstWeb)).performClick()
        composeRule.waitForIdle()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilTextIsDisplayed(FIRST_WEB_MEMO_TITLE)
        composeRule.onNodeWithText(SECOND_WEB_MEMO_TITLE).assertDoesNotExist()

        pressBack()
        composeRule.onNode(webCard(secondWeb)).performClick()
        composeRule.waitForIdle()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilTextIsDisplayed(SECOND_WEB_MEMO_TITLE)

        backStack.last() shouldBe WebDetailNavKey(id = secondWeb.id)
        composeRule.onNodeWithText(SECOND_WEB_MEMO_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(FIRST_WEB_MEMO_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-5283efb5-0ff0-4ba9-a0b1-c1b06aaaabb8 WebHome의 웹 목록에서 고른 웹 항목의 상세에서 메모 탭을 제공한다`() {
        val web = listedWeb()
        setWebNavDisplay(webList = listOf(web))

        composeRule.onNode(webCard(web)).performClick()
        composeRule.waitForIdle()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        backStack.toList() shouldBe listOf(WebNavDisplayMoreNavKey, WebHomeNavKey, WebDetailNavKey(id = web.id))
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-aa1f5c69-c5c9-40e2-a99e-5bc2c4a7a720 메모 탭에서 연 완료된 메모 목록에서 뒤로가면 메모 탭이 선택된 같은 웹 항목의 상세로 돌아온다`() {
        val web = openMemoTabOfListedWeb()

        composeRule.onNodeWithText(DEFAULT_FINISHED_LIST_LABEL).performClick()
        composeRule.waitForIdle()
        backStack.last() shouldBe WebMemoFinishedListNavKey(webId = web.id)
        composeRule.onNodeWithText(DEFAULT_FINISHED_LIST_SUBTITLE).assertIsDisplayed()
        pressBack()

        backStack.toList() shouldBe listOf(WebNavDisplayMoreNavKey, WebHomeNavKey, WebDetailNavKey(id = web.id))
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-aa1f5c69-c5c9-40e2-a99e-5bc2c4a7a720 메모 탭에서 연 메모 추가에서 뒤로가면 메모 탭이 선택된 같은 웹 항목의 상세로 돌아온다`() {
        val web = openMemoTabOfListedWeb()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertIsDisplayed()
        pressBack()

        backStack.toList() shouldBe listOf(WebNavDisplayMoreNavKey, WebHomeNavKey, WebDetailNavKey(id = web.id))
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-aa1f5c69-c5c9-40e2-a99e-5bc2c4a7a720 메모 탭에서 연 메모 상세에서 뒤로가면 메모 탭이 선택된 같은 웹 항목의 상세로 돌아온다`() {
        val web = openMemoTabOfListedWeb()

        composeRule.runOnIdle { backStack.add(MemoDetailNavKey(id = Arb.kotlinUuid().next())) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertIsDisplayed()
        pressBack()

        backStack.toList() shouldBe listOf(WebNavDisplayMoreNavKey, WebHomeNavKey, WebDetailNavKey(id = web.id))
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    private fun assertPositionRetained(navigate: (List<Web>) -> Unit) {
        val webList = positionWebList()
        setWebNavDisplay(webList = webList)
        scrollToPositionWeb(webList)

        navigate(webList)
        composeRule.waitForIdle()
        composeRule.refreshableList().assertDoesNotExist()
        pressBack()

        assertPositionWebDisplayed(webList)
    }

    private fun openMemoTabOfListedWeb(): Web {
        val web = listedWeb()
        setWebNavDisplay(webList = listOf(web))
        composeRule.onNode(webCard(web)).performClick()
        composeRule.waitForIdle()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        return web
    }

    private fun scrollToPositionWeb(webList: List<Web>) {
        waitUntilWebIsDisplayed(webList.first())
        composeRule.refreshableList().performScrollToIndex(POSITION_SCROLL_INDEX)
        composeRule.waitForIdle()
        assertPositionWebDisplayed(webList)
    }

    private fun assertPositionWebDisplayed(webList: List<Web>) {
        composeRule.onNode(webCard(webList[POSITION_SCROLL_INDEX])).assertIsDisplayed()
        composeRule.onNode(webCard(webList.first())).assertDoesNotExist()
    }

    private fun waitUntilWebIsDisplayed(web: Web) {
        waitUntilTextIsDisplayed(web.detail.title)
    }

    private fun waitUntilTextIsDisplayed(text: String) {
        composeRule.waitUntil(timeoutMillis = PAGING_ITEMS_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun pressBack() {
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun setWebNavDisplay(webList: List<Web>) {
        homeWebList = webList
        composeRule.setContent {
            // 앱을 다시 실행하면 이전 실행의 화면 상태가 남지 않으므로, 저장 상태와 화면 상태를 보관하는 객체까지 새로 만드는 구성으로 재현한다.
            key(launchCount) {
                WebNavDisplayTestHost {
                    NavDisplayContent()
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun NavDisplayContent() {
        val holder = rememberListDetailPlaceholderStateHolder()
        val webViewContent = remember { testWebViewContent() }

        CompositionLocalProvider(LocalListDetailPlaceholderStateHolder provides holder) {
            NavDisplay(
                backStack = backStack,
                sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberListDetailPlaceholderNavEntryDecorator(holder),
                    ),
                entryProvider =
                    entryProvider {
                        entry<WebNavDisplayMoreNavKey> { Text(text = MORE_CONTENT) }
                        webEntry(backStack = backStack, contentSharerFactory = testContentSharerFactory(), webViewContent = webViewContent)
                        entry<SearchHomeNavKey> { Text(text = ROUTE_CONTENT) }
                        entry<MemoAddNavKey> { Text(text = ROUTE_CONTENT) }
                        entry<MemoDetailNavKey> { Text(text = ROUTE_CONTENT) }
                        entry<TagAddNavKey> { Text(text = ROUTE_CONTENT) }
                        entry<TagDetailNavKey> { Text(text = ROUTE_CONTENT) }
                    },
            )
        }
    }

    @Composable
    private fun WebNavDisplayTestHost(content: @Composable () -> Unit) {
        // 화면 ViewModel이 SavedStateHandle을 받으므로 운영의 entry처럼 저장 상태를 갖는 owner를 둔다.
        val savedStateRegistryOwner = LocalSavedStateRegistryOwner.current
        val viewModelStoreOwner =
            remember(savedStateRegistryOwner) { ViewModelStoreOwner(viewModelStore = ViewModelStore(), savedStateRegistryOwner = savedStateRegistryOwner) }
        val resultEventBus = remember { ResultEventBus() }

        CompositionLocalProvider(
            LocalViewModelStoreOwner provides viewModelStoreOwner,
            LocalResultEventBus provides resultEventBus,
            LocalMetroViewModelFactory provides navDisplayViewModelFactory(),
        ) {
            DiaryTheme(content = content)
        }
    }

    // 화면을 떠나면 ViewModel이 정리되므로 정리 호출에 답하는 relaxed mock을 쓴다.
    private fun navDisplayViewModelFactory() =
        TestViewModelFactory(
            viewModelProviders =
                mapOf(
                    WebHomeViewModel::class to {
                        mockk<WebHomeViewModel>(relaxed = true).apply {
                            every { webPagingData } returns MutableStateFlow(webPagingDataOf(homeWebList))
                            every { sortUiState } returns MutableStateFlow(ListSortUiState(sort = ListSort.TITLE))
                            every { effect } returns emptyFlow()
                        }
                    },
                    WebAddViewModel::class to {
                        mockk<WebAddViewModel>(relaxed = true).apply {
                            every { uiState } returns MutableStateFlow(WebAddUiState())
                            every { effect } returns emptyFlow()
                        }
                    },
                    SyncRefreshViewModel::class to {
                        mockk<SyncRefreshViewModel>(relaxed = true).apply {
                            every { uiState } returns MutableStateFlow(SyncRefreshUiState())
                        }
                    },
                ),
            manualAssistedFactoryProviders =
                mapOf(
                    EntityAddTagViewModel.Factory::class to { EntityAddTagViewModel.Factory { _, _ -> addTagViewModel() } },
                    WebDetailViewModel.Factory::class to {
                        WebDetailViewModel.Factory { id ->
                            memoScreenWebViewModel(uiState = MutableStateFlow(testContentUiState(detail = homeWebList.first { web -> web.id == id }.detail)))
                        }
                    },
                    WebDetailPageViewModel.Factory::class to { WebDetailPageViewModel.Factory { memoScreenPageViewModel() } },
                    WebMemoFinishedListViewModel.Factory::class to {
                        WebMemoFinishedListViewModel.Factory { _, _ ->
                            mockk<WebMemoFinishedListViewModel>(relaxed = true).apply {
                                every { uiState } returns MutableStateFlow(EntityMemoFinishedListUiState())
                                every { memoPagingData } returns flowOf(PagingData.empty())
                                every { sortUiState } returns MutableStateFlow(ListSortUiState(sort = ListSort.DEFAULT))
                                every { effect } returns emptyFlow()
                            }
                        }
                    },
                    EntityDetailTagViewModel.Factory::class to { EntityDetailTagViewModel.Factory { _, _ -> detailTagScreenTestViewModel() } },
                    WebDetailMemoViewModel.Factory::class to {
                        WebDetailMemoViewModel.Factory { webId, _ ->
                            val memoList = listOfNotNull(memoTitleByWebId[webId]).map { title -> MemoListItem.Content(memo = webMemo(title = title)) }
                            mockk<WebDetailMemoViewModel>(relaxed = true).apply {
                                every { memoPagingData } returns flowOf(webMemoPagingData(itemList = memoList))
                                every { sortUiState } returns MutableStateFlow(ListSortUiState(sort = ListSort.DEFAULT))
                                every { effect } returns emptyFlow()
                            }
                        }
                    },
                ),
        )

    private fun addTagViewModel(): EntityAddTagViewModel {
        val pageTagUseCase = mockk<PageTagUseCase>()
        every { pageTagUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(emptyList())))
        val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
        every { getSelectedTagUseCase(parameter = any()) } returns flowOf(Result.success(emptyList()))

        return EntityAddTagViewModel(
            savedStateHandle = SavedStateHandle(),
            initialTagId = null,
            pageTagUseCase = pageTagUseCase,
            getSelectedTagUseCase = getSelectedTagUseCase,
        )
    }

    private companion object {
        const val DEFAULT_FINISHED_LIST_LABEL = "Finished memos"
        const val DEFAULT_FINISHED_LIST_SUBTITLE = "Finished Memos"
        const val MORE_CONTENT = "MoreContent"
        const val ROUTE_CONTENT = "RouteContent"
        const val FIRST_WEB_MEMO_TITLE = "WebNavDisplayFirstWebMemo"
        const val SECOND_WEB_MEMO_TITLE = "WebNavDisplaySecondWebMemo"
        const val DEFAULT_ADD_WEB_DESCRIPTION = "Add web"
        const val DEFAULT_SEARCH_DESCRIPTION = "Search"
        const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        const val POSITION_WEB_COUNT = 30
        const val POSITION_SCROLL_INDEX = 25
        const val PAGING_ITEMS_TIMEOUT_MILLIS = 5_000L

        fun webCard(web: Web): SemanticsMatcher = hasTestTag(WEB_CARD_TEST_TAG) and hasText(web.detail.title)

        fun listedWeb(): Web = testWeb(title = "list-${Arb.string().next()}")

        fun positionWebList(): List<Web> = List(POSITION_WEB_COUNT) { index -> testWeb(title = "position-${index.toString().padStart(length = 2, padChar = '0')}-${Arb.int().next()}") }
    }
}

// 웹 화면으로 들어가는 `더보기` 화면을 대신한다. 더보기 기능의 화면 모듈은 이 모듈의 의존이 아니므로 대역을 사용한다.
private data object WebNavDisplayMoreNavKey : ScreenNavKey {
    override val screenName: String
        get() = "More"
}
