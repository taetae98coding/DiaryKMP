package io.github.taetae98coding.diary.feature.checklist.ui.detail

import androidx.activity.ComponentDialog
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.retain.LocalRetainedValuesStoreProvider
import androidx.compose.runtime.retain.ManagedRetainedValuesStore
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import io.github.taetae98coding.diary.compose.core.empty.DIARY_EMPTY_BOX_TEST_TAG
import io.github.taetae98coding.diary.core.model.checklist.ChecklistDetail
import io.github.taetae98coding.diary.core.model.checklist.ChecklistItem
import io.github.taetae98coding.diary.core.model.checklist.ChecklistItemSort
import io.github.taetae98coding.diary.feature.checklist.ui.ChecklistTagTestTheme
import io.github.taetae98coding.diary.feature.checklist.ui.DEFAULT_ENTITY_TAG_LABEL
import io.github.taetae98coding.diary.feature.checklist.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.checklist.ui.actionNameList
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailTestEnvironment.Companion.CHARGER
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailTestEnvironment.Companion.PASSPORT
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailTestEnvironment.Companion.TRIP
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailTestEnvironment.Companion.UMBRELLA
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailTestEnvironment.Companion.WEEKEND
import io.github.taetae98coding.diary.feature.checklist.ui.editableText
import io.github.taetae98coding.diary.feature.checklist.ui.resetAndroidUiDispatcher
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.verify
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w480dp-h1200dp")
class ChecklistDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-ad2f259f-b081-4960-8a73-f4f580b1b753 조회에 성공하면 저장된 내용으로 화면을 채운다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true), item(CHARGER))))

        composeRule.onNode(topBarTitle(TRIP), useUnmergedTree = true).assertExists()
        composeRule.titleInput().editableText() shouldBe TRIP
        composeRule.descriptionInput().editableText() shouldBe WEEKEND
        composeRule.onNode(itemRow(PASSPORT)).assertIsOn()
        composeRule.onNode(itemRow(CHARGER)).assertIsOff()
        composeRule.itemInput().editableText() shouldBe ""
    }

    @Test
    fun `TC-82a87e9d-2aa2-47a9-9e3b-ed2ff975dbbb 진입할 때 어느 입력에도 초점을 두지 않는다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT))))

        composeRule.titleInput().assertIsNotFocused()
        composeRule.descriptionInput().assertIsNotFocused()
        composeRule.itemInput().assertIsNotFocused()
    }

    @Test
    fun `TC-dd99c2ba-8c3d-43f9-b917-2018af7063f4 TC-ecf387d2-03d7-42e3-a607-c955f7b00752 조회 중에는 로딩만 보이고 입력과 동작을 실행할 수 없다`() {
        val environment = ChecklistDetailTestEnvironment()
        environment.uiState.value = ChecklistDetailUiState.Loading
        setScreen(environment)

        composeRule.onNodeWithContentDescription(DEFAULT_LOADING).assertExists()
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
        composeRule.actionNameList() shouldBe listOf(DEFAULT_NAVIGATE_UP)
    }

    @Test
    fun `TC-dadbe912-cbe4-4b40-9037-0110c66a15d4 화면에는 정해진 입력과 동작만 둔다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)))
        setScreen(environment)
        composeRule.titleInput().performTextInput("2")
        composeRule.waitForIdle()

        composeRule.actionNameList() shouldContainExactlyInAnyOrder
            listOf(
                DEFAULT_NAVIGATE_UP,
                DEFAULT_RESET,
                DEFAULT_DELETE,
                DEFAULT_TITLE_LABEL,
                DEFAULT_DESCRIPTION_LABEL,
                DEFAULT_ENTITY_TAG_LABEL,
                DEFAULT_UPDATE,
                DEFAULT_SORT,
                PASSPORT,
                "Remove item, $PASSPORT",
                DEFAULT_ITEM_LABEL,
                DEFAULT_ITEM_ADD,
                DEFAULT_CLEAR_TEXT,
                DEFAULT_CLEAR_TEXT,
            ) + DEFAULT_DESCRIPTION_TAB_LIST
    }

    @Test
    fun `TC-f31a7738-9ef8-413d-821c-34b150e0955e 체크 항목이 없으면 빈 상태 안내를 표시하고 다른 동작은 그대로 쓸 수 있다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = emptyList()))

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_DESCRIPTION).assertExists()
        composeRule.itemInput().assertIsEnabled()
        composeRule.onNodeWithContentDescription(DEFAULT_DELETE).assertIsEnabled()
    }

    @Test
    @Config(qualifiers = "ko-w480dp-h1200dp")
    fun `TC-f31a7738-9ef8-413d-821c-34b150e0955e 한국어 환경에서 빈 상태 안내를 표시한다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = emptyList()))

        composeRule.onNodeWithText("아직 체크 항목이 없습니다").assertExists()
        composeRule.onNodeWithText("아래 입력으로 새 항목을 넣을 수 있습니다").assertExists()
    }

    @Test
    fun `TC-271b9278-c2bc-42c9-a49c-f801d7fb1abb 체크 항목을 불러오는 동안에는 빈 상태 안내를 표시하지 않는다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = emptyList(), isLoaded = false))

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `TC-91c04294-1047-4551-ac4e-49792a4ffa10 체크 항목을 선택하면 확인 없이 그 항목의 체크 변경을 한 번 요청한다`() {
        val unchecked = item(PASSPORT)
        val checked = item(CHARGER, isChecked = true)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(unchecked, checked))
        setScreen(environment)

        composeRule.onNode(itemRow(PASSPORT)).performClick()
        composeRule.onNode(itemRow(CHARGER)).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.toggle(id = unchecked.id, isChecked = unchecked.isChecked) }
        verify(exactly = 1) { environment.itemViewModel.toggle(id = checked.id, isChecked = checked.isChecked) }
        composeRule.onNode(isDialog()).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertDoesNotExist()
    }

    @Test
    fun `TC-91c04294-1047-4551-ac4e-49792a4ffa10 저장된 체크 상태가 바뀌면 항목이 바뀐 상태로 보인다`() {
        val passport = item(PASSPORT)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport))
        setScreen(environment)

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(passport.copy(isChecked = true)))
        composeRule.waitForIdle()
        composeRule.onNode(itemRow(PASSPORT)).assertIsOn()

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(passport.copy(isChecked = false)))
        composeRule.waitForIdle()
        composeRule.onNode(itemRow(PASSPORT)).assertIsOff()
    }

    @Test
    fun `TC-bc6e8087-3fd7-4dbd-9132-ab9adebf4561 추가순에서는 체크한 항목이 자리를 지킨다`() {
        assertCheckedItemOrder(sort = ChecklistItemSort.ADDED, expected = listOf("A", "B", "C"))
    }

    @Test
    fun `TC-bc6e8087-3fd7-4dbd-9132-ab9adebf4561 체크 안 된 항목 우선에서는 체크한 항목이 체크된 묶음으로 옮겨진다`() {
        assertCheckedItemOrder(sort = ChecklistItemSort.UNCHECKED_FIRST, expected = listOf("B", "C", "A"))
    }

    @Test
    fun `TC-1338f2e3-c194-4674-94c8-1080d348f33e 체크 변경을 저장하지 못하면 안내 없이 저장된 상태를 보여 주고 다시 선택할 수 있다`() {
        val passport = item(PASSPORT)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport))
        setScreen(environment)

        composeRule.onNode(itemRow(PASSPORT)).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(itemRow(PASSPORT)).assertIsOff()
        composeRule.onNode(itemRow(PASSPORT)).performClick()
        composeRule.waitForIdle()

        verify(exactly = 2) { environment.itemViewModel.toggle(id = passport.id, isChecked = passport.isChecked) }
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `TC-24f673e1-181e-4255-830d-ed71b458017d 항목 넣기를 선택하면 넣기를 요청하고 성공하면 항목 입력이 비워지고 초점이 남는다`() {
        assertItemAdded { composeRule.onNodeWithContentDescription(DEFAULT_ITEM_ADD).performClick() }
    }

    @Test
    fun `TC-24f673e1-181e-4255-830d-ed71b458017d 입력을 마치는 키를 누르면 넣기를 요청하고 성공하면 항목 입력이 비워지고 초점이 남는다`() {
        assertItemAdded { composeRule.itemInput().performImeAction() }
    }

    @Test
    fun `TC-b9666151-e8be-46fb-9531-dffcdce9e34c 항목 입력이 비어 있거나 공백뿐이면 항목을 넣지 않는다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT)))
        setScreen(environment)

        listOf("", "   ").forEach { value ->
            composeRule.itemInput().performTextReplacement(value)
            composeRule.onNodeWithContentDescription(DEFAULT_ITEM_ADD).assertIsNotEnabled()
            composeRule.itemInput().performImeAction()
            composeRule.waitForIdle()
        }

        verify(exactly = 0) { environment.itemViewModel.add(content = any()) }
    }

    @Test
    fun `TC-3909f080-7f22-4bc3-b8b2-ac3c67c7cd3f 항목 넣기를 저장하지 못하면 항목 입력을 그대로 둔다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT)))
        setScreen(environment)
        composeRule.itemInput().performTextInput(UMBRELLA)

        composeRule.itemInput().performImeAction()
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.add(content = UMBRELLA) }
        composeRule.itemInput().editableText() shouldBe UMBRELLA
        composeRule.onNode(itemRow(UMBRELLA)).assertDoesNotExist()
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `TC-1ffe5e8c-f3fa-47c8-99fe-09c4183e2269 항목을 빼면 확인 없이 그 항목의 빼기를 한 번 요청하고 목록에서 사라진다`() {
        val passport = item(PASSPORT)
        val charger = item(CHARGER)
        val umbrella = item(UMBRELLA)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport, charger, umbrella))
        setScreen(environment)

        composeRule.onNode(removeButton(CHARGER)).performClick()
        composeRule.waitForIdle()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(passport, umbrella))
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.delete(itemId = charger.id) }
        composeRule.onNode(isDialog()).assertDoesNotExist()
        composeRule.rowContentList() shouldBe listOf(PASSPORT, UMBRELLA)
        composeRule.onNodeWithText(DEFAULT_UNDO).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertDoesNotExist()
    }

    @Test
    fun `TC-e2a22549-de97-4584-b123-e360ac322a56 항목 빼기를 저장하지 못하면 안내 없이 항목이 남는다`() {
        val passport = item(PASSPORT)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport))
        setScreen(environment)

        composeRule.onNode(removeButton(PASSPORT)).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(itemRow(PASSPORT)).assertExists()
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `TC-5ab08f6f-bc21-44ac-b28b-5f555cc7b256 체크된 항목이 있을 때만 리셋을 실행할 수 있다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true), item(CHARGER)))
        setScreen(environment)
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).assertIsEnabled()

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(item(PASSPORT), item(CHARGER)))
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).assertIsNotEnabled()

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = emptyList())
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).assertIsNotEnabled()
    }

    @Test
    fun `TC-75ac5b8f-d6cb-4afe-bf51-4f5add29b549 리셋을 선택하면 되묻고 확정하면 모든 체크가 해제된다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true), item(CHARGER, isChecked = true), item(UMBRELLA)))
        every { environment.itemViewModel.reset() } answers {
            environment.itemUiState.value =
                environment.itemUiState.value.copy(
                    itemList =
                        environment.itemUiState.value.itemList
                            .map { item -> item.copy(isChecked = false) },
                )
        }
        setScreen(environment)
        composeRule.onNode(itemRow(PASSPORT)).assertIsOn()
        composeRule.onNode(itemRow(CHARGER)).assertIsOn()

        composeRule.onNodeWithContentDescription(DEFAULT_RESET).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_RESET_TEXT).assertIsDisplayed()
        verify(exactly = 0) { environment.itemViewModel.reset() }
        composeRule.onNode(itemRow(PASSPORT)).assertIsOn()

        composeRule.onNodeWithText(DEFAULT_RESET_CONFIRM).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.reset() }
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertDoesNotExist()
        listOf(PASSPORT, CHARGER, UMBRELLA).forEach { content -> composeRule.onNode(itemRow(content)).assertIsOff() }
    }

    @Test
    @Config(qualifiers = "ko-w480dp-h1200dp")
    fun `TC-75ac5b8f-d6cb-4afe-bf51-4f5add29b549 한국어 환경에서 리셋 확인 문구를 표시한다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true))))

        composeRule.onNodeWithContentDescription("체크 모두 해제").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("모든 체크를 해제할까요?").assertIsDisplayed()
        composeRule.onNodeWithText("체크 항목은 그대로 남고 체크만 모두 해제됩니다.").assertIsDisplayed()
        composeRule.onNodeWithText("리셋").assertIsDisplayed()
        composeRule.onNodeWithText("취소").assertIsDisplayed()
    }

    @Test
    fun `TC-af0e0cfc-cb4f-4e6c-8472-caece55c6954 리셋 확인에서 취소를 고르면 리셋을 요청하지 않는다`() {
        assertResetCancelled { composeRule.onNodeWithText(DEFAULT_RESET_CANCEL).performClick() }
    }

    @Test
    fun `TC-af0e0cfc-cb4f-4e6c-8472-caece55c6954 리셋 확인을 닫으면 리셋을 요청하지 않는다`() {
        assertResetCancelled {
            // 확인 밖을 누르거나 뒤로가기로 닫는 것은 모두 다이얼로그 창의 닫기 요청으로 전달된다.
            composeRule.runOnIdle { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        }
    }

    @Test
    fun `TC-13c34f1c-d8a2-4156-b876-acf69b25f0be 리셋을 처리하는 동안 진행 상태를 표시한다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)))
        environment.itemUiState.value = environment.itemUiState.value.copy(isResetInProgress = true)
        setScreen(environment)

        composeRule.onNode(hasContentDescription(DEFAULT_RESET) and hasProgressDescendant(), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `TC-482f9e15-6f4b-4f03-b6d3-3a0234154b3e 리셋은 입력 중이던 내용을 바꾸지 않는다`() {
        val passport = item(PASSPORT, isChecked = true)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport))
        setScreen(environment)
        composeRule.titleInput().performTextReplacement(NEW_TITLE)
        composeRule.itemInput().performTextInput(UMBRELLA)
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).performClick()
        composeRule.onNodeWithText(DEFAULT_RESET_CONFIRM).performClick()
        composeRule.waitForIdle()

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(passport.copy(isChecked = false)))
        composeRule.waitForIdle()

        composeRule.titleInput().editableText() shouldBe NEW_TITLE
        composeRule.itemInput().editableText() shouldBe UMBRELLA
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertExists()
        composeRule.onNode(itemRow(PASSPORT)).assertIsOff()
    }

    @Test
    fun `TC-0a0cf3fa-afb8-48dd-9d97-5cca495ff251 리셋을 저장하지 못하면 안내 없이 진행 상태만 해제하고 다시 리셋할 수 있다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)))
        environment.itemUiState.value = environment.itemUiState.value.copy(isResetInProgress = true)
        setScreen(environment)

        environment.itemUiState.value = environment.itemUiState.value.copy(isResetInProgress = false)
        composeRule.waitForIdle()

        composeRule.onNode(hasContentDescription(DEFAULT_RESET) and hasProgressDescendant(), useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNode(itemRow(PASSPORT)).assertIsOn()
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).assertIsEnabled()
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `TC-931c50e0-f873-486a-96a9-7ba8a3d655cd 처음 정렬은 추가순이고 체크 안 된 항목 우선으로 바꾸면 그 순서로 보인다`() {
        val a = item("A", isChecked = true)
        val b = item("B")
        val c = item("C", isChecked = true)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(a, b, c))
        setScreen(environment)
        composeRule.onNodeWithText(DEFAULT_ADDED_ORDER, useUnmergedTree = true).assertExists()
        composeRule.rowContentList() shouldBe listOf("A", "B", "C")

        selectUncheckedFirst()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(b, a, c), sort = ChecklistItemSort.UNCHECKED_FIRST)
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.selectSort(sort = ChecklistItemSort.UNCHECKED_FIRST) }
        composeRule.onNodeWithText(DEFAULT_UNCHECKED_FIRST, useUnmergedTree = true).assertExists()
        composeRule.rowContentList() shouldBe listOf("B", "A", "C")
    }

    @Test
    fun `TC-00354446-9886-48e8-a480-72a8fb3e86d0 정렬을 바꾸면 체크 항목 목록의 처음부터 새 순서를 보여 준다`() {
        val itemList = scrollItemList()
        val target = itemList[SCROLL_TARGET_INDEX]
        val environment = ChecklistDetailTestEnvironment(itemList = itemList)
        setScreen(environment)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(itemRow(target.content))
        composeRule.waitForIdle()

        selectUncheckedFirst()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = itemList.reversed(), sort = ChecklistItemSort.UNCHECKED_FIRST)
        composeRule.waitForIdle()

        composeRule.onNode(itemRow(itemList.last().content)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_SORT).assertIsDisplayed()
    }

    @Test
    fun `TC-09be81b8-e806-42c4-8c71-80af9399557d 항목을 넣어 항목 입력이 화면 아래로 밀려나도 화면을 옮기지 않고 이어서 적으면 다시 보인다`() {
        val itemList = scrollItemList()
        val environment = ChecklistDetailTestEnvironment(itemList = itemList)
        setScreen(environment)
        // 맨 아래로 내리면 제목·설명 입력이 화면에서 빠져 항목 입력이 남은 글자 입력 가운데 마지막이 된다.
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(index = FORM_ITEM_COUNT + itemList.size)
        composeRule.lastTextInput().performTextInput(UMBRELLA)
        composeRule.waitForIdle()
        composeRule.onNode(itemRow(itemList.last().content)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(DEFAULT_ITEM_ADD).performClick()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = itemList + List(ADDED_ITEM_COUNT) { index -> item("added-$index") })
        environment.itemEffect.trySend(ChecklistDetailItemEffect.AddSucceeded)
        composeRule.waitForIdle()

        composeRule.onNode(itemRow(itemList.last().content)).assertIsDisplayed()
        composeRule.lastTextInput().assertIsNotDisplayed()
        composeRule.lastTextInput().assertIsFocused()

        composeRule.lastTextInput().performTextInput(HAT)
        composeRule.waitForIdle()
        composeRule.lastTextInput().assertIsDisplayed()
    }

    @Test
    fun `TC-379b27e2-8f84-4107-9b17-277752dd45a4 항목 넣기를 처리하는 동안 고친 항목 입력도 넣기에 성공하면 비워진다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT)))
        setScreen(environment)
        composeRule.itemInput().performTextInput(UMBRELLA)
        composeRule.onNodeWithContentDescription(DEFAULT_ITEM_ADD).performClick()
        environment.itemUiState.value = environment.itemUiState.value.copy(isAddInProgress = true)
        composeRule.waitForIdle()

        composeRule.itemInput().performTextReplacement(UMBRELLA_AND_RAINCOAT)
        composeRule.waitForIdle()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = environment.itemUiState.value.itemList + item(UMBRELLA), isAddInProgress = false)
        environment.itemEffect.trySend(ChecklistDetailItemEffect.AddSucceeded)
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.add(content = UMBRELLA) }
        composeRule.itemInput().editableText() shouldBe ""
        composeRule.itemInput().assertIsFocused()
    }

    @Test
    @Config(qualifiers = "ko-w480dp-h1200dp")
    fun `TC-931c50e0-f873-486a-96a9-7ba8a3d655cd 한국어 환경에서 정렬 이름을 표시한다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT))))

        composeRule.onNodeWithText("추가순", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `TC-d01abf35-c791-4730-9d8f-e906e6ebfb87 고를 수 있는 정렬은 추가순과 체크 안 된 항목 우선뿐이다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT))))

        composeRule.onNodeWithContentDescription(DEFAULT_SORT).performClick()
        composeRule.waitForIdle()

        composeRule
            .onAllNodes(isSelectable())
            .fetchSemanticsNodes()
            .mapNotNull { node -> node.config.getOrNull(SemanticsProperties.Text)?.joinToString { text -> text.text } } shouldBe
            listOf(DEFAULT_ADDED_ORDER, DEFAULT_UNCHECKED_FIRST)
    }

    @Test
    fun `TC-f968f090-9b80-4513-bc53-479d40ed7093 체크 항목이 없으면 정렬을 바꿀 수 없다`() {
        setScreen(ChecklistDetailTestEnvironment(itemList = emptyList()))

        composeRule.onNodeWithContentDescription(DEFAULT_SORT).assertDoesNotExist()
    }

    @Test
    fun `TC-700675c5-deb4-4704-88cf-23dacbad0ee8 입력이 저장된 내용과 다를 때만 수정 동작을 제공한다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT)))
        setScreen(environment)
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertDoesNotExist()

        composeRule.titleInput().performTextReplacement(JEJU)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertExists()

        composeRule.titleInput().performTextReplacement(TRIP)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertDoesNotExist()

        composeRule.itemInput().performTextInput(UMBRELLA)
        environment.itemUiState.value = environment.itemUiState.value.copy(sort = ChecklistItemSort.UNCHECKED_FIRST)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertDoesNotExist()
    }

    @Test
    fun `TC-d2c12d64-db37-43a6-9f0c-ca7ef9e79d03 설명 끝에 공백만 더하면 수정 동작을 제공하지 않는다`() {
        setScreen(ChecklistDetailTestEnvironment(detail = ChecklistDetail(title = TRIP, description = SUMMER)))

        composeRule.descriptionInput().performTextReplacement("$SUMMER  ")
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "ko-w480dp-h1200dp")
    fun `TC-09f51c5f-c2fc-4b70-8fc0-f223cd0c8496 수정에 성공하면 화면과 입력을 유지하고 성공 피드백을 제공하며 제목이 바뀐다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT)))
        setScreen(environment)
        composeRule.titleInput().performTextReplacement(JEJU)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("체크리스트 수정").performClick()
        composeRule.waitForIdle()
        environment.effect.trySend(ChecklistDetailEffect.UpdateSucceeded)
        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(title = JEJU, description = WEEKEND))
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.checklistViewModel.update(detail = ChecklistDetail(title = JEJU, description = WEEKEND)) }
        composeRule.onNodeWithText("체크리스트가 수정되었습니다.").assertExists()
        composeRule.titleInput().editableText() shouldBe JEJU
        composeRule.onNode(itemRow(PASSPORT)).assertExists()
        composeRule.onAllNodesWithText(JEJU, useUnmergedTree = true).fetchSemanticsNodes().size shouldBe 2
    }

    @Test
    fun `TC-cc83beda-9642-4d59-8661-12a415c67e7c 수정을 처리하는 동안 진행 상태를 표시한다`() {
        val environment = ChecklistDetailTestEnvironment()
        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(TRIP, WEEKEND), isUpdateInProgress = true)
        setScreen(environment)
        composeRule.titleInput().performTextReplacement(JEJU)
        composeRule.waitForIdle()

        composeRule.onNode(hasContentDescription(DEFAULT_UPDATE) and hasProgressDescendant(), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `TC-c93605ca-6b04-4408-85c5-55f71d6b6638 수정에 실패하면 안내 없이 입력을 유지하고 다시 시도할 수 있다`() {
        val environment = ChecklistDetailTestEnvironment()
        setScreen(environment)
        composeRule.titleInput().performTextReplacement(JEJU)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).performClick()
        composeRule.waitForIdle()

        verify(exactly = 2) { environment.checklistViewModel.update(detail = any()) }
        composeRule.titleInput().editableText() shouldBe JEJU
        composeRule.onNodeWithText(DEFAULT_UPDATE_SUCCEEDED).assertDoesNotExist()
    }

    @Test
    fun `TC-5e265c6d-6463-47ab-9cc2-cfe3cce3f033 제목을 비운 채 수정하면 기존 제목이 유지되고 수정 동작이 계속 제공된다`() {
        assertBlankTitleUpdate(title = "")
    }

    @Test
    fun `TC-5e265c6d-6463-47ab-9cc2-cfe3cce3f033 제목을 공백뿐으로 수정하면 기존 제목이 유지되고 수정 동작이 계속 제공된다`() {
        assertBlankTitleUpdate(title = "   ")
    }

    private fun assertBlankTitleUpdate(title: String) {
        val environment = ChecklistDetailTestEnvironment()
        setScreen(environment)
        composeRule.titleInput().performTextReplacement(title)
        composeRule.descriptionInput().performTextReplacement(WEEKDAY)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).performClick()
        environment.effect.trySend(ChecklistDetailEffect.UpdateSucceeded)
        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(title = TRIP, description = WEEKDAY))
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.checklistViewModel.update(detail = ChecklistDetail(title = title, description = WEEKDAY)) }
        composeRule.onNode(topBarTitle(TRIP), useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertExists()
    }

    @Test
    fun `TC-95a0e2bf-e1e2-4e69-b3d1-77f9eaa4ee7d 삭제를 선택하면 확인 없이 삭제를 요청하고 성공하면 이전 화면으로 한 번 돌아간다`() {
        val environment = ChecklistDetailTestEnvironment()
        var navigateUpCount = 0
        setScreen(environment, navigateUp = { navigateUpCount += 1 })

        composeRule.onNodeWithContentDescription(DEFAULT_DELETE).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(isDialog()).assertDoesNotExist()
        environment.effect.trySend(ChecklistDetailEffect.DeleteSucceeded)
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.checklistViewModel.delete() }
        navigateUpCount shouldBe 1
    }

    @Test
    fun `TC-ff222760-12c7-4ef6-a3e9-cea2a7ad15da 삭제를 처리하는 동안 진행 상태를 표시한다`() {
        val environment = ChecklistDetailTestEnvironment()
        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(TRIP, WEEKEND), isDeleteInProgress = true)
        setScreen(environment)

        composeRule.onNode(hasContentDescription(DEFAULT_DELETE) and hasProgressDescendant(), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `TC-ec088c83-4fba-4ce9-99fe-b65e4ebae0b6 삭제에 실패하면 화면에 머무르고 다시 삭제할 수 있다`() {
        val environment = ChecklistDetailTestEnvironment()
        var navigateUpCount = 0
        setScreen(environment, navigateUp = { navigateUpCount += 1 })

        composeRule.onNodeWithContentDescription(DEFAULT_DELETE).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_DELETE).performClick()
        composeRule.waitForIdle()

        verify(exactly = 2) { environment.checklistViewModel.delete() }
        navigateUpCount shouldBe 0
        composeRule.titleInput().assertExists()
    }

    @Test
    fun `TC-3eb8b261-f734-4f7d-a894-d55aeae3c8fd TC-a1ce754c-949a-40eb-854b-c8bb35324acb 저장된 제목이 다른 경로에서 바뀌면 화면 제목만 갱신한다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT)))
        setScreen(environment)
        composeRule.titleInput().performTextReplacement(MY_TITLE)
        composeRule.itemInput().performTextInput(UMBRELLA)
        composeRule.waitForIdle()

        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(title = JEJU, description = WEEKDAY))
        composeRule.waitForIdle()

        composeRule.onNode(topBarTitle(JEJU), useUnmergedTree = true).assertExists()
        composeRule.titleInput().editableText() shouldBe MY_TITLE
        composeRule.descriptionInput().editableText() shouldBe WEEKEND
        composeRule.itemInput().editableText() shouldBe UMBRELLA
    }

    @Test
    fun `TC-a1ce754c-949a-40eb-854b-c8bb35324acb 입력을 바꾸지 않았어도 저장된 내용이 바뀌면 처음 채운 값을 유지한다`() {
        val environment = ChecklistDetailTestEnvironment()
        setScreen(environment)

        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(title = JEJU, description = WEEKDAY))
        composeRule.waitForIdle()

        composeRule.titleInput().editableText() shouldBe TRIP
        composeRule.descriptionInput().editableText() shouldBe WEEKEND
    }

    @Test
    fun `TC-b1fba11a-2793-40a4-b7df-24d0e36b311f 다른 경로에서 바뀐 체크 항목은 목록에 바로 나타난다`() {
        val passport = item(PASSPORT)
        val charger = item(CHARGER)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport))
        setScreen(environment)

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(passport, charger))
        composeRule.waitForIdle()
        composeRule.rowContentList() shouldBe listOf(PASSPORT, CHARGER)

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(charger))
        composeRule.waitForIdle()
        composeRule.rowContentList() shouldBe listOf(CHARGER)

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(charger.copy(isChecked = true)))
        composeRule.waitForIdle()
        composeRule.onNode(itemRow(CHARGER)).assertIsOn()
    }

    @Test
    fun `TC-fbda84ec-5ff3-4745-a058-3891d59f1884 뒤로가면 반영하지 않은 내용을 저장하지 않고 이전 화면으로 돌아간다`() {
        val environment = ChecklistDetailTestEnvironment()
        var navigateUpCount = 0
        setScreen(environment, navigateUp = { navigateUpCount += 1 })
        composeRule.titleInput().performTextReplacement(JEJU)
        composeRule.itemInput().performTextInput(UMBRELLA)

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 1
        verify(exactly = 0) { environment.checklistViewModel.update(detail = any()) }
        verify(exactly = 0) { environment.itemViewModel.add(content = any()) }
    }

    @Test
    fun `TC-242dc079-1a1c-47b4-98b5-7005f1e4baf3 수정 성공 피드백은 화면이 재생성되면 다시 표시하지 않는다`() {
        val environment = ChecklistDetailTestEnvironment()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { ScreenContent(environment = environment) }
        composeRule.waitForIdle()
        environment.effect.trySend(ChecklistDetailEffect.UpdateSucceeded)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_UPDATE_SUCCEEDED).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_UPDATE_SUCCEEDED).assertDoesNotExist()
    }

    @Test
    fun `TC-cd9bd4a2-901c-4541-b570-e90b7f824bd1 변경을 처리하거나 저장된 내용이 갱신되어도 보고 있던 화면 위치를 유지한다`() {
        val itemList = scrollItemList()
        val target = itemList[SCROLL_TARGET_INDEX]
        val environment = ChecklistDetailTestEnvironment(itemList = itemList)
        setScreen(environment)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(itemRow(target.content))
        composeRule.waitForIdle()
        val top = targetTop(target.content)

        composeRule.onNode(itemRow(target.content)).performClick()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = itemList.map { item -> if (item == target) item.copy(isChecked = true) else item })
        composeRule.waitForIdle()
        targetTop(target.content) shouldBe top

        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(TRIP, WEEKEND), isUpdateInProgress = true)
        composeRule.waitForIdle()
        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(JEJU, WEEKDAY))
        composeRule.waitForIdle()
        targetTop(target.content) shouldBe top
        composeRule.onNode(itemRow(itemList.first().content)).assertDoesNotExist()

        environment.itemUiState.value = environment.itemUiState.value.copy(isAddInProgress = true)
        composeRule.waitForIdle()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = environment.itemUiState.value.itemList + item(UMBRELLA), isAddInProgress = false)
        composeRule.waitForIdle()
        targetTop(target.content) shouldBe top

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = environment.itemUiState.value.itemList - itemList.last())
        composeRule.waitForIdle()
        targetTop(target.content) shouldBe top

        environment.itemUiState.value = environment.itemUiState.value.copy(isResetInProgress = true)
        composeRule.waitForIdle()
        environment.itemUiState.value =
            environment.itemUiState.value.copy(
                itemList =
                    environment.itemUiState.value.itemList
                        .map { item -> item.copy(isChecked = false) },
                isResetInProgress = false,
            )
        composeRule.waitForIdle()
        targetTop(target.content) shouldBe top

        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(JEJU, WEEKDAY), isDeleteInProgress = true)
        composeRule.waitForIdle()
        targetTop(target.content) shouldBe top
        composeRule.onNode(itemRow(itemList.first().content)).assertDoesNotExist()
    }

    @Test
    fun `TC-8e7f2d7c-9793-4755-b532-61076e324ce1 체크 안 된 항목 우선에서 체크를 해제하면 체크 안 된 묶음으로 옮겨진다`() {
        val a = item("A", isChecked = true)
        val b = item("B")
        val c = item("C", isChecked = true)
        val environment = uncheckedFirstEnvironment(listOf(b, a, c))

        composeRule.onNode(itemRow("C")).performClick()
        composeRule.waitForIdle()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(b, c.copy(isChecked = false), a))
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.toggle(id = c.id, isChecked = true) }
        composeRule.rowContentList() shouldBe listOf("B", "C", "A")
        composeRule.onNode(itemRow("C")).assertIsOff()
    }

    @Test
    fun `TC-8e7f2d7c-9793-4755-b532-61076e324ce1 체크 안 된 항목 우선에서 넣은 항목은 체크 안 된 묶음의 끝에 놓인다`() {
        val a = item("A", isChecked = true)
        val b = item("B")
        val environment = uncheckedFirstEnvironment(listOf(b, a))

        composeRule.itemInput().performTextInput("D")
        composeRule.itemInput().performImeAction()
        composeRule.waitForIdle()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(b, item("D"), a))
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.add(content = "D") }
        composeRule.rowContentList() shouldBe listOf("B", "D", "A")
    }

    @Test
    fun `TC-8e7f2d7c-9793-4755-b532-61076e324ce1 체크 안 된 항목 우선에서 항목을 빼도 남은 항목은 정렬 기준을 따른다`() {
        val a = item("A", isChecked = true)
        val b = item("B")
        val c = item("C")
        val environment = uncheckedFirstEnvironment(listOf(b, c, a))

        composeRule.onNode(removeButton("B")).performClick()
        composeRule.waitForIdle()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(c, a))
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.delete(itemId = b.id) }
        composeRule.rowContentList() shouldBe listOf("C", "A")
    }

    @Test
    fun `TC-8e7f2d7c-9793-4755-b532-61076e324ce1 체크 안 된 항목 우선에서 리셋하면 추가순으로 놓인다`() {
        val a = item("A", isChecked = true)
        val b = item("B")
        val c = item("C", isChecked = true)
        val environment = uncheckedFirstEnvironment(listOf(b, a, c))

        composeRule.onNodeWithContentDescription(DEFAULT_RESET).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_RESET_CONFIRM).performClick()
        composeRule.waitForIdle()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(a, b, c).map { item -> item.copy(isChecked = false) })
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.reset() }
        composeRule.rowContentList() shouldBe listOf("A", "B", "C")
    }

    @Test
    fun `TC-b2156b98-d08e-4d5d-9f05-d0b6dd102a65 리셋 확인이 열린 동안 체크된 항목이 모두 사라져도 확인은 열려 있고 확정해도 바뀌는 항목이 없다`() {
        val passport = item(PASSPORT, isChecked = true)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport))
        setScreen(environment)
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).performClick()
        composeRule.waitForIdle()

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(passport.copy(isChecked = false)))
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_RESET_CONFIRM).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.reset() }
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertDoesNotExist()
        composeRule.onNode(itemRow(PASSPORT)).assertIsOff()
    }

    private fun uncheckedFirstEnvironment(itemList: List<ChecklistItem>): ChecklistDetailTestEnvironment {
        val environment = ChecklistDetailTestEnvironment(itemList = itemList)
        environment.itemUiState.value = environment.itemUiState.value.copy(sort = ChecklistItemSort.UNCHECKED_FIRST)
        setScreen(environment)
        return environment
    }

    @Test
    fun `TC-b70b7617-9672-4dd8-b503-8da70f3cfce0 화면이 재생성되어도 입력, 정렬과 리셋 확인을 유지한다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)))
        environment.itemUiState.value = environment.itemUiState.value.copy(sort = ChecklistItemSort.UNCHECKED_FIRST)
        val restorationTester = StateRestorationTester(composeRule)
        val store = ManagedRetainedValuesStore()
        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = store) { ScreenContent(environment = environment) }
        }
        composeRule.waitForIdle()
        fillAndOpenReset()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.titleInput().editableText() shouldBe JEJU
        composeRule.descriptionInput().editableText() shouldBe SUMMER
        composeRule.itemInput().editableText() shouldBe UMBRELLA
        composeRule.onNodeWithText(DEFAULT_UNCHECKED_FIRST, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertIsDisplayed()
    }

    @Test
    fun `TC-fe48d4e7-76a4-42ae-8042-8a18d1d2f487 백그라운드에 다녀와도 입력, 정렬과 리셋 확인을 유지한다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)))
        environment.itemUiState.value = environment.itemUiState.value.copy(sort = ChecklistItemSort.UNCHECKED_FIRST)
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) { ScreenContent(environment = environment) }
        }
        composeRule.waitForIdle()
        fillAndOpenReset()

        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.RESUMED }
        composeRule.waitForIdle()

        composeRule.titleInput().editableText() shouldBe JEJU
        composeRule.descriptionInput().editableText() shouldBe SUMMER
        composeRule.itemInput().editableText() shouldBe UMBRELLA
        composeRule.onNodeWithText(DEFAULT_UNCHECKED_FIRST, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertIsDisplayed()
    }

    @Test
    fun `TC-2cfcc6bd-a03b-4d91-9d01-56e9147153ef 시스템이 앱을 되살리면 입력을 복원하고 리셋 확인을 다시 연다`() {
        val before = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)))
        val after = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)), id = before.id)
        val loadedState = after.uiState.value
        after.uiState.value = ChecklistDetailUiState.Loading
        var environment = before
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { ScreenContent(environment = environment) }
        composeRule.waitForIdle()
        fillAndOpenReset()

        environment = after
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        after.uiState.value = loadedState
        composeRule.waitForIdle()

        composeRule.titleInput().editableText() shouldBe JEJU
        composeRule.descriptionInput().editableText() shouldBe SUMMER
        composeRule.itemInput().editableText() shouldBe UMBRELLA
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertIsDisplayed()
    }

    @Test
    fun `TC-87db8289-3bab-4579-921c-97797d80ba47 정렬 선택 목록을 연 채 시스템이 앱을 되살리면 정렬 선택 목록이 다시 열린다`() {
        val before = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)))
        val after = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)), id = before.id)
        var environment = before
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { ScreenContent(environment = environment) }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_SORT).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(isSelectable() and hasText(DEFAULT_UNCHECKED_FIRST)).assertIsDisplayed()

        environment = after
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNode(isSelectable() and hasText(DEFAULT_ADDED_ORDER)).assertIsDisplayed()
        composeRule.onNode(isSelectable() and hasText(DEFAULT_UNCHECKED_FIRST)).assertIsDisplayed()
    }

    private fun assertCheckedItemOrder(
        sort: ChecklistItemSort,
        expected: List<String>,
    ) {
        val a = item("A")
        val b = item("B")
        val c = item("C")
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(a, b, c))
        environment.itemUiState.value = environment.itemUiState.value.copy(sort = sort)
        setScreen(environment)

        composeRule.onNode(itemRow("A")).performClick()
        composeRule.waitForIdle()
        val checked = listOf(a.copy(isChecked = true), b, c)
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = expected.map { content -> checked.first { item -> item.content == content } })
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.toggle(id = a.id, isChecked = false) }
        composeRule.rowContentList() shouldBe expected
        composeRule.onNode(itemRow("A")).assertIsOn()
    }

    private fun scrollItemList(): List<ChecklistItem> = List(SCROLL_ITEM_COUNT) { index -> item("item-${index.toString().padStart(length = 2, padChar = '0')}") }

    private fun selectUncheckedFirst() {
        composeRule.onNodeWithContentDescription(DEFAULT_SORT).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(isSelectable() and hasText(DEFAULT_UNCHECKED_FIRST)).performClick()
        composeRule.waitForIdle()
    }

    private fun fillAndOpenReset() {
        composeRule.titleInput().performTextReplacement(JEJU)
        composeRule.descriptionInput().performTextReplacement(SUMMER)
        composeRule.itemInput().performTextInput(UMBRELLA)
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertIsDisplayed()
    }

    @Test
    fun `TC-5d2eaa57-6b77-4ff5-864c-fc563eab34bc 대상 체크리스트가 삭제 상태가 되어도 입력이 남고 모든 동작을 실행할 수 있다`() {
        val passport = item(PASSPORT, isChecked = true)
        val charger = item(CHARGER)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport, charger))
        setScreen(environment)
        composeRule.titleInput().performTextReplacement(JEJU)
        composeRule.waitForIdle()

        // 삭제 상태로 바뀌어도 화면 상태는 같은 내용 표시 상태로 전달된다.
        environment.uiState.value = ChecklistDetailUiState.Content(id = environment.id, detail = ChecklistDetail(TRIP, WEEKEND))
        composeRule.waitForIdle()

        composeRule.titleInput().editableText() shouldBe JEJU
        composeRule.onNode(itemRow(PASSPORT)).performClick()
        composeRule.onNode(removeButton(CHARGER)).performClick()
        composeRule.itemInput().performTextInput(UMBRELLA)
        composeRule.onNodeWithContentDescription(DEFAULT_ITEM_ADD).performClick()
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).performClick()
        composeRule.onNodeWithText(DEFAULT_RESET_CONFIRM).performClick()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).performClick()
        composeRule.onNodeWithContentDescription(DEFAULT_DELETE).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.toggle(id = passport.id, isChecked = true) }
        verify(exactly = 1) { environment.itemViewModel.delete(itemId = charger.id) }
        verify(exactly = 1) { environment.itemViewModel.add(content = UMBRELLA) }
        verify(exactly = 1) { environment.itemViewModel.reset() }
        verify(exactly = 1) { environment.checklistViewModel.update(detail = ChecklistDetail(title = JEJU, description = WEEKEND)) }
        verify(exactly = 1) { environment.checklistViewModel.delete() }
    }

    @Test
    fun `TC-9fadccf2-e1cf-4678-bd7d-c79144f2b643 항목 넣기를 처리하는 동안 진행 상태를 표시하고 항목 입력과 다른 동작은 그대로 쓸 수 있다`() {
        val passport = item(PASSPORT)
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(passport))
        environment.itemUiState.value = environment.itemUiState.value.copy(isAddInProgress = true)
        setScreen(environment)

        composeRule.onNode(hasContentDescription(DEFAULT_ITEM_ADD) and hasProgressDescendant(), useUnmergedTree = true).assertExists()
        composeRule.itemInput().performTextInput(UMBRELLA)
        composeRule.onNode(itemRow(PASSPORT)).performClick()
        composeRule.waitForIdle()

        composeRule.itemInput().editableText() shouldBe UMBRELLA
        verify(exactly = 1) { environment.itemViewModel.toggle(id = passport.id, isChecked = false) }
    }

    @Test
    fun `TC-ebf22b3d-d198-4533-8b04-12b96691f7e9 지금 선택된 정렬을 다시 골라도 순서가 바뀌지 않는다`() {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item("A", isChecked = true), item("B"), item("C", isChecked = true)))
        setScreen(environment)

        composeRule.onNodeWithContentDescription(DEFAULT_SORT).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(isSelectable() and hasText(DEFAULT_ADDED_ORDER)).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(isSelectable() and hasText(DEFAULT_ADDED_ORDER)).assertDoesNotExist()
        verify(exactly = 0) { environment.itemViewModel.selectSort(sort = any()) }
        composeRule.rowContentList() shouldBe listOf("A", "B", "C")
    }

    @Test
    fun `TC-7884b5f4-c64b-4bb7-8b16-00b41bcbfcdc 정렬을 고른 뒤 항목이 모두 없어졌다가 다시 생겨도 고른 정렬을 유지한다`() {
        val a = item("A", isChecked = true)
        val b = item("B")
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(a, b))
        setScreen(environment)
        selectUncheckedFirst()
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = emptyList(), sort = ChecklistItemSort.UNCHECKED_FIRST)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_SORT).assertDoesNotExist()

        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = listOf(b, a))
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_UNCHECKED_FIRST, useUnmergedTree = true).assertExists()
        composeRule.rowContentList() shouldBe listOf("B", "A")
    }

    private fun SemanticsNodeInteractionsProvider.lastTextInput(): SemanticsNodeInteraction = onAllNodes(hasSetTextAction()).onLast()

    private fun assertItemAdded(add: () -> Unit) {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT)))
        setScreen(environment)
        composeRule.itemInput().performTextInput(UMBRELLA)
        composeRule.waitForIdle()

        add()
        composeRule.waitForIdle()
        environment.itemEffect.trySend(ChecklistDetailItemEffect.AddSucceeded)
        environment.itemUiState.value = environment.itemUiState.value.copy(itemList = environment.itemUiState.value.itemList + item(UMBRELLA))
        composeRule.waitForIdle()

        verify(exactly = 1) { environment.itemViewModel.add(content = UMBRELLA) }
        composeRule.onNode(itemRow(UMBRELLA)).assertIsOff()
        composeRule.itemInput().editableText() shouldBe ""
        composeRule.itemInput().assertIsFocused()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE).assertDoesNotExist()
    }

    private fun assertResetCancelled(close: () -> Unit) {
        val environment = ChecklistDetailTestEnvironment(itemList = listOf(item(PASSPORT, isChecked = true)))
        setScreen(environment)
        composeRule.onNodeWithContentDescription(DEFAULT_RESET).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertIsDisplayed()

        close()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_RESET_TITLE).assertDoesNotExist()
        verify(exactly = 0) { environment.itemViewModel.reset() }
        composeRule.onNode(itemRow(PASSPORT)).assertIsOn()
    }

    private fun targetTop(content: String): Float =
        composeRule
            .onNode(itemRow(content))
            .fetchSemanticsNode()
            .boundsInRoot
            .top

    private fun setScreen(
        environment: ChecklistDetailTestEnvironment,
        navigateUp: () -> Unit = {},
    ) {
        composeRule.setContent { ScreenContent(environment = environment, navigateUp = navigateUp) }
        composeRule.waitForIdle()
    }

    @androidx.compose.runtime.Composable
    private fun ScreenContent(
        environment: ChecklistDetailTestEnvironment,
        navigateUp: () -> Unit = {},
    ) {
        ChecklistTagTestTheme(resultEventBus = environment.resultEventBus) {
            ChecklistDetailScreen(
                navigateUp = navigateUp,
                navigateToTagAdd = { environment.tagAddCount += 1 },
                navigateToTagDetail = environment.navigatedTagIdList::add,
                tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                componentVisibleProvider = { ChecklistDetailScaffoldComponentVisible() },
                checklistViewModel = environment.checklistViewModel,
                itemViewModel = environment.itemViewModel,
                tagViewModel = environment.tagViewModel,
            )
        }
    }

    private fun topBarTitle(text: String): SemanticsMatcher = hasText(text) and !hasSetTextAction()

    private fun hasProgressDescendant(): androidx.compose.ui.test.SemanticsMatcher =
        androidx.compose.ui.test
            .hasAnyDescendant(progressIndicator())

    private companion object {
        const val DEFAULT_NAVIGATE_UP = "Navigate up"
        const val DEFAULT_RESET = "Uncheck all"
        const val DEFAULT_DELETE = "Delete checklist"
        const val DEFAULT_UPDATE = "Update checklist"
        const val DEFAULT_SORT = "List sort"
        const val DEFAULT_TITLE_LABEL = "Title"
        const val DEFAULT_DESCRIPTION_LABEL = "Description"
        const val DEFAULT_ITEM_LABEL = "New item"
        const val DEFAULT_ITEM_ADD = "Add item"
        const val DEFAULT_LOADING = "Loading checklist"
        const val DEFAULT_EMPTY_TITLE = "No items yet"
        const val DEFAULT_EMPTY_DESCRIPTION = "Use the field below to add an item."
        const val DEFAULT_RESET_TITLE = "Uncheck all items?"
        const val DEFAULT_RESET_TEXT = "All items stay in the checklist. Only their checks are cleared."
        const val DEFAULT_RESET_CONFIRM = "Reset"
        const val DEFAULT_RESET_CANCEL = "Cancel"
        const val DEFAULT_UPDATE_SUCCEEDED = "Checklist updated."
        const val DEFAULT_ADDED_ORDER = "Added order"
        const val DEFAULT_UNCHECKED_FIRST = "Unchecked first"
        const val DEFAULT_UNDO = "Undo"
        const val DEFAULT_CLEAR_TEXT = "Clear text"
        const val NEW_TITLE = "새 제목"
        const val MY_TITLE = "내 제목"
        const val JEJU = "제주 여행"
        const val WEEKDAY = "평일"
        const val SUMMER = "여름"
        const val SCROLL_ITEM_COUNT = 40
        const val SCROLL_TARGET_INDEX = 30
        const val ADDED_ITEM_COUNT = 10
        const val FORM_ITEM_COUNT = 3
        const val UMBRELLA_AND_RAINCOAT = "우산과 우비"
        const val HAT = "모자"
        val DEFAULT_DESCRIPTION_TAB_LIST = listOf("Input", "Preview")
    }
}
