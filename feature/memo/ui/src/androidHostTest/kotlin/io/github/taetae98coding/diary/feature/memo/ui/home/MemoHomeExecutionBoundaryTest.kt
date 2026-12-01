package io.github.taetae98coding.diary.feature.memo.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.memo.MemoExistenceFilter
import io.github.taetae98coding.diary.core.model.memo.MemoFilterExistence
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoExistenceFilterUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoFilterTagIdUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoFilterUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.memo.ui.refreshableList
import io.github.taetae98coding.diary.feature.memo.ui.resetAndroidUiDispatcher
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MemoHomeExecutionBoundaryTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-9a3f00ab-c75c-4ff5-8bfc-786ac86a024a 화면이 회전하거나 재생성되어도 필터 선택, 정렬 선택과 보던 자리가 그대로다`() {
        val memoList = memoList()
        // 필터 선택은 기기에 저장된 값으로 조회되므로 그 조회 결과만 정하고, 정렬과 목록 표시는 실제 상태 객체가 맡는다.
        val viewModel =
            realViewModel(
                memoList = memoList,
                existence = MemoExistenceFilter(place = MemoFilterExistence.EXIST),
            )
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { Home(viewModel = viewModel) }
        waitUntilMemoIsDisplayed(memoList)
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
        scrollList(memoList)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
        composeRule
            .onNodeWithContentDescription(DEFAULT_FILTER_BUTTON_DESCRIPTION)
            .assert(hasStateDescription(DEFAULT_FILTER_APPLIED_STATE_DESCRIPTION))
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        assertScrolledPosition(memoList)
    }

    @Test
    fun `TC-7618a751-a446-4f00-9e92-d70f6033fb40 시스템이 앱을 정리한 뒤 다시 만들면 고른 정렬과 보던 위치가 복원된다`() {
        val memoList = memoList()
        val savedStateHandle = SavedStateHandle()
        var nextViewModel = realViewModel(memoList = memoList, existence = MemoExistenceFilter(), savedStateHandle = savedStateHandle)
        val restorationTester = StateRestorationTester(composeRule)
        // 시스템이 앱을 정리하면 ViewModel도 사라지므로, 복원으로 컴포지션을 다시 만들 때만 저장된 값으로 만든 새 ViewModel을 받게 한다.
        restorationTester.setContent {
            val viewModel = remember { nextViewModel }
            Home(viewModel = viewModel)
        }
        waitUntilMemoIsDisplayed(memoList)
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
        scrollList(memoList)
        val restoredRequestedSortList = mutableListOf<ListSort>()
        nextViewModel = realViewModel(memoList = memoList, existence = MemoExistenceFilter(), savedStateHandle = savedStateHandle.restored(), requestedSortList = restoredRequestedSortList)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(memoList[SCROLLED_INDEX].detail.title).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_DEFAULT_SORT).assertDoesNotExist()
        assertScrolledPosition(memoList)
        restoredRequestedSortList.distinct() shouldBe listOf(ListSort.TITLE)
    }

    @Test
    fun `TC-31c1ef95-d61d-4712-b335-3c9f9d0f84de 앱을 다시 실행하면 정렬은 처음으로 돌아가고 목록은 맨 위부터 보인다`() {
        val memoList = memoList()
        var nextViewModel = realViewModel(memoList = memoList, existence = MemoExistenceFilter())
        var launchCount by mutableIntStateOf(0)
        // 앱을 다시 실행하면 저장된 화면 상태와 ViewModel이 모두 사라지므로, 새 ViewModel로 저장 상태 없이 화면을 다시 구성한다.
        composeRule.setContent {
            key(launchCount) {
                val viewModel = remember { nextViewModel }
                Home(viewModel = viewModel)
            }
        }
        waitUntilMemoIsDisplayed(memoList)
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
        scrollList(memoList)
        nextViewModel = realViewModel(memoList = memoList, existence = MemoExistenceFilter())

        composeRule.runOnIdle { launchCount += 1 }
        waitUntilMemoIsDisplayed(memoList)

        composeRule.onNodeWithText(DEFAULT_DEFAULT_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertDoesNotExist()
        composeRule.onNodeWithText(memoList.first().detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(memoList[SCROLLED_INDEX].detail.title).assertDoesNotExist()
    }

    @Test
    fun `TC-9f331a6f-c568-46df-8597-b9e4e0a48201 앱이 백그라운드에 다녀와도 보던 자리가 그대로다`() {
        val memoList = memoList()
        val viewModel = screenTestViewModel(memoList = memoList)
        composeRule.setContent { Home(viewModel = viewModel) }
        scrollList(memoList)

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()

        assertScrolledPosition(memoList)
    }

    @Test
    fun `TC-a5723a33-9a42-4112-979d-761d8467d9e0 메모 상세, 검색이나 완료된 메모 확인에 다녀와도 보던 자리가 그대로다`() {
        val memoList = memoList()
        val viewModel = screenTestViewModel(memoList = memoList)
        var isMemoHomeOnTop by mutableStateOf(true)
        composeRule.setContent {
            // 내비게이션이 뒤에 쌓인 화면을 컴포지션에서 내리고 저장 상태만 보관하는 것을 그대로 따른다.
            val saveableStateHolder = rememberSaveableStateHolder()
            if (isMemoHomeOnTop) {
                saveableStateHolder.SaveableStateProvider(key = MEMO_HOME_ENTRY_KEY) {
                    Home(viewModel = viewModel)
                }
            }
        }
        scrollList(memoList)

        composeRule.runOnIdle { isMemoHomeOnTop = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isMemoHomeOnTop = true }
        composeRule.waitForIdle()

        assertScrolledPosition(memoList)
    }

    @Test
    fun `TC-108fd7db-dfc8-4566-a5bc-6dbad9f7c5f5 화면에 들어오거나 다른 화면에서 돌아오는 것만으로는 새로고침하지 않는다`() {
        val viewModel = screenTestViewModel(memoList = memoList())
        val syncViewModel = screenTestSyncViewModel()
        var isMemoHomeOnTop by mutableStateOf(true)
        composeRule.setContent {
            // 내비게이션이 뒤에 쌓인 화면을 컴포지션에서 내리고 저장 상태만 보관하는 것을 그대로 따른다.
            val saveableStateHolder = rememberSaveableStateHolder()
            if (isMemoHomeOnTop) {
                saveableStateHolder.SaveableStateProvider(key = MEMO_HOME_ENTRY_KEY) {
                    Home(viewModel = viewModel, syncViewModel = syncViewModel)
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle { isMemoHomeOnTop = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isMemoHomeOnTop = true }
        composeRule.waitForIdle()

        verify(exactly = 0) { syncViewModel.refresh() }
    }

    @Composable
    private fun Home(
        viewModel: MemoHomeViewModel,
        syncViewModel: SyncRefreshViewModel = screenTestSyncViewModel(),
    ) {
        DiaryTheme {
            MemoHomeScreen(
                navigateToAdd = {},
                navigateToDetail = {},
                navigateToFilter = {},
                navigateToFinishedList = {},
                navigateToSearch = {},
                componentVisibleProvider = { MemoHomeScaffoldComponentVisible() },
                listState = rememberLazyListState(),
                memoViewModel = viewModel,
                syncViewModel = syncViewModel,
            )
        }
    }

    private fun waitUntilMemoIsDisplayed(memoList: List<Memo>) {
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(memoList.first().detail.title).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun scrollList(memoList: List<Memo>) {
        waitUntilMemoIsDisplayed(memoList)
        composeRule.refreshableList().performScrollToIndex(SCROLLED_INDEX)
        composeRule.waitForIdle()
    }

    private fun assertScrolledPosition(memoList: List<Memo>) {
        composeRule.onNodeWithText(memoList[SCROLLED_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(memoList.first().detail.title).assertDoesNotExist()
    }

    private fun realViewModel(
        memoList: List<Memo>,
        existence: MemoExistenceFilter,
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        requestedSortList: MutableList<ListSort> = mutableListOf(),
    ): MemoHomeViewModel {
        val getMemoFilterUseCase = mockk<GetMemoFilterUseCase>()
        every { getMemoFilterUseCase() } returns flowOf(Result.success(emptyList()))
        val getMemoFilterTagIdUseCase = mockk<GetMemoFilterTagIdUseCase>()
        every { getMemoFilterTagIdUseCase() } returns flowOf(Result.success(emptySet()))
        val getMemoExistenceFilterUseCase = mockk<GetMemoExistenceFilterUseCase>()
        every { getMemoExistenceFilterUseCase() } returns flowOf(Result.success(existence))
        val pageMemoUseCase = mockk<PageMemoUseCase>()
        every { pageMemoUseCase(parameter = any()) } answers {
            requestedSortList += firstArg<ListSort>()
            flowOf(Result.success(PagingData.from(memoList)))
        }

        return MemoHomeViewModel(
            savedStateHandle = savedStateHandle,
            getMemoFilterUseCase = getMemoFilterUseCase,
            getMemoFilterTagIdUseCase = getMemoFilterTagIdUseCase,
            getMemoExistenceFilterUseCase = getMemoExistenceFilterUseCase,
            pageMemoUseCase = pageMemoUseCase,
            finishMemoUseCase = mockk(),
            restartMemoUseCase = mockk(),
            deleteMemoUseCase = mockk(),
            restoreMemoUseCase = mockk(),
        )
    }

    // 시스템이 앱을 정리하면 SavedStateHandle도 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
    private fun SavedStateHandle.restored(): SavedStateHandle = SavedStateHandle(keys().associateWith { key -> get<Any?>(key) })

    private fun screenTestViewModel(
        memoList: List<Memo>,
        sort: ListSort = ListSort.DEFAULT,
        filterUiState: MemoHomeScaffoldFilterUiState = MemoHomeScaffoldFilterUiState(),
    ): MemoHomeViewModel {
        val viewModel = mockk<MemoHomeViewModel>(relaxed = true)
        every { viewModel.sortUiState } returns MutableStateFlow(ListSortUiState(sort = sort))
        every { viewModel.memoPagingData } returns MutableStateFlow(memoPagingDataOf(memoList.map { memo -> MemoListItem.Content(memo = memo) }))
        every { viewModel.filterUiState } returns MutableStateFlow(filterUiState)
        every { viewModel.effect } returns emptyFlow()
        return viewModel
    }

    private fun memoList(): List<Memo> {
        val titlePrefix = "MemoHomeMemo${Arb.int().next()}"

        return List(MEMO_COUNT) { index -> Arb.memo(title = "${titlePrefix}Index$index").next() }
    }

    private companion object {
        private const val MEMO_HOME_ENTRY_KEY = "MemoHome"
        private const val MEMO_COUNT = 60
        private const val SCROLLED_INDEX = 50
        private const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
        private const val DEFAULT_FILTER_BUTTON_DESCRIPTION = "Filter"
        private const val DEFAULT_FILTER_APPLIED_STATE_DESCRIPTION = "Filter applied"
        private const val DEFAULT_RECENTLY_UPDATED_SORT = "Recently updated"
        private const val DEFAULT_TITLE_SORT = "Title"
        private const val DEFAULT_DEFAULT_SORT = "Default"
        private const val DEFAULT_SORT_DESCRIPTION = "List sort"
        private const val DEFAULT_SORT_SHEET_TITLE = "Sort"
    }
}
