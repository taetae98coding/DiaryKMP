package io.github.taetae98coding.diary.feature.memo.ui.place

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.dialog.DIARY_PAGING_PICKER_LIST_TEST_TAG
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MemoPlacePickerDialogRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-3b985156-6d49-4742-81f4-be887d8a5413 목록 보기가 열린 채 다시 만들어져도 보던 목록 위치가 유지된다`() {
        val titleList = List(POSITION_ITEM_COUNT) { index -> "PositionPlace$index" }
        val pagingData = placePagingData(titleList.map { title -> testPlace(title = title) })
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                MemoPlacePickerDialogHost(
                    dialogState = rememberDialogState(initialVisible = true),
                    onEvent = {},
                    uiStateProvider = { MemoPlaceInputUiState(isSelectedPlaceLoaded = true) },
                    placePagingItems = pagingData.collectAsLazyPagingItems(),
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = PAGING_TIMEOUT_MILLIS) { composeRule.onAllNodes(hasText(titleList.first())).fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNode(hasTestTag(DIARY_PAGING_PICKER_LIST_TEST_TAG)).performScrollToNode(hasText(titleList.last()))
        composeRule.waitForIdle()
        composeRule.placeDialogNodeWithText(titleList.last()).assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = PAGING_TIMEOUT_MILLIS) { composeRule.onAllNodes(hasText(titleList.last())).fetchSemanticsNodes().isNotEmpty() }

        composeRule.placeDialogNodeWithText(titleList.last()).assertIsDisplayed()
        composeRule.placeDialogNodeWithText(titleList.first()).assertDoesNotExist()
    }

    private companion object {
        private const val POSITION_ITEM_COUNT = 30
        private const val PAGING_TIMEOUT_MILLIS = 5_000L
    }
}
