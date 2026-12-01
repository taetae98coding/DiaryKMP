package io.github.taetae98coding.diary.feature.web.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.web.WEB_CARD_TEST_TAG
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.domain.web.usecase.DeleteWebUseCase
import io.github.taetae98coding.diary.domain.web.usecase.PageWebUseCase
import io.github.taetae98coding.diary.domain.web.usecase.RestoreWebUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.web.ui.refreshableList
import io.github.taetae98coding.diary.feature.web.ui.resetAndroidUiDispatcher
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class WebHomeSortRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-44fefef4-aef9-4729-b618-72635e672b10 화면이 재생성되어도 고른 정렬을 유지한다`() {
        val first = testWeb(title = "A-${Arb.string().next()}")
        val second = testWeb(title = "B-${Arb.string().next()}")
        val pageWebUseCase = mockk<PageWebUseCase>()
        every { pageWebUseCase(parameter = ListSort.TITLE) } returns flowOf(Result.success(webPagingDataOf(listOf(first, second))))
        every { pageWebUseCase(parameter = ListSort.RECENTLY_UPDATED) } returns
            flowOf(Result.success(webPagingDataOf(listOf(second, first))))
        val viewModel =
            WebHomeViewModel(
                savedStateHandle = SavedStateHandle(),
                pageWebUseCase = pageWebUseCase,
                deleteWebUseCase = mockk<DeleteWebUseCase>(),
                restoreWebUseCase = mockk<RestoreWebUseCase>(),
            )
        val syncViewModel = mockk<SyncRefreshViewModel>()
        every { syncViewModel.uiState } returns MutableStateFlow(SyncRefreshUiState())
        justRun { syncViewModel.refresh() }
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            DiaryTheme {
                WebHomeScreen(
                    navigateUp = {},
                    navigateToSearch = {},
                    navigateToAdd = {},
                    navigateToDetail = {},
                    componentVisibleProvider = { WebHomeScaffoldComponentVisible() },
                    webViewModel = viewModel,
                    syncViewModel = syncViewModel,
                )
            }
        }
        waitUntilTitleExists(first.detail.title)
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).performClick()
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        waitUntilTitleExists(first.detail.title)

        viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        cardTitleList() shouldBe listOf(second.detail.title, first.detail.title)
    }

    @Test
    fun `TC-8ec87eff-bcdf-45c9-92da-3e3b1154fca8 시스템이 앱을 정리했다가 다시 만들면 고른 정렬과 보던 목록 위치를 복원한다`() {
        val titleOrderList = List(RESTORATION_WEB_COUNT) { index -> testWeb(title = "웹-${index.toString().padStart(length = 2, padChar = '0')}") }
        val recentOrderList = titleOrderList.reversed()
        val pageWebUseCase = mockk<PageWebUseCase>()
        every { pageWebUseCase(parameter = ListSort.TITLE) } returns flowOf(Result.success(webPagingDataOf(titleOrderList)))
        every { pageWebUseCase(parameter = ListSort.RECENTLY_UPDATED) } returns flowOf(Result.success(webPagingDataOf(recentOrderList)))
        val syncViewModel = mockk<SyncRefreshViewModel>()
        every { syncViewModel.uiState } returns MutableStateFlow(SyncRefreshUiState())
        justRun { syncViewModel.refresh() }
        val savedStateHandle = SavedStateHandle()
        var viewModel = webHomeViewModel(pageWebUseCase = pageWebUseCase, savedStateHandle = savedStateHandle)
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            DiaryTheme {
                WebHomeScreen(
                    navigateUp = {},
                    navigateToSearch = {},
                    navigateToAdd = {},
                    navigateToDetail = {},
                    componentVisibleProvider = { WebHomeScaffoldComponentVisible() },
                    webViewModel = viewModel,
                    syncViewModel = syncViewModel,
                )
            }
        }
        waitUntilTitleExists(titleOrderList.first().detail.title)
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).performClick()
        waitUntilTitleExists(recentOrderList.first().detail.title)
        composeRule.refreshableList().performScrollToIndex(RESTORATION_SCROLL_INDEX)
        composeRule.onNodeWithText(recentOrderList[RESTORATION_SCROLL_INDEX].detail.title).assertIsDisplayed()

        // 시스템이 앱을 정리하면 ViewModel도 사라지고 SavedStateHandle은 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
        viewModel =
            webHomeViewModel(
                pageWebUseCase = pageWebUseCase,
                savedStateHandle = SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }),
            )
        restorationTester.emulateSavedInstanceStateRestore()
        waitUntilTitleExists(recentOrderList[RESTORATION_SCROLL_INDEX].detail.title)

        viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        composeRule.onNodeWithText(recentOrderList[RESTORATION_SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(recentOrderList.first().detail.title).assertDoesNotExist()
    }

    @Test
    fun `TC-80de79be-57d0-40e4-a072-5d794bca3459 화면을 떠났다가 다시 들어오면 정렬이 제목순으로 돌아간다`() {
        val first = testWeb(title = "A-${Arb.string().next()}")
        val second = testWeb(title = "B-${Arb.string().next()}")
        val pageWebUseCase = mockk<PageWebUseCase>()
        every { pageWebUseCase(parameter = ListSort.TITLE) } returns flowOf(Result.success(webPagingDataOf(listOf(first, second))))
        every { pageWebUseCase(parameter = ListSort.RECENTLY_UPDATED) } returns
            flowOf(Result.success(webPagingDataOf(listOf(second, first))))
        val syncViewModel = mockk<SyncRefreshViewModel>()
        every { syncViewModel.uiState } returns MutableStateFlow(SyncRefreshUiState())
        justRun { syncViewModel.refresh() }
        var viewModel by mutableStateOf(webHomeViewModel(pageWebUseCase = pageWebUseCase))
        var entryCount by mutableIntStateOf(0)
        composeRule.setContent {
            // 떠난 화면의 상태는 남지 않으므로, 다시 들어온 화면은 저장 상태까지 새로 만드는 구성으로 재현한다.
            key(entryCount) {
                DiaryTheme {
                    WebHomeScreen(
                        navigateUp = {},
                        navigateToSearch = {},
                        navigateToAdd = {},
                        navigateToDetail = {},
                        componentVisibleProvider = { WebHomeScaffoldComponentVisible() },
                        webViewModel = viewModel,
                        syncViewModel = syncViewModel,
                    )
                }
            }
        }
        waitUntilTitleExists(first.detail.title)
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).performClick()
        composeRule.waitForIdle()
        viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()

        // 화면을 떠나면 정렬을 보관하던 객체도 정리되므로, 다시 들어온 화면에는 새로 만든 객체를 준다.
        composeRule.runOnIdle {
            viewModel = webHomeViewModel(pageWebUseCase = pageWebUseCase)
            entryCount += 1
        }
        waitUntilTitleExists(first.detail.title)

        viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.TITLE)
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertDoesNotExist()
        cardTitleList() shouldBe listOf(first.detail.title, second.detail.title)
    }

    private fun webHomeViewModel(
        pageWebUseCase: PageWebUseCase,
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): WebHomeViewModel =
        WebHomeViewModel(
            savedStateHandle = savedStateHandle,
            pageWebUseCase = pageWebUseCase,
            deleteWebUseCase = mockk<DeleteWebUseCase>(),
            restoreWebUseCase = mockk<RestoreWebUseCase>(),
        )

    private fun waitUntilTitleExists(title: String) {
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun cardTitleList(): List<String> =
        composeRule
            .onAllNodes(hasTestTag(WEB_CARD_TEST_TAG))
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                node.config
                    .getOrElse(SemanticsProperties.Text) { emptyList() }
                    .firstOrNull()
                    ?.text
            }

    private companion object {
        const val DEFAULT_SORT_DESCRIPTION = "List sort"
        const val DEFAULT_RECENTLY_UPDATED_SORT = "Recently updated"
        const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
        const val RESTORATION_WEB_COUNT = 60
        const val RESTORATION_SCROLL_INDEX = 50
    }
}
