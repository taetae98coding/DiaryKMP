package io.github.taetae98coding.diary.feature.memo.ui.contact

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.dialog.rememberDiaryPickerSearchFieldState
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.feature.memo.ui.add.screenTestRealViewModel
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
class MemoContactPickerDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-ba378d6e-8302-4639-a7a3-d23d69d91861 목록에 연락처의 이름과 전화번호, 선택 여부를 함께 표시한다`() {
        val selectedContact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val unselectedContact = testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER)
        composeRule.setMemoContactPickerDialog(
            contactList = listOf(selectedContact, unselectedContact),
            uiState = MemoContactInputUiState(selectedContactList = listOf(selectedContact)),
        )
        composeRule.awaitContactPickerRows()

        composeRule.contactDialogNodeWithText(FIRST_CONTACT_NAME).assertExists()
        composeRule.contactDialogNodeWithText(FIRST_CONTACT_PHONE_NUMBER).assertExists()
        composeRule.contactDialogNodeWithText(SECOND_CONTACT_NAME).assertExists()
        composeRule.contactDialogNodeWithText(SECOND_CONTACT_PHONE_NUMBER).assertExists()
        composeRule.onAllNodes(isToggleable() and hasAnyAncestor(isDialog())).onFirst().assertIsOn()
        composeRule.onAllNodes(isToggleable() and hasAnyAncestor(isDialog())).onLast().assertIsOff()
    }

    @Test
    fun `TC-d8a15eeb-4fbb-4b78-b513-cce7e71db76b 목록에서 연락처를 선택하면 선택 행동을 즉시 전달한다`() {
        val contact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val selectedIdList = mutableListOf<Uuid>()
        val unselectedIdList = mutableListOf<Uuid>()
        composeRule.setMemoContactPickerDialog(
            contactList = listOf(contact),
            onContactSelect = selectedIdList::add,
            onContactUnselect = unselectedIdList::add,
        )
        composeRule.awaitContactPickerRows()

        composeRule.contactDialogNodeWithText(FIRST_CONTACT_NAME).performClick()

        selectedIdList shouldBe listOf(contact.contact.id)
        unselectedIdList shouldBe emptyList()
    }

    @Test
    fun `TC-58e3a6fc-fec5-48dd-ae63-a332532ae678 목록에서 선택을 해제하면 해제 행동을 즉시 전달한다`() {
        val contact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val selectedIdList = mutableListOf<Uuid>()
        val unselectedIdList = mutableListOf<Uuid>()
        composeRule.setMemoContactPickerDialog(
            contactList = listOf(contact),
            uiState = MemoContactInputUiState(selectedContactList = listOf(contact)),
            onContactSelect = selectedIdList::add,
            onContactUnselect = unselectedIdList::add,
        )
        composeRule.awaitContactPickerRows()

        composeRule.contactDialogNodeWithText(FIRST_CONTACT_NAME).performClick()

        unselectedIdList shouldBe listOf(contact.contact.id)
        selectedIdList shouldBe emptyList()
    }

    @Test
    fun `TC-769ad661-33e0-4e96-933f-49a4fd7f3651 목록의 연락처는 전달된 이름 오름차순으로 표시된다`() {
        val firstContact = testContact(name = APPLE_CONTACT_TITLE, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val lastContact = testContact(name = ZEBRA_CONTACT_TITLE, phoneNumber = SECOND_CONTACT_PHONE_NUMBER)
        composeRule.setMemoContactPickerDialog(contactList = listOf(firstContact, lastContact))
        composeRule.awaitContactPickerRows()

        val firstTop = composeRule.contactDialogNodeWithText(APPLE_CONTACT_TITLE).getUnclippedBoundsInRoot().top
        val lastTop = composeRule.contactDialogNodeWithText(ZEBRA_CONTACT_TITLE).getUnclippedBoundsInRoot().top

        firstTop shouldBeLessThan lastTop
    }

    @Test
    fun `TC-3b34c6ab-ed8f-412e-a588-f39f240fd4dd 목록의 연락처를 눌러도 상세 이동을 요청하지 않는다`() {
        val contact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val selectedIdList = mutableListOf<Uuid>()
        composeRule.setMemoContactPickerDialog(contactList = listOf(contact), onContactSelect = selectedIdList::add)
        composeRule.awaitContactPickerRows()

        composeRule
            .onAllNodes(hasContactClickLabel(DEFAULT_CONTACT_DETAIL_ACTION) and hasAnyAncestor(isDialog()))
            .assertCountEquals(0)
        composeRule.contactDialogNodeWithText(FIRST_CONTACT_NAME).performClick()

        selectedIdList shouldBe listOf(contact.contact.id)
    }

    @Test
    fun `전화번호가 없는 연락처의 이름은 항목의 세로 가운데에 놓인다`() {
        composeRule.setMemoContactPickerDialog(contactList = listOf(testContact(name = FIRST_CONTACT_NAME)))
        composeRule.awaitContactPickerRows()

        val rowBounds = composeRule.onNode(isToggleable() and hasAnyAncestor(isDialog())).getUnclippedBoundsInRoot()
        val nameBounds = composeRule.onNode(hasText(FIRST_CONTACT_NAME) and hasAnyAncestor(isDialog()), useUnmergedTree = true).getUnclippedBoundsInRoot()

        nameBounds.centerY() shouldBe (rowBounds.centerY() plusOrMinus CENTER_TOLERANCE)
    }

    @Test
    fun `목록에 확인 버튼을 두지 않는다`() {
        composeRule.setMemoContactPickerDialog(contactList = listOf(testContact(name = FIRST_CONTACT_NAME)))
        composeRule.awaitContactPickerRows()

        composeRule.contactDialogNodeWithText(DEFAULT_CONFIRM_LABEL).assertDoesNotExist()
    }

    @Test
    fun `기본 환경에서 연락처 선택 목록의 문구를 표시한다`() {
        composeRule.setMemoContactPickerDialog()

        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertExists()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).assertExists()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_SEARCH_PLACEHOLDER).assertExists()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 환경에서 연락처 선택 목록의 문구를 표시한다`() {
        composeRule.setMemoContactPickerDialog()

        composeRule.contactDialogNodeWithText(KOREAN_CONTACT_PICKER_TITLE).assertExists()
        composeRule.contactDialogNodeWithText(KOREAN_CONTACT_PICKER_ADD_LABEL).assertExists()
        composeRule.contactDialogNodeWithText(KOREAN_CONTACT_PICKER_SEARCH_PLACEHOLDER).assertExists()
    }

    public companion object {
        private const val APPLE_CONTACT_TITLE = "AppleContact"
        private const val ZEBRA_CONTACT_TITLE = "ZebraContact"
        private const val DEFAULT_CONFIRM_LABEL = "Confirm"
    }
}

@RunWith(RobolectricTestRunner::class)
class MemoContactPickerDialogAddTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-8c717f34-2c22-46fc-86f8-a7da737cf4a2 나타낼 연락처가 없어도 연락처 추가 항목을 표시한다`() {
        composeRule.setMemoContactPickerDialog(contactList = emptyList())

        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).assertExists()
    }

    @Test
    fun `TC-8c717f34-2c22-46fc-86f8-a7da737cf4a2 나타낼 연락처가 여러 개여도 연락처 추가 항목을 표시한다`() {
        composeRule.setMemoContactPickerDialog(contactList = listOf(testContact(name = FIRST_CONTACT_NAME), testContact(name = SECOND_CONTACT_NAME)))
        composeRule.awaitContactPickerRows()

        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).assertExists()
    }

    @Test
    fun `TC-7dfed0a2-9d1d-45e6-a8d4-0229360d0c18 연락처 추가 항목을 누르면 연락처 추가 행동만 전달한다`() {
        var contactAddCount = 0
        val selectedIdList = mutableListOf<Uuid>()
        composeRule.setMemoContactPickerDialog(
            contactList = listOf(testContact(name = FIRST_CONTACT_NAME), testContact(name = SECOND_CONTACT_NAME)),
            onContactSelect = selectedIdList::add,
            onContactAdd = { contactAddCount += 1 },
        )
        composeRule.awaitContactPickerRows()

        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).performClick()

        contactAddCount shouldBe 1
        selectedIdList shouldBe emptyList()
    }

    @Test
    fun `TC-7dfed0a2-9d1d-45e6-a8d4-0229360d0c18 선택할 연락처가 없어도 연락처 추가 항목을 누르면 목록이 닫히고 추가 행동을 전달한다`() {
        var contactAddCount = 0
        composeRule.setMemoContactPickerDialogHost(
            contactList = emptyList(),
            onContactAdd = { contactAddCount += 1 },
        )
        composeRule.waitForIdle()

        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).performClick()

        contactAddCount shouldBe 1
        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-6e297fd3-569e-4470-a09c-1942b49371ae 목록에서 여러 연락처를 차례로 누르면 누른 연락처가 모두 선택 상태로 표시된다`() {
        val firstContact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val secondContact = testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER)
        val viewModel = screenTestRealViewModel(contactList = listOf(firstContact, secondContact)).contactViewModel
        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            DiaryTheme {
                MemoContactPickerDialog(
                    searchFieldState = rememberDiaryPickerSearchFieldState(initialText = ""),
                    contactPagingItems = viewModel.contactPagingData.collectAsLazyPagingItems(),
                    uiStateProvider = { uiState },
                    onDismissRequest = {},
                    onEvent = { event ->
                        when (event) {
                            is MemoContactPickerEvent.Select -> viewModel.selectContact(contactId = event.id)
                            is MemoContactPickerEvent.Unselect -> viewModel.unselectContact(contactId = event.id)
                            else -> Unit
                        }
                    },
                )
            }
        }
        composeRule.awaitContactPickerRows()

        composeRule.contactDialogNodeWithText(FIRST_CONTACT_NAME).performClick()
        composeRule.waitForIdle()
        composeRule.contactDialogNodeWithText(SECOND_CONTACT_NAME).performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodes(isToggleable() and hasAnyAncestor(isDialog())).onFirst().assertIsOn()
        composeRule.onAllNodes(isToggleable() and hasAnyAncestor(isDialog())).onLast().assertIsOn()
        viewModel.currentSelection().contactIdSet shouldBe setOf(firstContact.contact.id, secondContact.contact.id)
    }

    @Test
    fun `연락처 추가 항목에 연락처 추가 동작 이름을 제공한다`() {
        composeRule.setMemoContactPickerDialog()

        composeRule
            .onAllNodes(hasContactClickLabel(DEFAULT_CONTACT_PICKER_ADD_LABEL) and hasAnyAncestor(isDialog()))
            .assertCountEquals(1)
    }
}

private const val CENTER_TOLERANCE: Float = 1F

private fun DpRect.centerY(): Float = ((top + bottom) / 2).value
