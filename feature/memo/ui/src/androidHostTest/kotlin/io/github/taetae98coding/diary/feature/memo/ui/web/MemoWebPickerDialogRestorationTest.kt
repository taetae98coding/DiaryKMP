package io.github.taetae98coding.diary.feature.memo.ui.web

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.dialog.DIARY_PAGING_PICKER_LIST_TEST_TAG
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MemoWebPickerDialogRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-cb025772-1b2e-4d59-809d-68784b8cc970 화면이 회전해도 열려 있는 목록의 검색어와 좁힌 결과가 유지된다`() {
        val matchedWeb = testWeb(title = WIKI_WEB_TITLE, url = WIKI_WEB_URL)
        val otherWeb = testWeb(title = DOCS_WEB_TITLE, url = DOCS_WEB_URL)
        val webPagingDataFlow = MutableStateFlow(webPagingDataOf(listOf(matchedWeb, otherWeb)))
        val queryList = mutableListOf<String>()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                MemoWebPickerDialogHost(
                    dialogState = rememberDialogState(initialVisible = true),
                    onEvent = { event ->
                        if (event is MemoWebPickerEvent.ChangeQuery) {
                            queryList += event.query
                            val narrowedList = if (event.query.isEmpty()) listOf(matchedWeb, otherWeb) else listOf(matchedWeb)
                            webPagingDataFlow.value = webPagingDataOf(narrowedList)
                        }
                    },
                    webPagingItems = webPagingDataFlow.collectAsLazyPagingItems(),
                )
            }
        }
        composeRule.webDialogSearchField().performTextInput(SEARCH_QUERY)
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        queryList.last() shouldBe SEARCH_QUERY
        // 재생성은 목록을 닫는 것이 아니므로 빈 검색어를 보고하지 않는다. 목록을 열 때 보고한 한 번만 있어야 한다.
        queryList.count { query -> query.isEmpty() } shouldBe 1
        composeRule.webDialogNodeWithText(SEARCH_QUERY).assertExists()
        composeRule.awaitWebPickerRows()
        // 제목은 검색 입력의 값과 겹칠 수 있으므로 목록 항목은 URL로 가려 확인한다.
        composeRule.webDialogNodeWithText(WIKI_WEB_URL).assertExists()
        composeRule.webDialogNodeWithText(DOCS_WEB_URL).assertDoesNotExist()
    }

    @Test
    fun `TC-68a28efc-f931-470c-8905-1b63773a077e 목록이 열린 채 다시 만들어져도 보던 목록 위치가 유지된다`() {
        val webList = List(POSITION_ITEM_COUNT) { index -> testWeb(title = "PositionWeb$index") }
        val webPagingDataFlow = MutableStateFlow(webPagingDataOf(webList))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                MemoWebPickerDialogHost(
                    dialogState = rememberDialogState(initialVisible = true),
                    onEvent = {},
                    webPagingItems = webPagingDataFlow.collectAsLazyPagingItems(),
                )
            }
        }
        composeRule.awaitWebPickerRows()
        val firstUrl = webList.first().detail.url
        val lastUrl = webList.last().detail.url
        composeRule.onNode(hasTestTag(DIARY_PAGING_PICKER_LIST_TEST_TAG)).performScrollToNode(hasText(lastUrl))
        composeRule.waitForIdle()
        composeRule.webDialogNodeWithText(lastUrl).assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = PAGING_TIMEOUT_MILLIS) { composeRule.onAllNodes(hasText(lastUrl)).fetchSemanticsNodes().isNotEmpty() }

        composeRule.webDialogNodeWithText(lastUrl).assertIsDisplayed()
        composeRule.webDialogNodeWithText(firstUrl).assertDoesNotExist()
    }

    public companion object {
        private const val POSITION_ITEM_COUNT = 30
        private const val PAGING_TIMEOUT_MILLIS = 5_000L
        private const val SEARCH_QUERY = "MemoWebRestoredQuery"
    }
}
