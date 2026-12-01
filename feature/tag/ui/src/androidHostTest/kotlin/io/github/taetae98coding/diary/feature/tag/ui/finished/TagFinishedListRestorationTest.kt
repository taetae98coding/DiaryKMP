package io.github.taetae98coding.diary.feature.tag.ui.finished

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
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.core.testing.tag.tagDetail
import io.github.taetae98coding.diary.domain.tag.usecase.PageFinishedTagUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.tag.ui.list.tagPagingDataOf
import io.github.taetae98coding.diary.feature.tag.ui.refreshableList
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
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
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class TagFinishedListRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-d3579151-f0ea-4f37-a0bb-39e6f3619e03 화면이 재생성되어도 정렬 선택과 보던 자리가 그대로다`() {
        val titlePrefix = Arb.alphanumericString(prefix = "FinishedTag").next()
        val tagList = List(TAG_COUNT) { index -> finishedTag(title = "${titlePrefix}Index$index") }
        val sortFlow = MutableStateFlow(ListSortUiState(sort = ListSort.TITLE))
        val viewModel = mockk<TagFinishedListViewModel>(relaxed = true)
        every { viewModel.sortUiState } returns sortFlow
        every { viewModel.select(sort = any()) } answers { sortFlow.value = ListSortUiState(sort = firstArg()) }
        every { viewModel.tagPagingData } returns MutableStateFlow(tagPagingDataOf(tagList))
        every { viewModel.effect } returns emptyFlow()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                TagFinishedListScreen(
                    navigateUp = {},
                    navigateToDetail = {},
                    tagViewModel = viewModel,
                    syncViewModel = screenTestSyncViewModel(),
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(tagList.first().detail.title).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
        composeRule.refreshableList().performScrollToIndex(SCROLL_INDEX)
        composeRule.onNodeWithText(tagList[SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(tagList.first().detail.title).assertDoesNotExist()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertDoesNotExist()
        composeRule.onNodeWithText(tagList[SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(tagList.first().detail.title).assertDoesNotExist()
    }

    @Test
    fun `TC-a16cafab-12c9-45c6-951f-f767cf439d6d 시스템이 앱을 정리한 뒤 다시 만들면 고른 정렬과 보던 위치가 복원된다`() {
        val titlePrefix = Arb.alphanumericString(prefix = "FinishedTag").next()
        val tagList = List(TAG_COUNT) { index -> finishedTag(title = "${titlePrefix}Index$index") }
        val savedStateHandle = SavedStateHandle()
        var nextViewModel = savedStateViewModel(tagList = tagList, savedStateHandle = savedStateHandle)
        val restorationTester = StateRestorationTester(composeRule)
        // 시스템이 앱을 정리하면 ViewModel도 사라지므로, 복원으로 컴포지션을 다시 만들 때만 저장된 값으로 만든 새 ViewModel을 받게 한다.
        restorationTester.setContent {
            val viewModel = remember { nextViewModel }
            DiaryTheme {
                TagFinishedListScreen(
                    navigateUp = {},
                    navigateToDetail = {},
                    tagViewModel = viewModel,
                    syncViewModel = screenTestSyncViewModel(),
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(tagList.first().detail.title).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
        composeRule.refreshableList().performScrollToIndex(SCROLL_INDEX)
        composeRule.onNodeWithText(tagList[SCROLL_INDEX].detail.title).assertIsDisplayed()
        val restoredRequestedSortList = mutableListOf<ListSort>()
        nextViewModel = savedStateViewModel(tagList = tagList, savedStateHandle = savedStateHandle.restored(), requestedSortList = restoredRequestedSortList)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertDoesNotExist()
        composeRule.onNodeWithText(tagList[SCROLL_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(tagList.first().detail.title).assertDoesNotExist()
        restoredRequestedSortList.distinct() shouldBe listOf(ListSort.RECENTLY_UPDATED)
    }

    private fun savedStateViewModel(
        tagList: List<Tag>,
        savedStateHandle: SavedStateHandle,
        requestedSortList: MutableList<ListSort> = mutableListOf(),
    ): TagFinishedListViewModel {
        val pageFinishedTagUseCase = mockk<PageFinishedTagUseCase>()
        every { pageFinishedTagUseCase(parameter = any()) } answers {
            requestedSortList += firstArg<ListSort>()
            flowOf(Result.success(tagPagingDataOf(tagList)))
        }

        return TagFinishedListViewModel(
            savedStateHandle = savedStateHandle,
            pageFinishedTagUseCase = pageFinishedTagUseCase,
            finishTagUseCase = mockk(relaxed = true),
            restartTagUseCase = mockk(relaxed = true),
            deleteTagUseCase = mockk(relaxed = true),
            restoreTagUseCase = mockk(relaxed = true),
        )
    }

    // 시스템이 앱을 정리하면 SavedStateHandle도 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
    private fun SavedStateHandle.restored(): SavedStateHandle = SavedStateHandle(keys().associateWith { key -> get<Any?>(key) })

    private fun finishedTag(title: String): Tag =
        Arb
            .tag()
            .next()
            .copy(
                detail = Arb.tagDetail().next().copy(emoji = "", title = title),
                isFinished = true,
                isDeleted = false,
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            )

    private companion object {
        private const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
        private const val TAG_COUNT = 60
        private const val SCROLL_INDEX = 50
        private const val DEFAULT_SORT_DESCRIPTION = "List sort"
        private const val DEFAULT_SORT_SHEET_TITLE = "Sort"
        private const val DEFAULT_TITLE_SORT = "Title"
        private const val DEFAULT_RECENTLY_UPDATED_SORT = "Recently updated"
    }
}
