package io.github.taetae98coding.diary.feature.memo.ui.contact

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
class MemoContactPickerDialogRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-376cdf7d-d21a-45ef-ba87-d760f31352d5 화면이 회전해도 열려 있는 목록의 검색어와 좁힌 결과가 유지된다`() {
        val matchedContact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val otherContact = testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER)
        val contactPagingDataFlow = MutableStateFlow(contactPagingDataOf(listOf(matchedContact, otherContact)))
        val queryList = mutableListOf<String>()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                MemoContactPickerDialogHost(
                    dialogState = rememberDialogState(initialVisible = true),
                    onEvent = { event ->
                        if (event is MemoContactPickerEvent.ChangeQuery) {
                            queryList += event.query
                            val narrowedList = if (event.query.isEmpty()) listOf(matchedContact, otherContact) else listOf(matchedContact)
                            contactPagingDataFlow.value = contactPagingDataOf(narrowedList)
                        }
                    },
                    contactPagingItems = contactPagingDataFlow.collectAsLazyPagingItems(),
                )
            }
        }
        composeRule.contactDialogSearchField().performTextInput(SEARCH_QUERY)
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        queryList.last() shouldBe SEARCH_QUERY
        // 재생성은 목록을 닫는 것이 아니므로 빈 검색어를 보고하지 않는다. 목록을 열 때 보고한 한 번만 있어야 한다.
        queryList.count { query -> query.isEmpty() } shouldBe 1
        composeRule.contactDialogNodeWithText(SEARCH_QUERY).assertExists()
        composeRule.awaitContactPickerRows()
        // 이름은 검색 입력의 값과 겹칠 수 있으므로 목록 항목은 전화번호로 가려 확인한다.
        composeRule.contactDialogNodeWithText(FIRST_CONTACT_PHONE_NUMBER).assertExists()
        composeRule.contactDialogNodeWithText(SECOND_CONTACT_PHONE_NUMBER).assertDoesNotExist()
    }

    @Test
    fun `TC-a1c4ba0d-d49c-4a95-b9df-950310b5ed9c 목록이 열린 채 다시 만들어져도 보던 목록 위치가 유지된다`() {
        val phoneNumberList = List(POSITION_ITEM_COUNT) { index -> "010-0000-${index.toString().padStart(PHONE_SUFFIX_LENGTH, '0')}" }
        val contactList = phoneNumberList.mapIndexed { index, phoneNumber -> testContact(name = "PositionContact-$index", phoneNumber = phoneNumber) }
        val contactPagingDataFlow = MutableStateFlow(contactPagingDataOf(contactList))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                MemoContactPickerDialogHost(
                    dialogState = rememberDialogState(initialVisible = true),
                    onEvent = {},
                    contactPagingItems = contactPagingDataFlow.collectAsLazyPagingItems(),
                )
            }
        }
        composeRule.awaitContactPickerRows()
        val firstPhoneNumber = phoneNumberList.first()
        val lastPhoneNumber = phoneNumberList.last()
        composeRule.onNode(hasTestTag(DIARY_PAGING_PICKER_LIST_TEST_TAG)).performScrollToNode(hasText(lastPhoneNumber))
        composeRule.waitForIdle()
        composeRule.contactDialogNodeWithText(lastPhoneNumber).assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = PAGING_TIMEOUT_MILLIS) { composeRule.onAllNodes(hasText(lastPhoneNumber)).fetchSemanticsNodes().isNotEmpty() }

        composeRule.contactDialogNodeWithText(lastPhoneNumber).assertIsDisplayed()
        composeRule.contactDialogNodeWithText(firstPhoneNumber).assertDoesNotExist()
    }

    public companion object {
        private const val POSITION_ITEM_COUNT = 30
        private const val PAGING_TIMEOUT_MILLIS = 5_000L
        private const val PHONE_SUFFIX_LENGTH = 4
        private const val SEARCH_QUERY = "MemoContactRestoredQuery"
    }
}
