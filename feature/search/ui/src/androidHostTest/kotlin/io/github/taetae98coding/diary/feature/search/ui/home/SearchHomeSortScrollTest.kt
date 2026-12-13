package io.github.taetae98coding.diary.feature.search.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.feature.search.ui.home.memo.SEARCH_HOME_MEMO_LIST_TEST_TAG
import io.github.taetae98coding.diary.feature.search.ui.resetAndroidUiDispatcher
import io.kotest.matchers.shouldBe
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class SearchHomeSortScrollTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-f9325730-b99b-469d-95e7-a2f0b9e89796 정렬을 바꾸면 새 순서가 놓일 때 처음부터 보인다`() {
        val memoList = List(RESULT_COUNT) { resultMemo() }
        // 새 순서의 첫 메모는 내려 둔 자리에서 보이지 않던 메모라, 보던 메모를 따라 자리를 지키면 첫 메모가 보이지 않는다.
        val reorderedMemoList = listOf(memoList.first()) + memoList.drop(1).reversed()
        setScrolledMemoResult(memoList = memoList)

        selectSort(label = DEFAULT_RECENTLY_UPDATED_SORT)

        isDisplayed(memoList.last().detail.title) shouldBe true
        isDisplayed(memoList.first().detail.title) shouldBe false

        updateSearchMemoResult(memoList = reorderedMemoList)

        composeRule.waitUntil(timeoutMillis = LIST_TIMEOUT_MILLIS) { isDisplayed(reorderedMemoList.first().detail.title) }
        composeRule.onNodeWithText(reorderedMemoList[1].detail.title).assertIsDisplayed()
        isDisplayed(reorderedMemoList.last().detail.title) shouldBe false
    }

    @Test
    fun `TC-5b39c20f-b7f8-48b9-822a-4c3f6a24aece 같은 정렬을 다시 골라도 보던 자리가 그대로다`() {
        val memoList = List(RESULT_COUNT) { resultMemo() }
        val addedMemo = resultMemo()
        setScrolledMemoResult(memoList = memoList)

        selectSort(label = DEFAULT_TITLE_SORT)
        updateSearchMemoResult(memoList = listOf(addedMemo) + memoList)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(memoList.last().detail.title).assertIsDisplayed()
        isDisplayed(addedMemo.detail.title) shouldBe false
    }

    private fun setScrolledMemoResult(memoList: List<Memo>) {
        composeRule.setSearchHomeScreen(memoList = memoList)
        composeRule.onNode(hasSetTextAction()).performTextInput(QUERY)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = LIST_TIMEOUT_MILLIS) { isDisplayed(memoList.first().detail.title) }
        composeRule.onNodeWithTag(SEARCH_HOME_MEMO_LIST_TEST_TAG).performScrollToIndex(memoList.lastIndex)
        composeRule.waitForIdle()
        isDisplayed(memoList.first().detail.title) shouldBe false
    }

    private fun selectSort(label: String) {
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        // 정렬 컨트롤도 지금 정렬 이름을 보여 주므로, Bottom Sheet의 선택 줄을 고른다.
        composeRule.onNode(hasText(label) and isSelectable()).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun isDisplayed(text: String): Boolean =
        runCatching { composeRule.onNodeWithText(text).assertIsDisplayed() }
            .isSuccess

    private companion object {
        const val QUERY = "여행"
        const val RESULT_COUNT = 30
        const val DEFAULT_SORT_DESCRIPTION = "List sort"
        const val DEFAULT_SORT_SHEET_TITLE = "Sort"
        const val DEFAULT_TITLE_SORT = "Title"
        const val DEFAULT_RECENTLY_UPDATED_SORT = "Recently updated"
        const val LIST_TIMEOUT_MILLIS = 5_000L
    }
}
