package io.github.taetae98coding.diary.feature.core.memo.finished

import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.testing.refreshableList
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.core.memo.MemoListState
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EntityMemoFinishedListRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-48d89365-1aa3-4c0b-90cc-e3cd69ab605f 화면이 재생성되어도 정렬 선택과 보던 자리가 그대로다`() {
        val titlePrefix = Arb.alphanumericString(prefix = "FinishedMemo").next()
        val memoList = List(MEMO_COUNT) { index -> entityMemo(title = "${titlePrefix}Index$index") }
        val sortFlow = MutableStateFlow(ListSortUiState())
        val viewModel = mockk<EntityMemoFinishedListController>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(EntityMemoFinishedListUiState())
        every { viewModel.sortUiState } returns sortFlow
        every { viewModel.select(sort = any()) } answers { sortFlow.value = ListSortUiState(sort = firstArg()) }
        every { viewModel.memoPagingData } returns
            MutableStateFlow(entityMemoPagingData(itemList = memoList.map { memo -> MemoListItem.Content(memo = memo) }))
        every { viewModel.effect } returns emptyFlow()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                EntityMemoFinishedListScreen(
                    navigateUp = {},
                    navigateToMemoDetail = {},
                    emptyTitle = EMPTY_TITLE,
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
        composeRule.refreshableList().performScrollToIndex(SCROLL_INDEX)
        composeRule.onNodeWithText(memoList[SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(memoList.first().detail.title).assertDoesNotExist()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_DEFAULT_SORT).assertDoesNotExist()
        composeRule.onNodeWithText(memoList[SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(memoList.first().detail.title).assertDoesNotExist()
    }

    @Test
    fun `TC-b6eca493-a23a-43f8-8a87-00404d1b649a 시스템이 앱을 정리한 뒤 다시 만들면 고른 정렬과 보던 위치가 복원된다`() {
        val titlePrefix = Arb.alphanumericString(prefix = "FinishedMemo").next()
        val memoList = List(MEMO_COUNT) { index -> entityMemo(title = "${titlePrefix}Index$index") }
        val savedStateHandle = SavedStateHandle()
        var nextViewModel = savedStateViewModel(memoList = memoList, savedStateHandle = savedStateHandle)
        val restorationTester = StateRestorationTester(composeRule)
        // 시스템이 앱을 정리하면 ViewModel도 사라지므로, 복원으로 컴포지션을 다시 만들 때만 저장된 값으로 만든 새 ViewModel을 받게 한다.
        restorationTester.setContent {
            val viewModel = remember { nextViewModel }
            DiaryTheme {
                EntityMemoFinishedListScreen(
                    navigateUp = {},
                    navigateToMemoDetail = {},
                    emptyTitle = EMPTY_TITLE,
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
        composeRule.refreshableList().performScrollToIndex(SCROLL_INDEX)
        composeRule.onNodeWithText(memoList[SCROLL_INDEX].detail.title).assertIsDisplayed()
        nextViewModel = savedStateViewModel(memoList = memoList, savedStateHandle = savedStateHandle.restored())

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_DEFAULT_SORT).assertDoesNotExist()
        composeRule.onNodeWithText(memoList[SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(memoList.first().detail.title).assertDoesNotExist()
    }

    // 정렬은 화면 ViewModel들이 함께 쓰는 MemoListState가 SavedStateHandle에 저장한다.
    private fun savedStateViewModel(
        memoList: List<Memo>,
        savedStateHandle: SavedStateHandle,
    ): EntityMemoFinishedListController {
        val memoListState = MemoListState(savedStateHandle = savedStateHandle, pageMemo = { emptyFlow() })
        val sortFlow = MutableStateFlow(memoListState.currentSortUiState)
        val viewModel = mockk<EntityMemoFinishedListController>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(EntityMemoFinishedListUiState())
        every { viewModel.sortUiState } returns sortFlow
        every { viewModel.select(sort = any()) } answers {
            memoListState.select(sort = firstArg())
            sortFlow.value = memoListState.currentSortUiState
        }
        every { viewModel.memoPagingData } returns
            MutableStateFlow(entityMemoPagingData(itemList = memoList.map { memo -> MemoListItem.Content(memo = memo) }))
        every { viewModel.effect } returns emptyFlow()

        return viewModel
    }

    // 시스템이 앱을 정리하면 SavedStateHandle도 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
    private fun SavedStateHandle.restored(): SavedStateHandle = SavedStateHandle(keys().associateWith { key -> get<Any?>(key) })

    private companion object {
        const val EMPTY_TITLE = "EntityEmptyTitle"
        private const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
        private const val MEMO_COUNT = 40
        private const val SCROLL_INDEX = 30
        private const val DEFAULT_SORT_DESCRIPTION = "List sort"
        private const val DEFAULT_SORT_SHEET_TITLE = "Sort"
        private const val DEFAULT_DEFAULT_SORT = "Default"
        private const val DEFAULT_TITLE_SORT = "Title"
    }
}
