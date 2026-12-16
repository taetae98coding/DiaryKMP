package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.navigation3.runtime.result.ResultEventBus
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.domain.contact.usecase.GetSelectedContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableContactUseCase
import io.github.taetae98coding.diary.feature.memo.ui.TEST_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.memo.ui.closeDialogByBack
import io.github.taetae98coding.diary.feature.memo.ui.contact.DEFAULT_CONTACT_PICKER_ADD_LABEL
import io.github.taetae98coding.diary.feature.memo.ui.contact.DEFAULT_CONTACT_PICKER_SEARCH_EMPTY_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.contact.DEFAULT_CONTACT_PICKER_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.contact.DEFAULT_CONTACT_SELECT_LABEL
import io.github.taetae98coding.diary.feature.memo.ui.contact.FIRST_CONTACT_NAME
import io.github.taetae98coding.diary.feature.memo.ui.contact.FIRST_CONTACT_PHONE_NUMBER
import io.github.taetae98coding.diary.feature.memo.ui.contact.SECOND_CONTACT_NAME
import io.github.taetae98coding.diary.feature.memo.ui.contact.SECOND_CONTACT_PHONE_NUMBER
import io.github.taetae98coding.diary.feature.memo.ui.contact.awaitContactPickerRows
import io.github.taetae98coding.diary.feature.memo.ui.contact.contactDialogNodeWithText
import io.github.taetae98coding.diary.feature.memo.ui.contact.contactPagingDataOf
import io.github.taetae98coding.diary.feature.memo.ui.contact.contactPickerList
import io.github.taetae98coding.diary.feature.memo.ui.contact.refreshFailedContactPagingData
import io.github.taetae98coding.diary.feature.memo.ui.contact.refreshingContactPagingData
import io.github.taetae98coding.diary.feature.memo.ui.contact.testContact
import io.github.taetae98coding.diary.feature.memo.ui.gemini.screenTestGeminiViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlacePickerMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.sendContactAddedResult
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

private const val FIRST_ADDED_CONTACT_NAME: String = "MemoContactFirstAdded"
private const val SECOND_ADDED_CONTACT_NAME: String = "MemoContactSecondAdded"
private const val CONTACT_TEST_TYPED_TITLE: String = "MemoContactTypedTitle"
private const val CONTACT_TEST_ADD_BUTTON_DESCRIPTION: String = "Add memo"
private const val CONTACT_TEST_PICKER_NAME_PREFIX: String = "MemoContactPicker"
private const val CONTACT_TEST_PICKER_COUNT: Int = 30

private fun ResultEventBus.sendContactAddedResult(
    contact: ContactListItem,
    requestKey: Uuid = TEST_ADD_REQUEST_KEY,
) {
    sendContactAddedResult(id = contact.contact.id, requestKey = requestKey)
}

private fun ComposeContentTestRule.openContactPicker() {
    onNodeWithText(DEFAULT_CONTACT_SELECT_LABEL).performScrollTo().performClick()
    waitForIdle()
}

private fun ComposeContentTestRule.setMemoAddScreenForContact(
    viewModels: MemoAddScreenViewModels,
    navigateToContactAdd: () -> Unit = {},
    navigateToContactDetail: (Uuid) -> Unit = {},
    resultEventBus: ResultEventBus = ResultEventBus(),
) {
    setContent {
        MemoAddScreenTestTheme(resultEventBus = resultEventBus) {
            MemoAddScreen(
                addRequestKey = TEST_ADD_REQUEST_KEY,
                addViewModel = viewModels.viewModel,
                tagViewModel = viewModels.tagViewModel,
                webViewModel = viewModels.webViewModel,
                contactViewModel = viewModels.contactViewModel,
                placeViewModel = viewModels.placeViewModel,
                placeMapViewModel = screenTestPlaceMapViewModel(),
                placePickerMapViewModel = screenTestPlacePickerMapViewModel(),
                geminiViewModel = screenTestGeminiViewModel(),
                navigateUp = {},
                navigateToTagAdd = {},
                navigateToTagDetail = {},
                navigateToWebAdd = {},
                navigateToWebDetail = {},
                navigateToContactAdd = navigateToContactAdd,
                navigateToContactDetail = navigateToContactDetail,
                navigateToPlaceAdd = {},
                navigateToPlaceDetail = {},
                navigateToGeminiSetting = {},
                initialTitle = "",
                initialDescription = "",
                initialDateTime = null,
                componentVisibleProvider = { MemoAddScaffoldComponentVisible() },
                isStandalone = true,
                isEntryFocusRequested = true,
            )
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MemoAddScreenContactTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-ba378d6e-8302-4639-a7a3-d23d69d91861 추가 항목을 누르면 선택할 수 있는 연락처 목록이 열린다`() {
        val contactList = listOf(testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER), testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER))
        var contactAddCount = 0
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = contactList),
            navigateToContactAdd = { contactAddCount += 1 },
        )

        composeRule.openContactPicker()
        composeRule.awaitContactPickerRows()

        contactAddCount shouldBe 0
        composeRule.contactDialogNodeWithText(FIRST_CONTACT_NAME).assertExists()
        composeRule.contactDialogNodeWithText(SECOND_CONTACT_NAME).assertExists()
    }

    @Test
    fun `TC-48dc2878-e69b-4edb-a10a-c730782d7a26 TC-9133bfce-fb60-48f3-b50e-19c52879b177 선택할 수 있는 연락처가 없으면 목록을 연 적이 없어도 첫 누름에 추가 항목이 ContactAdd 이동을 요청한다`() {
        var contactAddCount = 0
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = emptyList()),
            navigateToContactAdd = { contactAddCount += 1 },
        )

        composeRule.openContactPicker()

        contactAddCount shouldBe 1
        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-4bc850f0-04e1-490d-bca1-e5299d7a1d34 목록의 대상을 확인하는 중에는 추가 항목이 목록을 연다`() {
        var contactAddCount = 0
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestViewModel(contactPagingData = MutableStateFlow(refreshingContactPagingData())),
            navigateToContactAdd = { contactAddCount += 1 },
        )

        composeRule.openContactPicker()

        contactAddCount shouldBe 0
        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertExists()
    }

    @Test
    fun `TC-7468b5e8-aafb-4cdf-b63f-cbd10c563375 목록의 대상을 처음 불러오지 못하면 추가 항목이 목록을 연다`() {
        var contactAddCount = 0
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestViewModel(contactPagingData = MutableStateFlow(refreshFailedContactPagingData())),
            navigateToContactAdd = { contactAddCount += 1 },
        )

        composeRule.openContactPicker()

        contactAddCount shouldBe 0
        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertExists()
    }

    @Test
    fun `TC-7468b5e8-aafb-4cdf-b63f-cbd10c563375 연락처 조회 기능이 실패해도 추가 항목이 목록을 연다`() {
        val pageMemoSelectableContactUseCase = mockk<PageMemoSelectableContactUseCase>()
        every { pageMemoSelectableContactUseCase(parameter = any()) } returns MutableStateFlow(Result.failure(IllegalStateException("page failed")))
        val getSelectedContactUseCase = mockk<GetSelectedContactUseCase>()
        every { getSelectedContactUseCase(parameter = any()) } returns MutableStateFlow(Result.success(emptyList()))
        var contactAddCount = 0
        composeRule.setMemoAddScreenForContact(
            viewModels =
                screenTestRealViewModel().copy(
                    contactViewModel =
                        MemoAddContactViewModel(
                            savedStateHandle = SavedStateHandle(),
                            initialContactId = null,
                            pageMemoSelectableContactUseCase = pageMemoSelectableContactUseCase,
                            getSelectedContactUseCase = getSelectedContactUseCase,
                        ),
                ),
            navigateToContactAdd = { contactAddCount += 1 },
        )
        composeRule.waitForIdle()

        composeRule.openContactPicker()

        contactAddCount shouldBe 0
        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertExists()
    }

    @Test
    fun `TC-e391cd0b-84df-4b61-8b0d-e01359f7ed7c 처음 불러오지 못한 채 연 목록에는 오류 안내나 재시도 동작이 없다`() {
        composeRule.setMemoAddScreenForContact(viewModels = screenTestViewModel(contactPagingData = MutableStateFlow(refreshFailedContactPagingData())))

        composeRule.openContactPicker()

        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertExists()
        // 오류 안내나 재시도 항목이 없으므로 목록 영역에는 아무 항목도 없다.
        composeRule
            .contactPickerList()
            .fetchSemanticsNode()
            .children
            .shouldBeEmpty()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_SEARCH_EMPTY_TITLE).assertDoesNotExist()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).assertExists()
    }

    @Test
    fun `TC-a68a0a0f-53e6-49d9-bf55-e0d70b4b88ce 확인 중에 연 목록이 대상 없음으로 확정되면 목록 영역이 비어 있는 채로 유지된다`() {
        val contactPagingData = MutableStateFlow(refreshingContactPagingData())
        composeRule.setMemoAddScreenForContact(viewModels = screenTestViewModel(contactPagingData = contactPagingData))
        composeRule.openContactPicker()

        contactPagingData.value = contactPagingDataOf(emptyList())
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertExists()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_SEARCH_EMPTY_TITLE).assertDoesNotExist()
        composeRule.onAllNodes(isToggleable() and hasAnyAncestor(isDialog())).assertCountEquals(0)
    }

    @Test
    fun `TC-d8a15eeb-4fbb-4b78-b513-cce7e71db76b 목록에서 고른 연락처가 연락처 입력의 칩으로 나타난다`() {
        val contact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        composeRule.setMemoAddScreenForContact(viewModels = screenTestRealViewModel(contactList = listOf(contact)))

        composeRule.selectContact(name = FIRST_CONTACT_NAME)

        composeRule.onNodeWithText(FIRST_CONTACT_NAME).assertExists()
    }

    @Test
    fun `TC-8bc7e7d0-9705-4bf2-ad5b-c7233fa2d634 ContactDetail 메모 탭에서 진입하면 대상 연락처가 연락처 입력에 선택되어 있다`() {
        val contact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(initialContactId = contact.contact.id, contactList = listOf(contact)),
        )

        composeRule.onNodeWithText(FIRST_CONTACT_NAME).assertExists()
    }

    @Test
    fun `TC-56b19a4e-785f-4f8f-973f-f0f08e51b03d 목록을 닫아도 반영한 선택이 유지된다`() {
        val contactList = listOf(testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER), testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER))
        composeRule.setMemoAddScreenForContact(viewModels = screenTestRealViewModel(contactList = contactList))

        composeRule.selectContact(name = FIRST_CONTACT_NAME)

        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(FIRST_CONTACT_NAME).assertExists()
        composeRule.onNodeWithText(SECOND_CONTACT_NAME).assertDoesNotExist()
    }

    @Test
    fun `TC-7dfed0a2-9d1d-45e6-a8d4-0229360d0c18 목록의 연락처 추가 항목을 누르면 목록이 닫히고 ContactAdd 이동을 요청한다`() {
        val contactList = listOf(testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER))
        var contactAddCount = 0
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = contactList),
            navigateToContactAdd = { contactAddCount += 1 },
        )

        composeRule.openContactPicker()
        composeRule.awaitContactPickerRows()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).performClick()
        composeRule.waitForIdle()

        contactAddCount shouldBe 1
        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-0a6954ce-f95b-4641-b63d-097225cc9cd3 연락처 칩을 누르면 ContactDetail 이동을 요청한다`() {
        val contact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val clickedIdList = mutableListOf<Uuid>()
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = listOf(contact)),
            navigateToContactDetail = { id -> clickedIdList += id },
        )
        composeRule.selectContact(name = FIRST_CONTACT_NAME)

        composeRule.onNodeWithText(FIRST_CONTACT_NAME).performScrollTo().performClick()
        composeRule.waitForIdle()

        clickedIdList shouldBe listOf(contact.contact.id)
    }

    @Test
    fun `TC-cfd14961-61f9-4a24-9f2e-ed1def813931 연락처를 선택하는 것만으로는 저장된 메모가 바뀌지 않는다`() {
        val contact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val addMemoUseCase = mockk<AddMemoUseCase>()
        composeRule.setMemoAddScreenForContact(viewModels = screenTestRealViewModel(contactList = listOf(contact), addMemoUseCase = addMemoUseCase))

        composeRule.selectContact(name = FIRST_CONTACT_NAME)

        coVerify(exactly = 0) { addMemoUseCase(any<AddMemoUseCase.Parameter>()) }
    }

    @Test
    fun `TC-20ea4669-e372-4285-ae2e-083db592c8ab 추가에 성공해도 선택한 연락처가 유지된다`() {
        val contact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val addMemoUseCase = mockk<AddMemoUseCase>()
        coEvery { addMemoUseCase(any<AddMemoUseCase.Parameter>()) } returns Result.success(Uuid.random())
        composeRule.setMemoAddScreenForContact(viewModels = screenTestRealViewModel(contactList = listOf(contact), addMemoUseCase = addMemoUseCase))
        composeRule.selectContact(name = FIRST_CONTACT_NAME)
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(CONTACT_TEST_TYPED_TITLE)

        composeRule.onNodeWithContentDescription(CONTACT_TEST_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 1) { addMemoUseCase(any<AddMemoUseCase.Parameter>()) }
        composeRule.onNodeWithText(FIRST_CONTACT_NAME).performScrollTo().assertExists()
    }

    @Test
    fun `TC-3d0d07dc-b073-40e0-9818-8b803d3c95b5 목록을 닫았다가 다시 열면 앞부분부터 나타난다`() {
        val contactList =
            List(CONTACT_TEST_PICKER_COUNT) { index ->
                testContact(name = "$CONTACT_TEST_PICKER_NAME_PREFIX${index.toString().padStart(length = 3, padChar = '0')}")
            }
        composeRule.setMemoAddScreenForContact(viewModels = screenTestRealViewModel(contactList = contactList))

        composeRule.openContactPicker()
        composeRule.awaitContactPickerRows()
        composeRule.contactPickerList().performScrollToIndex(contactList.lastIndex)
        composeRule.waitForIdle()
        composeRule
            .contactDialogNodeWithText(
                contactList
                    .first()
                    .contact.detail.name,
            ).assertIsNotDisplayed()

        composeRule.closeDialogByBack()
        composeRule.openContactPicker()
        composeRule.awaitContactPickerRows()

        composeRule
            .contactDialogNodeWithText(
                contactList
                    .first()
                    .contact.detail.name,
            ).assertIsDisplayed()
    }

    @Test
    fun `TC-8c717f34-2c22-46fc-86f8-a7da737cf4a2 목록을 끝까지 확인해도 연락처 추가 항목을 표시한다`() {
        val contactList =
            List(CONTACT_TEST_PICKER_COUNT) { index ->
                testContact(name = "$CONTACT_TEST_PICKER_NAME_PREFIX${index.toString().padStart(length = 3, padChar = '0')}")
            }
        composeRule.setMemoAddScreenForContact(viewModels = screenTestRealViewModel(contactList = contactList))

        composeRule.openContactPicker()
        composeRule.awaitContactPickerRows()
        composeRule.contactPickerList().performScrollToIndex(contactList.lastIndex)
        composeRule.waitForIdle()

        composeRule
            .contactDialogNodeWithText(
                contactList
                    .last()
                    .contact.detail.name,
            ).assertIsDisplayed()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).assertIsDisplayed()
    }

    private fun ComposeContentTestRule.selectContact(name: String) {
        openContactPicker()
        awaitContactPickerRows()
        contactDialogNodeWithText(name).performClick()
        closeDialogByBack()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MemoAddScreenContactAddedResultTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-18cfb8be-c945-4946-93b3-abaea3ebbfba ContactAdd 화면에서 추가한 연락처 하나가 돌아왔을 때 선택된다`() {
        val selectedContact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val addedContact = testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER)
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = listOf(selectedContact, addedContact)),
            resultEventBus = resultEventBus,
        )
        composeRule.selectContact(name = FIRST_CONTACT_NAME)

        resultEventBus.sendContactAddedResult(addedContact)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(FIRST_CONTACT_NAME).assertExists()
        composeRule.onNodeWithText(SECOND_CONTACT_NAME).assertExists()
    }

    @Test
    fun `TC-18cfb8be-c945-4946-93b3-abaea3ebbfba ContactAdd 화면에서 추가한 연락처 여러 개가 돌아왔을 때 모두 선택된다`() {
        val selectedContact = testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER)
        val firstAddedContact = testContact(name = FIRST_ADDED_CONTACT_NAME)
        val secondAddedContact = testContact(name = SECOND_ADDED_CONTACT_NAME)
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = listOf(selectedContact, firstAddedContact, secondAddedContact)),
            resultEventBus = resultEventBus,
        )
        composeRule.selectContact(name = FIRST_CONTACT_NAME)

        resultEventBus.sendContactAddedResult(firstAddedContact)
        resultEventBus.sendContactAddedResult(secondAddedContact)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(FIRST_CONTACT_NAME).assertExists()
        composeRule.onNodeWithText(FIRST_ADDED_CONTACT_NAME).assertExists()
        composeRule.onNodeWithText(SECOND_ADDED_CONTACT_NAME).assertExists()
    }

    @Test
    fun `TC-94531513-55c5-4792-82ca-4b8e28c5e371 연락처를 하나도 추가하지 않고 돌아오면 선택이 그대로 유지된다`() {
        val contactList = listOf(testContact(name = FIRST_CONTACT_NAME, phoneNumber = FIRST_CONTACT_PHONE_NUMBER), testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER))
        var contactAddCount = 0
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = contactList),
            navigateToContactAdd = { contactAddCount += 1 },
        )
        composeRule.selectContact(name = FIRST_CONTACT_NAME)

        composeRule.openContactPicker()
        composeRule.awaitContactPickerRows()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).performClick()
        composeRule.waitForIdle()

        contactAddCount shouldBe 1
        composeRule.onNodeWithText(FIRST_CONTACT_NAME).assertExists()
        composeRule.onNodeWithText(SECOND_CONTACT_NAME).assertDoesNotExist()
    }

    @Test
    fun `TC-975e98de-a265-4085-9cdd-78577a96790a ContactAdd 화면에서 돌아와도 연락처 선택 목록이 저절로 열리지 않는다`() {
        val addedContact = testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER)
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = listOf(addedContact)),
            resultEventBus = resultEventBus,
        )
        composeRule.openContactPicker()
        composeRule.awaitContactPickerRows()
        composeRule.contactDialogNodeWithText(DEFAULT_CONTACT_PICKER_ADD_LABEL).performClick()
        composeRule.waitForIdle()

        resultEventBus.sendContactAddedResult(addedContact)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_CONTACT_PICKER_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(SECOND_CONTACT_NAME).assertIsDisplayed()
    }

    @Test
    fun `TC-3c6a9cc3-e5bc-4f92-9402-cde2099232a8 자동 선택된 연락처의 선택을 해제하면 다시 선택되지 않는다`() {
        val addedContact = testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER)
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = listOf(addedContact)),
            resultEventBus = resultEventBus,
        )
        resultEventBus.sendContactAddedResult(addedContact)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(SECOND_CONTACT_NAME).assertExists()

        composeRule.selectContact(name = SECOND_CONTACT_NAME)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SECOND_CONTACT_NAME).assertDoesNotExist()
    }

    @Test
    fun `TC-5abc5aa2-d43c-42d2-b0eb-d8f89cd03a13 이 입력에서 이동하지 않은 ContactAdd 화면의 연락처는 자동 선택되지 않는다`() {
        val addedContact = testContact(name = SECOND_CONTACT_NAME, phoneNumber = SECOND_CONTACT_PHONE_NUMBER)
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForContact(
            viewModels = screenTestRealViewModel(contactList = listOf(addedContact)),
            resultEventBus = resultEventBus,
        )

        resultEventBus.sendContactAddedResult(addedContact, requestKey = OTHER_ADD_REQUEST_KEY)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SECOND_CONTACT_NAME).assertDoesNotExist()
    }

    private fun ComposeContentTestRule.selectContact(name: String) {
        openContactPicker()
        awaitContactPickerRows()
        contactDialogNodeWithText(name).performClick()
        closeDialogByBack()
    }
}
