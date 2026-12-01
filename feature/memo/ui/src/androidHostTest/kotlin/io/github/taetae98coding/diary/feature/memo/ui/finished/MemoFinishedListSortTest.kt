package io.github.taetae98coding.diary.feature.memo.ui.finished

import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.compose.core.empty.DIARY_EMPTY_BOX_TEST_TAG
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.domain.memo.usecase.PageFinishedMemoUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.memo.ui.home.memoPagingDataOf
import io.github.taetae98coding.diary.feature.memo.ui.refreshableList
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MemoFinishedListSortTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-b9322a47-1482-415f-b1e8-907b1fef9457 목록 위에 현재 정렬을 표시한다`() {
        setMemoFinishedListScaffold()

        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithText(DEFAULT_DEFAULT_SORT).assertExists()
    }

    @Test
    fun `TC-bda4daa2-04b7-42a4-afb5-701f40a37620 정렬 컨트롤을 누르면 정렬 선택을 연다`() {
        val eventList = mutableListOf<MemoFinishedListScaffoldEvent>()
        setMemoFinishedListScaffold(onEvent = eventList::add)

        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()

        eventList shouldBe listOf(MemoFinishedListScaffoldEvent.ClickSort)
    }

    @Test
    fun `TC-bda4daa2-04b7-42a4-afb5-701f40a37620 정렬 컨트롤을 누르면 세 정렬을 고를 수 있다`() {
        setMemoFinishedListScaffold(sortSheetState = DialogState(isVisible = true))

        composeRule.onNodeWithText(DEFAULT_SORT_SHEET_TITLE).assertExists()
        composeRule
            .onAllNodes(isSelectable())
            .fetchSemanticsNodes()
            .map { node -> node.config[SemanticsProperties.Text].joinToString(separator = "") { text -> text.text } } shouldBe
            listOf(DEFAULT_DEFAULT_SORT, DEFAULT_TITLE_SORT, DEFAULT_RECENTLY_UPDATED_SORT)
        composeRule.onAllNodes(isSelectable())[0].assertIsSelected()
        composeRule.onAllNodes(isSelectable())[1].assertIsNotSelected()
        composeRule.onAllNodes(isSelectable())[2].assertIsNotSelected()
    }

    @Test
    fun `TC-86ea0420-41ef-40a8-8f34-71347b0bdb40 제목순을 고르면 그 정렬을 전달하고 선택 목록이 닫힌다`() {
        assertSelectSort(label = DEFAULT_TITLE_SORT, sort = ListSort.TITLE)
    }

    @Test
    fun `TC-86ea0420-41ef-40a8-8f34-71347b0bdb40 최근 수정순을 고르면 그 정렬을 전달하고 선택 목록이 닫힌다`() {
        assertSelectSort(label = DEFAULT_RECENTLY_UPDATED_SORT, sort = ListSort.RECENTLY_UPDATED)
    }

    @Test
    fun `TC-86ea0420-41ef-40a8-8f34-71347b0bdb40 고른 정렬의 이름을 정렬 컨트롤에 표시한다`() {
        setMemoFinishedListScaffold(sort = ListSort.RECENTLY_UPDATED)

        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_DEFAULT_SORT).assertDoesNotExist()
    }

    @Test
    fun `TC-9a2e2320-5ae5-447d-80cc-2f424f9d8b80 목록이 비어 있으면 정렬 컨트롤을 표시하지 않는다`() {
        setMemoFinishedListScaffold(memoPagingData = memoPagingDataOf(emptyList()))

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-b0d14da6-1613-4b3a-a875-1347c13e37be 화면이 재생성되어도 정렬 선택과 보던 자리가 그대로다`() {
        val memoList =
            List(RESTORATION_MEMO_COUNT) { index ->
                memo(title = "완료 메모-${index.toString().padStart(length = 2, padChar = '0')}")
            }
        val sortFlow = MutableStateFlow(ListSortUiState())
        val viewModel = mockk<MemoFinishedListViewModel>(relaxed = true)
        every { viewModel.sortUiState } returns sortFlow
        every { viewModel.select(sort = any()) } answers { sortFlow.value = ListSortUiState(sort = firstArg()) }
        every { viewModel.memoPagingData } returns
            MutableStateFlow(memoPagingDataOf(memoList.map { memo -> MemoListItem.Content(memo = memo) }))
        every { viewModel.effect } returns emptyFlow()
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            DiaryTheme {
                MemoFinishedListScreen(
                    navigateUp = {},
                    navigateToDetail = {},
                    memoViewModel = viewModel,
                    syncViewModel = screenTestSyncViewModel(),
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(memoList.first().detail.title).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
        composeRule.refreshableList().performScrollToIndex(RESTORATION_SCROLL_INDEX)
        composeRule.onNodeWithText(memoList[RESTORATION_SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(memoList.first().detail.title).assertDoesNotExist()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_DEFAULT_SORT).assertDoesNotExist()
        composeRule.onNodeWithText(memoList[RESTORATION_SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(memoList.first().detail.title).assertDoesNotExist()
    }

    @Test
    fun `TC-bf7b25a0-b5b1-40fb-ad80-d5cfa3551af7 시스템이 앱을 정리한 뒤 다시 만들면 고른 정렬과 보던 위치가 복원된다`() {
        val memoList =
            List(RESTORATION_MEMO_COUNT) { index ->
                memo(title = "완료 메모-${index.toString().padStart(length = 2, padChar = '0')}")
            }
        val savedStateHandle = SavedStateHandle()
        var nextViewModel = restorationViewModel(memoList = memoList, savedStateHandle = savedStateHandle)
        val restorationTester = StateRestorationTester(composeRule)

        // 시스템이 앱을 정리하면 ViewModel도 사라지므로, 복원으로 컴포지션을 다시 만들 때만 저장된 값으로 만든 새 ViewModel을 받게 한다.
        restorationTester.setContent {
            val viewModel = remember { nextViewModel }
            DiaryTheme {
                MemoFinishedListScreen(
                    navigateUp = {},
                    navigateToDetail = {},
                    memoViewModel = viewModel,
                    syncViewModel = screenTestSyncViewModel(),
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(memoList.first().detail.title).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
        composeRule.refreshableList().performScrollToIndex(RESTORATION_SCROLL_INDEX)
        composeRule.onNodeWithText(memoList[RESTORATION_SCROLL_INDEX].detail.title).assertIsDisplayed()
        val restoredRequestedSortList = mutableListOf<ListSort>()
        nextViewModel = restorationViewModel(memoList = memoList, savedStateHandle = savedStateHandle.restored(), requestedSortList = restoredRequestedSortList)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(memoList[RESTORATION_SCROLL_INDEX].detail.title).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_DEFAULT_SORT).assertDoesNotExist()
        composeRule.onNodeWithText(memoList[RESTORATION_SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(memoList.first().detail.title).assertDoesNotExist()
        restoredRequestedSortList.distinct() shouldBe listOf(ListSort.TITLE)
    }

    private fun restorationViewModel(
        memoList: List<Memo>,
        savedStateHandle: SavedStateHandle,
        requestedSortList: MutableList<ListSort> = mutableListOf(),
    ): MemoFinishedListViewModel {
        val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
        every { pageFinishedMemoUseCase(parameter = any()) } answers {
            requestedSortList += firstArg<ListSort>()
            flowOf(Result.success(PagingData.from(memoList)))
        }

        return MemoFinishedListViewModel(
            savedStateHandle = savedStateHandle,
            pageFinishedMemoUseCase = pageFinishedMemoUseCase,
            finishMemoUseCase = mockk(relaxed = true),
            restartMemoUseCase = mockk(relaxed = true),
            deleteMemoUseCase = mockk(relaxed = true),
            restoreMemoUseCase = mockk(relaxed = true),
        )
    }

    // 시스템이 앱을 정리하면 SavedStateHandle도 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
    private fun SavedStateHandle.restored(): SavedStateHandle = SavedStateHandle(keys().associateWith { key -> get<Any?>(key) })

    private fun assertSelectSort(
        label: String,
        sort: ListSort,
    ) {
        val eventList = mutableListOf<MemoFinishedListScaffoldEvent>()
        val sortSheetState = DialogState(isVisible = true)
        setMemoFinishedListScaffold(onEvent = eventList::add, sortSheetState = sortSheetState)

        composeRule.onNodeWithText(label).performClick()
        composeRule.waitForIdle()

        eventList shouldBe listOf(MemoFinishedListScaffoldEvent.SelectSort(sort = sort))
        sortSheetState.isVisible shouldBe false
    }

    private fun setMemoFinishedListScaffold(
        memoPagingData: PagingData<MemoListItem> = memoPagingDataOf(listOf(MemoListItem.Content(memo = memo(title = MEMO_TITLE)))),
        onEvent: (MemoFinishedListScaffoldEvent) -> Unit = {},
        sortSheetState: DialogState = DialogState(),
        sort: ListSort = ListSort.DEFAULT,
    ) {
        val memoPagingDataFlow = MutableStateFlow(memoPagingData)

        composeRule.setContent {
            DiaryTheme {
                MemoFinishedListScaffold(
                    onEvent = onEvent,
                    onMemoListEvent = {},
                    sortSheetState = sortSheetState,
                    memoPagingItems = memoPagingDataFlow.collectAsLazyPagingItems(),
                    sortProvider = { sort },
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun memo(title: String): Memo {
        val memo = Arb.memo(isFinished = true, isDeleted = false, primaryTagId = Arb.kotlinUuid().next()).next()

        return memo.copy(detail = memo.detail.copy(title = title, dateTime = null))
    }

    private companion object {
        private const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
        private const val RESTORATION_MEMO_COUNT = 40
        private const val RESTORATION_SCROLL_INDEX = 30
        private const val MEMO_TITLE = "MemoFinishedListSortTitle"
        private const val DEFAULT_SORT_DESCRIPTION = "List sort"
        private const val DEFAULT_SORT_SHEET_TITLE = "Sort"
        private const val DEFAULT_DEFAULT_SORT = "Default"
        private const val DEFAULT_TITLE_SORT = "Title"
        private const val DEFAULT_RECENTLY_UPDATED_SORT = "Recently updated"
    }
}
