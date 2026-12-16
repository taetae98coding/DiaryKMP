@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.contact.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.navigation3.ui.NavDisplay
import androidx.paging.PagingData
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import io.github.taetae98coding.diary.compose.contact.CONTACT_CARD_TEST_TAG
import io.github.taetae98coding.diary.compose.core.scene.ListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.LocalListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.rememberDiaryListDetailSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.testing.refreshableList
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.testing.viewmodel.TestViewModelFactory
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.contact.Contact
import io.github.taetae98coding.diary.core.model.contact.ContactFilterExistence
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.core.testing.contact.toListItem
import io.github.taetae98coding.diary.feature.contact.api.ContactAddNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactDetailNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactHomeNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.contact.ui.add.ContactAddEffect
import io.github.taetae98coding.diary.feature.contact.ui.add.ContactAddViewModel
import io.github.taetae98coding.diary.feature.contact.ui.add.DEFAULT_BIRTHDAY_NOT_SET
import io.github.taetae98coding.diary.feature.contact.ui.add.INPUT_COUNT_WITHOUT_PHONE_NUMBER
import io.github.taetae98coding.diary.feature.contact.ui.add.TYPED_FIRST_PHONE_NUMBER
import io.github.taetae98coding.diary.feature.contact.ui.add.TYPED_FOOT_SIZE
import io.github.taetae98coding.diary.feature.contact.ui.add.TYPED_HEIGHT
import io.github.taetae98coding.diary.feature.contact.ui.add.addPhoneNumberRow
import io.github.taetae98coding.diary.feature.contact.ui.add.birthYearInput
import io.github.taetae98coding.diary.feature.contact.ui.add.descriptionInput
import io.github.taetae98coding.diary.feature.contact.ui.add.effectViewModel
import io.github.taetae98coding.diary.feature.contact.ui.add.footSizeInput
import io.github.taetae98coding.diary.feature.contact.ui.add.heightInput
import io.github.taetae98coding.diary.feature.contact.ui.add.hometownInput
import io.github.taetae98coding.diary.feature.contact.ui.add.howWeMetInput
import io.github.taetae98coding.diary.feature.contact.ui.add.inputCount
import io.github.taetae98coding.diary.feature.contact.ui.add.nameInput
import io.github.taetae98coding.diary.feature.contact.ui.add.phoneNumberInput
import io.github.taetae98coding.diary.feature.contact.ui.add.screenTestViewModel
import io.github.taetae98coding.diary.feature.contact.ui.add.selectBirthday
import io.github.taetae98coding.diary.feature.contact.ui.add.today
import io.github.taetae98coding.diary.feature.contact.ui.add.todayDisplayText
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailEffect
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailUiState
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailViewModel
import io.github.taetae98coding.diary.feature.contact.ui.detail.DEFAULT_MEMO_ADD_DESCRIPTION
import io.github.taetae98coding.diary.feature.contact.ui.detail.DEFAULT_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.contact.ui.detail.memo.ContactDetailMemoViewModel
import io.github.taetae98coding.diary.feature.contact.ui.detail.selectContactDetailTab
import io.github.taetae98coding.diary.feature.contact.ui.detail.testContentSharerFactory
import io.github.taetae98coding.diary.feature.contact.ui.home.ContactHomeFilterUiState
import io.github.taetae98coding.diary.feature.contact.ui.home.ContactHomeViewModel
import io.github.taetae98coding.diary.feature.contact.ui.home.contactPagingDataOf
import io.github.taetae98coding.diary.feature.contact.ui.home.testContact
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoDetailNavKey
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

// 선택한 연락처가 없을 때의 연락처 추가는 목록과 상세를 함께 표시할 때만 상세 영역에 놓이므로, 두 영역을 함께 표시하는 너비의 NavDisplay 위에서 검증한다.
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h1600dp")
class ContactListDetailPlaceholderTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val viewModelList = mutableListOf<ContactAddViewModel>()
    private val backStack = NavBackStack<ScreenNavKey>(MoreNavKey, ContactHomeNavKey)
    private var homeContactList: List<Contact> = emptyList()
    private val homeViewModelList = mutableListOf<ContactHomeViewModel>()
    private var contactAddViewModelFactory: () -> ContactAddViewModel = { screenTestViewModel() }
    private var launchCount by mutableIntStateOf(0)

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-b213b4ae-f0d3-4b51-b29a-c4a9f6c1393a 더보기로 돌아갔다가 다시 진입하면 상세 영역의 연락처 추가는 입력이 모두 비어 있는 상태로 시작한다`() {
        val input = placeholderInput()
        setPlaceholderNavDisplay()
        composeRule.fillPlaceholder(input = input)

        composeRule.runOnIdle { backStack.removeLastOrNull() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MORE_CONTENT).assertExists()
        composeRule.runOnIdle { backStack.add(ContactHomeNavKey) }
        composeRule.waitForIdle()

        composeRule.nameInput().assert(hasText(""))
        composeRule.descriptionInput().assert(hasText(""))
        composeRule.heightInput().assert(hasText(""))
        composeRule.footSizeInput().assert(hasText(""))
        composeRule.birthYearInput().assert(hasText(""))
        composeRule.hometownInput().assert(hasText(""))
        composeRule.howWeMetInput().assert(hasText(""))
        composeRule.inputCount() shouldBe INPUT_COUNT_WITHOUT_PHONE_NUMBER
        composeRule.onAllNodesWithText(DEFAULT_BIRTHDAY_NOT_SET).onFirst().assertExists()
        viewModelList shouldHaveSize 2
    }

    @Test
    fun `TC-f58cc5cd-1fb4-443d-81cd-62b7e7f00561 배치를 떠나기 전에는 상세 영역에서 연락처 상세를 보고 돌아와도 연락처 추가의 입력이 남는다`() {
        assertPlaceholderRetained(routeList = listOf(ContactDetailNavKey(id = Arb.kotlinUuid().next())))
    }

    @Test
    fun `TC-f58cc5cd-1fb4-443d-81cd-62b7e7f00561 배치를 떠나기 전에는 연락처 상세의 메모 탭에서 연 메모 추가에 다녀와도 연락처 추가의 입력이 남는다`() {
        val contactId = Arb.kotlinUuid().next()

        assertPlaceholderRetained(routeList = listOf(ContactDetailNavKey(id = contactId), MemoAddNavKey(initialContactId = contactId)))
    }

    @Test
    fun `TC-f58cc5cd-1fb4-443d-81cd-62b7e7f00561 배치를 떠나기 전에는 연락처 상세의 메모 탭에서 연 메모 상세에 다녀와도 연락처 추가의 입력이 남는다`() {
        val contactId = Arb.kotlinUuid().next()

        assertPlaceholderRetained(routeList = listOf(ContactDetailNavKey(id = contactId), MemoDetailNavKey(id = Arb.kotlinUuid().next())))
    }

    @Test
    fun `TC-f58cc5cd-1fb4-443d-81cd-62b7e7f00561 배치를 떠나기 전에는 연락처 상세의 메모 탭에서 연 완료된 메모 목록에 다녀와도 연락처 추가의 입력이 남는다`() {
        val contactId = Arb.kotlinUuid().next()

        assertPlaceholderRetained(routeList = listOf(ContactDetailNavKey(id = contactId), ContactMemoFinishedListNavKey(contactId = contactId)))
    }

    @Test
    fun `TC-98bc4000-3784-4ca8-97c9-868f762e3a89 연락처 상세가 놓인 동안 목록에서 연 연락처 추가는 빈 입력으로 시작한다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.fillPlaceholder(input = placeholderInput())
        composeRule.onNodeWithTag(CONTACT_CARD_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertExists()

        composeRule.clickListAddButton()
        composeRule.assertContactAddIsEmpty()

        composeRule.nameInput().performTextInput(placeholderInput().name)
        composeRule.runOnIdle { backStack.removeLastOrNull() }
        composeRule.waitForIdle()
        composeRule.clickListAddButton()

        composeRule.assertContactAddIsEmpty()
        // 연락처 추가를 열 때마다 entry별 저장소에 새 ViewModel이 만들어진다. 선택 전 연락처 추가의 것까지 셋이다.
        viewModelList shouldHaveSize 3
    }

    @Test
    fun `TC-8b80e822-ecdc-4543-844b-2ae939ad7ca8 상세 영역의 연락처에서 뒤로가면 연락처 추가로 되돌아간다`() {
        val input = placeholderInput()
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.fillPlaceholder(input = input)
        composeRule.onNodeWithTag(CONTACT_CARD_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertExists()

        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey)
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertDoesNotExist()
        composeRule.onNodeWithTag(CONTACT_CARD_TEST_TAG).assertExists()
        composeRule.nameInput().assert(hasText(input.name))
    }

    @Test
    fun `TC-668d66ed-9862-44b6-8579-50eb62311a78 연락처 상세가 놓인 동안 연 연락처 추가에서 뒤로가면 그 연락처의 상세로 돌아간다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.onNodeWithTag(CONTACT_CARD_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.clickListAddButton()
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertDoesNotExist()

        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = contact.id))
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertExists()
        composeRule.onNodeWithTag(CONTACT_CARD_TEST_TAG).assertExists()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `TC-43da9f5e-8117-46fb-97a2-b6ca84b6646f TC-30c224c0-5647-48ba-982a-ad8768477e20 넓은 창에서는 목록과 선택 전 연락처 추가를 함께 표시한다`() {
        val contact = listedContact()

        setContactNavDisplay(contactList = listOf(contact))

        composeRule.onNode(contactCard(contact)).assertIsDisplayed()
        composeRule.nameInput().assertIsDisplayed()
        composeRule.inputCount() shouldBe INPUT_COUNT_WITHOUT_PHONE_NUMBER
    }

    @Test
    fun `TC-fbd4fcbb-d974-42eb-ba5e-8ad936fcef7b 선택 전 자리의 연락처 추가는 진입할 때 입력 초점을 두지 않는다`() {
        setContactNavDisplay(contactList = listOf(listedContact()))

        composeRule.nameInput().assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction() and isFocused()).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-1d26f4ca-37fa-4c11-a6df-b7a0edc299b6 좁은 창에서는 지금 사용하는 화면만 단독으로 표시한다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))

        composeRule.onNode(contactCard(contact)).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)

        composeRule.clickListAddButton()

        composeRule.nameInput().assertIsDisplayed()
        composeRule.onNode(contactCard(contact)).assertDoesNotExist()
    }

    @Test
    fun `TC-388bebbe-4374-475d-86ee-d24cf0746821 연락처를 선택하면 상세 영역이 그 연락처의 상세로 바뀌고 목록은 유지된다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))

        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(detailContent(id = contact.id)).assertIsDisplayed()
        composeRule.onNode(contactCard(contact)).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `TC-8b80e822-ecdc-4543-844b-2ae939ad7ca8 상세 영역의 연락처를 삭제하면 연락처 추가로 되돌아간다`() {
        val input = placeholderInput()
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact), isProductDetail = true)
        composeRule.fillPlaceholder(input = input)
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_DELETE_CONTACT_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey)
        composeRule.onNode(contactCard(contact)).assertIsDisplayed()
        composeRule.nameInput().assert(hasText(input.name))
    }

    @Test
    fun `TC-c75506f5-54f0-4218-bb5d-abbf26c80202 상세에 열린 연락처를 목록에서 밀어 삭제해도 상세 영역은 그 연락처의 상세로 남는다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertIsDisplayed()

        composeRule.onNode(contactCard(contact)).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        verify(exactly = 1) { homeViewModelList.last().delete(id = contact.id) }
        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = contact.id))
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `TC-9e52f73a-115c-489d-be19-01711819d424 상세가 놓인 동안 다른 연락처를 고르면 상세를 쌓지 않고 바꾼다`() {
        val first = listedContact(prefix = "first")
        val second = listedContact(prefix = "second")
        setContactNavDisplay(contactList = listOf(first, second))
        composeRule.onNode(contactCard(first)).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(contactCard(second)).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = second.id))
        composeRule.onNodeWithText(detailContent(id = second.id)).assertIsDisplayed()
        composeRule.onNodeWithText(detailContent(id = first.id)).assertDoesNotExist()

        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey)
        composeRule.onNodeWithText(detailContent(id = first.id)).assertDoesNotExist()
        composeRule.nameInput().assertIsDisplayed()
    }

    @Test
    fun `TC-00adf068-56a2-4ea5-893c-f78c79d6f27a 선택 전 연락처 추가에서 추가에 성공해도 상세 영역은 연락처 추가로 남는다`() {
        contactAddViewModelFactory = { effectViewModel(effect = ContactAddEffect.AddSucceeded(id = Arb.kotlinUuid().next())) }
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.nameInput().performTextInput(placeholderInput().name)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_CONTACT_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey)
        composeRule.onNodeWithText(DEFAULT_ADD_SUCCEEDED_MESSAGE).assertExists()
        composeRule.onNode(contactCard(contact)).assertIsDisplayed()
        composeRule.assertContactAddIsEmpty()
    }

    @Test
    fun `TC-94e26d85-149b-4e23-88af-e7e81afde43d 더보기로 돌아갔다가 다시 진입하면 상세 선택이 초기화된다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MORE_CONTENT).assertIsDisplayed()
        composeRule.runOnIdle { backStack.add(ContactHomeNavKey) }
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey)
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertDoesNotExist()
        composeRule.nameInput().assertIsDisplayed()
    }

    @Test
    fun `TC-5f06e023-4786-4590-af12-bd9084031688 상세에서 연 연락처 추가가 놓인 동안 다른 연락처를 고르면 추가를 걷어내고 그 상세로 바꾼다`() {
        val first = listedContact(prefix = "first")
        val second = listedContact(prefix = "second")
        val typedName = placeholderInput().name
        setContactNavDisplay(contactList = listOf(first, second))
        composeRule.onNode(contactCard(first)).performClick()
        composeRule.waitForIdle()
        composeRule.clickListAddButton()
        composeRule.nameInput().performTextInput(typedName)
        composeRule.waitForIdle()

        composeRule.onNode(contactCard(second)).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = second.id))
        composeRule.onNodeWithText(detailContent(id = second.id)).assertIsDisplayed()

        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey)
        composeRule.onNodeWithText(detailContent(id = first.id)).assertDoesNotExist()
        composeRule.onNodeWithText(typedName).assertDoesNotExist()
        composeRule.assertContactAddIsEmpty()
    }

    // 한 영역만 표시되던 동안 목록에서 연 연락처 추가는 목록 위에 쌓여 있다가 창이 넓어지면 상세 영역에 놓이므로, 그 전환 이력에서 넓은 창으로 시작한다.
    @Test
    fun `TC-5f06e023-4786-4590-af12-bd9084031688 좁은 창에서 연 연락처 추가가 놓인 동안 다른 연락처를 고르면 그 상세로 바꾼다`() {
        val contact = listedContact()
        val typedName = placeholderInput().name
        backStack.add(ContactAddNavKey())
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.nameInput().performTextInput(typedName)
        composeRule.waitForIdle()
        composeRule.nameInput().assert(hasText(typedName))

        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = contact.id))
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertIsDisplayed()

        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey)
        composeRule.onNodeWithText(typedName).assertDoesNotExist()
        composeRule.assertContactAddIsEmpty()
    }

    @Test
    fun `TC-2905040a-69df-4c5c-8d28-94f12fd72c62 선택 전 연락처 추가가 놓인 상태에서 뒤로가면 배치를 떠나 더보기로 간다`() {
        setContactNavDisplay(contactList = listOf(listedContact()))
        composeRule.nameInput().assertIsDisplayed()

        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey)
        composeRule.onNodeWithText(MORE_CONTENT).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-bc82a2ae-e486-4a97-a146-b6437e2d95b6 연락처 추가로 이동한 뒤 뒤로가도 보던 목록 위치를 유지한다`() {
        val contactList = positionContactList()
        setContactNavDisplay(contactList = contactList)
        scrollToPositionContact(contactList)

        composeRule.clickListAddButton()
        composeRule.nameInput().assertIsDisplayed()
        pressBack()

        assertPositionContactDisplayed(contactList)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-bc82a2ae-e486-4a97-a146-b6437e2d95b6 연락처 상세로 이동한 뒤 뒤로가도 보던 목록 위치를 유지한다`() {
        val contactList = positionContactList()
        setContactNavDisplay(contactList = contactList)
        scrollToPositionContact(contactList)

        composeRule.onNode(contactCard(contactList[POSITION_SCROLL_INDEX])).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = contactList[POSITION_SCROLL_INDEX].id)).assertIsDisplayed()
        pressBack()

        assertPositionContactDisplayed(contactList)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-bc82a2ae-e486-4a97-a146-b6437e2d95b6 다른 앱에 다녀와도 보던 목록 위치를 유지한다`() {
        val contactList = positionContactList()
        setContactNavDisplay(contactList = contactList)
        scrollToPositionContact(contactList)

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()

        assertPositionContactDisplayed(contactList)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-08a032ed-f0ba-48fd-80c0-96eb2475309d 더보기로 나갔다 다시 진입하면 목록의 맨 위부터 보여 준다`() {
        val contactList = positionContactList()
        setContactNavDisplay(contactList = contactList)
        scrollToPositionContact(contactList)

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MORE_CONTENT).assertIsDisplayed()
        composeRule.runOnIdle { backStack.add(ContactHomeNavKey) }
        composeRule.waitForIdle()

        composeRule.onNode(contactCard(contactList.first())).assertIsDisplayed()
        composeRule.onNode(contactCard(contactList[POSITION_SCROLL_INDEX])).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-852f29ae-df6e-48e7-9930-771159a3ee43 연락처 상세로 이동한 뒤 뒤로가도 유무 필터 선택을 유지한다`() {
        val contactList = listOf(listedContact())
        setContactNavDisplay(contactList = contactList)
        selectBirthdayWithFilter()

        composeRule.onNode(contactCard(contactList.first())).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = contactList.first().id)).assertIsDisplayed()
        pressBack()

        homeViewModelList.size shouldBe 1
        homeViewModelList
            .single()
            .filterUiState.value.filter.birthday shouldBe ContactFilterExistence.EXIST
        composeRule.onNode(hasStateDescription(DEFAULT_FILTER_APPLIED_DESCRIPTION)).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-852f29ae-df6e-48e7-9930-771159a3ee43 연락처 추가로 이동한 뒤 뒤로가도 유무 필터 선택을 유지한다`() {
        setContactNavDisplay(contactList = listOf(listedContact()))
        selectBirthdayWithFilter()

        composeRule.clickListAddButton()
        composeRule.nameInput().assertIsDisplayed()
        pressBack()

        homeViewModelList.size shouldBe 1
        composeRule.onNode(hasStateDescription(DEFAULT_FILTER_APPLIED_DESCRIPTION)).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-852f29ae-df6e-48e7-9930-771159a3ee43 다른 앱에 다녀와도 유무 필터 선택을 유지한다`() {
        setContactNavDisplay(contactList = listOf(listedContact()))
        selectBirthdayWithFilter()

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()

        homeViewModelList.size shouldBe 1
        composeRule.onNode(hasStateDescription(DEFAULT_FILTER_APPLIED_DESCRIPTION)).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-c5e2937c-de36-4763-9735-1b86dcea96ce 앱을 다시 실행해 진입하면 유무 필터가 처음 상태다`() {
        setContactNavDisplay(contactList = listOf(listedContact()))
        selectBirthdayWithFilter()

        relaunchApp()

        homeViewModelList.size shouldBe 2
        homeViewModelList.last().filterUiState.value shouldBe ContactHomeFilterUiState()
        composeRule.onNode(hasStateDescription(DEFAULT_FILTER_APPLIED_DESCRIPTION)).assertDoesNotExist()
    }

    @Test
    fun `TC-7ab74586-43b4-40bb-bf45-1f55bafd8f99 상세가 놓인 동안 필터를 열어도 상세 영역의 화면은 바뀌지 않는다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_FILTER_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_FILTER_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertExists()
        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = contact.id))
    }

    @Test
    fun `TC-f30057c7-1186-485f-bc05-5b380ece656b 목록과 상세를 함께 보는 동안 필터를 바꿔도 상세 영역은 그대로 남는다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact))
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = contact.id)).assertIsDisplayed()

        selectBirthdayWithFilter()

        composeRule.onNodeWithText(detailContent(id = contact.id)).assertIsDisplayed()
        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = contact.id))
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-c5e2937c-de36-4763-9735-1b86dcea96ce 더보기로 나갔다 다시 진입하면 유무 필터가 처음 상태로 돌아간다`() {
        setContactNavDisplay(contactList = listOf(listedContact()))
        selectBirthdayWithFilter()

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MORE_CONTENT).assertIsDisplayed()
        composeRule.runOnIdle { backStack.add(ContactHomeNavKey) }
        composeRule.waitForIdle()

        homeViewModelList.last().filterUiState.value shouldBe ContactHomeFilterUiState()
        composeRule.onNode(hasStateDescription(DEFAULT_FILTER_APPLIED_DESCRIPTION)).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-08a032ed-f0ba-48fd-80c0-96eb2475309d 앱을 다시 실행해 진입하면 목록의 맨 위부터 보여 준다`() {
        val contactList = positionContactList()
        setContactNavDisplay(contactList = contactList)
        scrollToPositionContact(contactList)

        relaunchApp()

        homeViewModelList.size shouldBe 2
        composeRule.onNode(contactCard(contactList.first())).assertIsDisplayed()
        composeRule.onNode(contactCard(contactList[POSITION_SCROLL_INDEX])).assertDoesNotExist()
    }

    @Test
    fun `TC-29f72dc2-15f1-426b-880c-9697c055beb8 메모 탭에서 연 완료된 메모 목록에서 뒤로가면 메모 탭이 선택된 같은 연락처의 상세로 돌아온다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact), isProductDetail = true)
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()
        composeRule.selectContactDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithText(DEFAULT_FINISHED_LIST_LABEL).performClick()
        composeRule.waitForIdle()
        backStack.last() shouldBe ContactMemoFinishedListNavKey(contactId = contact.id)
        composeRule.onNodeWithText(ROUTE_CONTENT).assertIsDisplayed()
        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = contact.id))
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-34a36e6f-64d0-4e70-81bd-e2b5fc867b8f 넓은 창에서 완료된 메모 목록에서 뒤로가면 목록과 메모 탭이 선택된 상세가 함께 돌아온다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact), isProductDetail = true)
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()
        composeRule.selectContactDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNode(contactCard(contact)).assertIsDisplayed()

        composeRule.onNodeWithText(DEFAULT_FINISHED_LIST_LABEL).performClick()
        composeRule.waitForIdle()
        backStack.last() shouldBe ContactMemoFinishedListNavKey(contactId = contact.id)
        composeRule.onNode(contactCard(contact)).assertDoesNotExist()
        pressBack()

        composeRule.onNode(contactCard(contact)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithText(DEFAULT_FINISHED_LIST_LABEL).assertIsDisplayed()
    }

    @Test
    fun `TC-29f72dc2-15f1-426b-880c-9697c055beb8 메모 탭에서 연 메모 추가에서 뒤로가면 메모 탭이 선택된 같은 연락처의 상세로 돌아온다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact), isProductDetail = true)
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()
        composeRule.selectContactDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertIsDisplayed()
        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = contact.id))
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-29f72dc2-15f1-426b-880c-9697c055beb8 메모 탭에서 연 메모 상세에서 뒤로가면 메모 탭이 선택된 같은 연락처의 상세로 돌아온다`() {
        val contact = listedContact()
        setContactNavDisplay(contactList = listOf(contact), isProductDetail = true)
        composeRule.onNode(contactCard(contact)).performClick()
        composeRule.waitForIdle()
        composeRule.selectContactDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.runOnIdle { backStack.add(MemoDetailNavKey(id = Arb.kotlinUuid().next())) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertIsDisplayed()
        pressBack()

        backStack.toList() shouldBe listOf(MoreNavKey, ContactHomeNavKey, ContactDetailNavKey(id = contact.id))
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    private fun positionContactList(): List<Contact> = List(POSITION_CONTACT_COUNT) { index -> testContact(name = "position-${index.toString().padStart(length = 2, padChar = '0')}-${Arb.int().next()}").contact }

    private fun scrollToPositionContact(contactList: List<Contact>) {
        composeRule.refreshableList().performScrollToIndex(POSITION_SCROLL_INDEX)
        composeRule.waitForIdle()
        assertPositionContactDisplayed(contactList)
    }

    private fun assertPositionContactDisplayed(contactList: List<Contact>) {
        composeRule.onNode(contactCard(contactList[POSITION_SCROLL_INDEX])).assertIsDisplayed()
        composeRule.onNode(contactCard(contactList.first())).assertDoesNotExist()
    }

    private fun selectBirthdayWithFilter() {
        composeRule.runOnIdle { homeViewModelList.last().setBirthdayExistence(existence = ContactFilterExistence.EXIST) }
        composeRule.onNode(hasStateDescription(DEFAULT_FILTER_APPLIED_DESCRIPTION)).assertIsDisplayed()
    }

    private fun hasStateDescription(value: String): SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)

    // 앱을 다시 실행하면 저장해 둔 화면 상태가 없고 화면 상태를 들고 있던 객체도 새로 만들어지므로, 새 키로 저장 상태 없이 화면 전체를 다시 구성한다.
    private fun relaunchApp() {
        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()
    }

    private fun pressBack() {
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    // 목록 영역의 추가 버튼은 상세 영역에 연락처 상세가 놓여 있을 때만 보이므로, 누른 뒤 상세 영역에 연락처 추가가 놓이는 것까지 확인한다.
    private fun ComposeContentTestRule.clickListAddButton() {
        onNodeWithContentDescription(DEFAULT_ADD_CONTACT_DESCRIPTION).performClick()
        waitForIdle()
    }

    private fun ComposeContentTestRule.assertContactAddIsEmpty() {
        onNodeWithText(ROUTE_CONTENT).assertDoesNotExist()
        inputCount() shouldBe INPUT_COUNT_WITHOUT_PHONE_NUMBER
        nameInput().assert(hasText(""))
        descriptionInput().assert(hasText(""))
        heightInput().assert(hasText(""))
        footSizeInput().assert(hasText(""))
        birthYearInput().assert(hasText(""))
        hometownInput().assert(hasText(""))
        howWeMetInput().assert(hasText(""))
        onAllNodesWithText(DEFAULT_BIRTHDAY_NOT_SET).onFirst().assertExists()
    }

    private fun assertPlaceholderRetained(routeList: List<ScreenNavKey>) {
        val input = placeholderInput()
        setPlaceholderNavDisplay()
        composeRule.fillPlaceholder(input = input)

        composeRule.runOnIdle { backStack.addAll(routeList) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertExists()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        routeList.forEach { _ ->
            composeRule.runOnIdle { backStack.removeLastOrNull() }
            composeRule.waitForIdle()
        }

        composeRule.nameInput().assert(hasText(input.name))
        composeRule.descriptionInput().assert(hasText(input.description))
        composeRule.heightInput().assert(hasText(TYPED_HEIGHT))
        composeRule.footSizeInput().assert(hasText(TYPED_FOOT_SIZE))
        composeRule.hometownInput().assert(hasText(input.hometown))
        composeRule.howWeMetInput().assert(hasText(input.howWeMet))
        composeRule.phoneNumberInput().assert(hasText(TYPED_FIRST_PHONE_NUMBER))
        composeRule.onAllNodesWithText(todayDisplayText()).onFirst().assertExists()
        composeRule.birthYearInput().assert(hasText(today().year.toString()))
        viewModelList shouldHaveSize 1
    }

    private fun setPlaceholderNavDisplay() {
        setNavDisplay(
            entryDecorators = { holder ->
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberListDetailPlaceholderNavEntryDecorator(holder),
                )
            },
            homeEntry = {
                entry<ContactHomeNavKey>(
                    clazzContentKey = { CONTACT_HOME_CONTENT_KEY },
                    metadata = contactHomeListPaneMetadata(backStack = backStack),
                ) { Text(text = CONTACT_HOME_CONTENT) }
            },
        )
    }

    // isProductDetail이면 상세 영역에도 제품의 연락처 상세 entry를 두어 삭제까지 실행한다.
    private fun setContactNavDisplay(
        contactList: List<Contact>,
        isProductDetail: Boolean = false,
    ) {
        homeContactList = contactList
        setNavDisplay(
            entryDecorators = { holder ->
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                    rememberListDetailPlaceholderNavEntryDecorator(holder),
                )
            },
            homeEntry = {
                contactHomeEntry(backStack = backStack)
                contactAddEntry(backStack = backStack)
                if (isProductDetail) contactDetailEntry(backStack = backStack, contentSharerFactory = testContentSharerFactory())
            },
            isStubDetail = !isProductDetail,
        )
    }

    private fun setNavDisplay(
        entryDecorators: @Composable (ListDetailPlaceholderStateHolder) -> List<NavEntryDecorator<ScreenNavKey>>,
        homeEntry: EntryProviderScope<ScreenNavKey>.() -> Unit,
        isStubDetail: Boolean = true,
    ) {
        composeRule.setContent {
            key(launchCount) {
                ContactPlaceholderTestHost {
                    val holder = rememberListDetailPlaceholderStateHolder()

                    CompositionLocalProvider(LocalListDetailPlaceholderStateHolder provides holder) {
                        NavDisplay(
                            backStack = backStack,
                            sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                            entryDecorators = entryDecorators(holder),
                            entryProvider =
                                entryProvider {
                                    entry<MoreNavKey> { Text(text = MORE_CONTENT) }
                                    homeEntry()
                                    if (isStubDetail) {
                                        entry<ContactDetailNavKey>(
                                            metadata = ListDetailSceneStrategy.detailPane(sceneKey = ContactHomeNavKey),
                                        ) { key ->
                                            Column {
                                                Text(text = ROUTE_CONTENT)
                                                Text(text = detailContent(id = key.id))
                                            }
                                        }
                                    }
                                    entry<MemoAddNavKey> { Text(text = ROUTE_CONTENT) }
                                    entry<MemoDetailNavKey> { Text(text = ROUTE_CONTENT) }
                                    entry<ContactMemoFinishedListNavKey> { Text(text = ROUTE_CONTENT) }
                                },
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun ContactPlaceholderTestHost(content: @Composable () -> Unit) {
        val viewModelStoreOwner =
            remember {
                object : ViewModelStoreOwner {
                    override val viewModelStore: ViewModelStore = ViewModelStore()
                }
            }
        val resultEventBus = remember { ResultEventBus() }

        CompositionLocalProvider(
            LocalViewModelStoreOwner provides viewModelStoreOwner,
            LocalResultEventBus provides resultEventBus,
            LocalMetroViewModelFactory provides remember { placeholderViewModelFactory() },
        ) {
            DiaryTheme(content = content)
        }
    }

    // 배치를 떠나면 ViewModel이 정리되므로 정리 호출에 답하는 relaxed mock을 쓰고, 만들어진 인스턴스를 세어 저장 범위를 확인한다.
    private fun placeholderViewModelFactory(): MetroViewModelFactory =
        TestViewModelFactory(
            viewModelProviders =
                mapOf(
                    ContactAddViewModel::class to { contactAddViewModelFactory().also { viewModel -> viewModelList += viewModel } },
                    SyncRefreshViewModel::class to {
                        mockk<SyncRefreshViewModel>(relaxed = true).apply {
                            every { uiState } returns MutableStateFlow(SyncRefreshUiState())
                        }
                    },
                ),
            assistedFactoryProviders =
                mapOf(
                    ContactHomeViewModel::class to {
                        ContactHomeViewModel.Factory {
                            val filterState = MutableStateFlow(ContactHomeFilterUiState())
                            mockk<ContactHomeViewModel>(relaxed = true)
                                .apply {
                                    every { contactPagingData } returns MutableStateFlow(contactPagingDataOf(homeContactList.map { contact -> contact.toListItem() }))
                                    every { sortUiState } returns MutableStateFlow(ListSortUiState(sort = ListSort.NAME))
                                    every { filterUiState } returns filterState
                                    every { setBirthdayExistence(existence = any()) } answers {
                                        filterState.update { uiState -> uiState.copy(filter = uiState.filter.copy(birthday = firstArg())) }
                                    }
                                    every { effect } returns emptyFlow()
                                }.also { viewModel -> homeViewModelList += viewModel }
                        }
                    },
                ),
            manualAssistedFactoryProviders =
                mapOf(
                    EntityAddTagViewModel.Factory::class to { EntityAddTagViewModel.Factory { _, _ -> addTagScreenTestViewModel() } },
                    EntityDetailTagViewModel.Factory::class to { EntityDetailTagViewModel.Factory { _, _ -> detailTagScreenTestViewModel() } },
                    ContactDetailViewModel.Factory::class to {
                        ContactDetailViewModel.Factory { id ->
                            val effectChannel = Channel<ContactDetailEffect>(capacity = Channel.BUFFERED)
                            mockk<ContactDetailViewModel>(relaxed = true).apply {
                                every { uiState } returns
                                    MutableStateFlow(
                                        ContactDetailUiState.Content(id = id, detail = homeContactList.first { contact -> contact.id == id }.detail),
                                    )
                                every { effect } returns effectChannel.receiveAsFlow()
                                every { delete() } answers { effectChannel.trySend(ContactDetailEffect.DeleteSucceeded).getOrThrow() }
                            }
                        }
                    },
                    ContactDetailMemoViewModel.Factory::class to {
                        ContactDetailMemoViewModel.Factory { _, _ ->
                            mockk<ContactDetailMemoViewModel>(relaxed = true).apply {
                                every { memoPagingData } returns flowOf(PagingData.empty())
                                every { sortUiState } returns MutableStateFlow(ListSortUiState(sort = ListSort.DEFAULT))
                                every { effect } returns emptyFlow()
                            }
                        }
                    },
                ),
        )

    private fun ComposeContentTestRule.fillPlaceholder(input: PlaceholderInput) {
        nameInput().performTextInput(input.name)
        descriptionInput().performTextInput(input.description)
        heightInput().performTextInput(TYPED_HEIGHT)
        footSizeInput().performTextInput(TYPED_FOOT_SIZE)
        hometownInput().performTextInput(input.hometown)
        howWeMetInput().performTextInput(input.howWeMet)
        selectBirthday()
        addPhoneNumberRow()
        phoneNumberInput().performTextInput(TYPED_FIRST_PHONE_NUMBER)
        waitForIdle()
        nameInput().assert(hasText(input.name))
    }

    private data class PlaceholderInput(
        val name: String,
        val description: String,
        val hometown: String,
        val howWeMet: String,
    )

    private companion object {
        const val DEFAULT_FINISHED_LIST_LABEL = "Finished memos"
        const val MORE_CONTENT = "MoreContent"
        const val CONTACT_HOME_CONTENT = "ContactHomeContent"
        const val ROUTE_CONTENT = "RouteContent"
        const val DEFAULT_ADD_CONTACT_DESCRIPTION = "Add contact"
        const val DEFAULT_ADD_SUCCEEDED_MESSAGE = "Contact added."
        const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        const val DEFAULT_FILTER_APPLIED_DESCRIPTION = "Filter applied"
        const val DEFAULT_FILTER_DESCRIPTION = "Filter"
        const val DEFAULT_FILTER_TITLE = "Filter"
        const val DEFAULT_DELETE_CONTACT_DESCRIPTION = "Delete contact"
        const val POSITION_CONTACT_COUNT = 30
        const val POSITION_SCROLL_INDEX = 25

        fun detailContent(id: Uuid): String = "ContactDetail-$id"

        fun contactCard(contact: Contact): SemanticsMatcher = hasTestTag(CONTACT_CARD_TEST_TAG) and hasText(contact.detail.name)

        fun listedContact(prefix: String = "list"): Contact = testContact(name = "$prefix-${Arb.string().next()}").contact

        fun placeholderInput(): PlaceholderInput =
            PlaceholderInput(
                name = "name-${Arb.string().next()}",
                description = "description-${Arb.string().next()}",
                hometown = "hometown-${Arb.string().next()}",
                howWeMet = "how-we-met-${Arb.string().next()}",
            )
    }
}

// 연락처 화면으로 들어가는 `더보기` 화면을 대신한다. 더보기 기능의 화면 모듈은 이 모듈의 의존이 아니므로 대역을 사용한다.
private data object MoreNavKey : ScreenNavKey {
    override val screenName: String
        get() = "More"
}
