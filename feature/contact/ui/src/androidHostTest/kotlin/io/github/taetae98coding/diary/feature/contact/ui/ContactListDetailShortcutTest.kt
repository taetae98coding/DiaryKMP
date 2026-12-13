@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.contact.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.scene.LocalListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.rememberDiaryListDetailSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailFocusNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.core.model.contact.ContactDetail
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailScreen
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailScreenTestHost
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailUiState
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailViewModel
import io.github.taetae98coding.diary.feature.contact.ui.detail.DEFAULT_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.contact.ui.detail.FIRST_CONTACT_ID
import io.github.taetae98coding.diary.feature.contact.ui.detail.prepareContactDetailTabViewModels
import io.github.taetae98coding.diary.feature.contact.ui.detail.screenTestViewModel
import io.github.taetae98coding.diary.feature.contact.ui.detail.testContentSharerFactory
import io.github.taetae98coding.diary.feature.contact.ui.home.ContactHomeScaffold
import io.github.taetae98coding.diary.feature.contact.ui.home.ContactHomeScaffoldEvent
import io.github.taetae98coding.diary.feature.contact.ui.home.contactPagingDataOf
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ContactListDetailShortcutTest {
    @get:Rule
    val composeRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

    private var contactAddCount = 0
    private var memoAddCount = 0

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-6e47dcd2-cd0a-48a3-a6f2-8d93d7f7a2a7 상세에 초점이 있으면 Cmd A는 메모 추가만 실행한다`() {
        setContactHomeWithDetail()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).requestFocus()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()

        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        memoAddCount shouldBe 1
        contactAddCount shouldBe 0
    }

    @Test
    fun `TC-63b93887-0c24-4301-a6b7-a3d55e1b4650 목록에 초점이 있으면 Cmd A는 연락처 추가만 실행한다`() {
        setContactHomeWithDetail()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).requestFocus()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_CONTACT_ADD_DESCRIPTION).requestFocus()
        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        contactAddCount shouldBe 1
        memoAddCount shouldBe 0
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp")
    fun `TC-689d9cb1-08a6-4b75-b974-e4049357c02d 목록으로 초점을 옮긴 뒤 화면이 다시 만들어지면 Cmd A는 연락처 추가만 실행한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        setContactHomeWithDetailInListDetailScene(restorationTester = restorationTester)
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).requestFocus()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_CONTACT_ADD_DESCRIPTION).requestFocus()
        composeRule.onNodeWithContentDescription(DEFAULT_CONTACT_ADD_DESCRIPTION).assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        contactAddCount shouldBe 1
        memoAddCount shouldBe 0
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp")
    fun `TC-36fb4d0a-cc76-42a2-9e4c-fbc27477404d 상세에 초점을 둔 채 화면이 다시 만들어지면 Cmd A는 메모 추가만 실행한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        setContactHomeWithDetailInListDetailScene(restorationTester = restorationTester)
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).requestFocus()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        memoAddCount shouldBe 1
        contactAddCount shouldBe 0
    }

    private fun setContactHomeWithDetail() {
        val viewModels = prepareViewModels()

        composeRule.setContent {
            ContactDetailScreenTestHost {
                Row {
                    ContactHome(viewModels = viewModels, modifier = Modifier.weight(1F).fillMaxHeight())
                    ContactDetail(viewModels = viewModels, modifier = Modifier.weight(1F).fillMaxHeight())
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun setContactHomeWithDetailInListDetailScene(restorationTester: StateRestorationTester) {
        val viewModels = prepareViewModels()
        val backStack = mutableStateListOf<Any>(ContactHomeTestKey, ContactDetailTestKey)

        restorationTester.setContent {
            ContactDetailScreenTestHost {
                val holder = rememberListDetailPlaceholderStateHolder()

                CompositionLocalProvider(LocalListDetailPlaceholderStateHolder provides holder) {
                    NavDisplay(
                        backStack = backStack,
                        sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                        entryDecorators =
                            listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberListDetailPlaceholderNavEntryDecorator(holder),
                                rememberListDetailFocusNavEntryDecorator(holder),
                            ),
                        entryProvider =
                            entryProvider {
                                entry<ContactHomeTestKey>(metadata = ListDetailSceneStrategy.listPane(sceneKey = ContactHomeTestKey)) { ContactHome(viewModels = viewModels) }
                                entry<ContactDetailTestKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = ContactHomeTestKey)) {
                                    ContactDetail(viewModels = viewModels)
                                }
                            },
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun prepareViewModels(): HostViewModels {
        prepareContactDetailTabViewModels()

        return HostViewModels(
            detailViewModel = screenTestViewModel(uiState = MutableStateFlow(ContactDetailUiState.Content(id = FIRST_CONTACT_ID, detail = ContactDetail.EMPTY.copy(name = CONTACT_NAME)))),
            contactPagingDataFlow = MutableStateFlow(contactPagingDataOf(emptyList())),
        )
    }

    @Composable
    private fun ContactHome(
        viewModels: HostViewModels,
        modifier: Modifier = Modifier,
    ) {
        ContactHomeScaffold(
            onEvent = { event -> if (event is ContactHomeScaffoldEvent.ClickAdd) contactAddCount += 1 },
            onContactListEvent = {},
            modifier = modifier,
            contactPagingItems = viewModels.contactPagingDataFlow.collectAsLazyPagingItems(),
        )
    }

    @Composable
    private fun ContactDetail(
        viewModels: HostViewModels,
        modifier: Modifier = Modifier,
    ) {
        ContactDetailScreen(
            navigateUp = {},
            navigateToTagAdd = {},
            navigateToTagDetail = {},
            navigateToMemoAdd = { memoAddCount += 1 },
            navigateToMemoDetail = {},
            navigateToMemoFinishedList = {},
            id = FIRST_CONTACT_ID,
            tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
            componentVisibleProvider = { ContactDetailScaffoldComponentVisible(isNavigateUpButtonVisible = false) },
            contactViewModel = viewModels.detailViewModel,
            tagViewModel = detailTagScreenTestViewModel(),
            contentSharerFactory = testContentSharerFactory(),
            modifier = modifier,
        )
    }

    private fun SemanticsNodeInteraction.performAddShortcut() {
        performKeyInput {
            keyDown(Key.MetaLeft)
            keyDown(Key.A)
            keyUp(Key.A)
            keyUp(Key.MetaLeft)
        }
    }

    private class HostViewModels(
        val detailViewModel: ContactDetailViewModel,
        val contactPagingDataFlow: MutableStateFlow<PagingData<ContactListItem>>,
    )

    private data object ContactHomeTestKey

    private data object ContactDetailTestKey

    private companion object {
        const val CONTACT_NAME = "ContactListDetailShortcut"
        const val DEFAULT_CONTACT_ADD_DESCRIPTION = "Add contact"
    }
}
