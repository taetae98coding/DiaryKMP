package io.github.taetae98coding.diary.feature.tag.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.domain.tag.usecase.AddTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.tag.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.tag.ui.link.TagLinkInputUiState
import io.github.taetae98coding.diary.feature.tag.ui.link.WORK_TAG_TITLE
import io.github.taetae98coding.diary.feature.tag.ui.link.testTag
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
class TagAddScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-7173bc30-c018-4351-a5f3-8c2fcfed49ad 진입하면 제목 입력 칸에 초점이 맞춰지고 이모지 입력에는 맞춰지지 않는다`() {
        setTagAddScreen(viewModel = screenTestViewModel())

        composeRule.waitForIdle()

        composeRule.titleInput().assertIsFocused()
        composeRule.emojiInput().assertIsNotFocused()
    }

    @Test
    fun `TC-a294018e-22e5-4d8f-9992-ba8a2a01b30e 뒤로가기 버튼을 선택하면 TagHome으로 돌아가는 행동을 실행한다`() {
        var navigateUpCount = 0
        setTagAddScreen(
            viewModel = screenTestViewModel(),
            navigateUp = { navigateUpCount += 1 },
        )

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()

        navigateUpCount shouldBe 1
    }

    @Test
    fun `TC-5c715465-e883-49f7-aa9a-8ed95e648264 추가 버튼으로 성공하면 입력을 초기화하고 다음 컬러와 제목 초점을 표시한다`() {
        assertSuccessResetsInput {
            composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        }
    }

    @Test
    fun `TC-5c715465-e883-49f7-aa9a-8ed95e648264 단축키로 성공하면 입력을 초기화하고 다음 컬러와 제목 초점을 표시한다`() {
        assertSuccessResetsInput {
            composeRule.titleInput().performKeyInput {
                keyDown(Key.MetaLeft)
                keyDown(Key.Enter)
                keyUp(Key.Enter)
                keyUp(Key.MetaLeft)
            }
        }
    }

    @Test
    fun `TC-6061009f-577f-4c8a-9cb8-59f2cab8e788 제목이 비어 있으면 설명과 컬러를 유지하고 제목에 다시 초점을 맞춘다`() {
        assertTitleBlankRetainsInput(initialTitle = "")
    }

    @Test
    fun `TC-6061009f-577f-4c8a-9cb8-59f2cab8e788 제목이 공백이면 모든 입력을 유지하고 제목에 다시 초점을 맞춘다`() {
        assertTitleBlankRetainsInput(initialTitle = WHITESPACE_TITLE)
    }

    @Test
    fun `TC-b75586a7-db04-44b8-8ced-941432459176 추가에 성공하면 제목 입력으로 초점을 옮긴다`() {
        assertFocusMovesToTitle(effect = TagAddEffect.AddSucceeded(id = Uuid.random()))
    }

    @Test
    fun `TC-59c63933-4a05-4f37-9a83-6f968ec8ac92 제목 미입력으로 추가하면 제목 입력으로 초점을 옮긴다`() {
        assertFocusMovesToTitle(effect = TagAddEffect.TitleBlank)
    }

    @Test
    fun `TC-6756eb0e-622e-4c00-970e-723dc99961cc 화면이 회전하거나 창 크기가 바뀌어도 이모지 제목 설명 컬러와 고른 연결을 유지한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        val viewModel = screenTestViewModel()
        val linkedTag = testTag(title = WORK_TAG_TITLE)
        // 고른 연결은 회전 중에도 살아 있는 상태 보관자가 들고 있다.
        val linkViewModel =
            screenTestLinkViewModel(
                uiState = MutableStateFlow(TagLinkInputUiState(linkedTagList = listOf(linkedTag))),
                selectionUiState = MutableStateFlow(TagAddLinkSelectionUiState(linkedTagIdSet = setOf(linkedTag.id))),
            )
        restorationTester.setContent {
            TagAddScreenTestTheme {
                TagAddScreen(
                    isEntryFocusRequested = true,
                    navigateToTagAdd = {},
                    addedResultRequestKey = null,
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    navigateToDetail = {},
                    addViewModel = viewModel,
                    linkViewModel = linkViewModel,
                    componentVisibleProvider = { TagAddScaffoldComponentVisible() },
                )
            }
        }

        val initialColorHex = currentColorHex()
        composeRule.onNodeWithText(initialColorHex, substring = true).performScrollTo().performClick()
        composeRule.onNode(hasSetTextAction() and hasText(initialColorHex)).performTextReplacement(BLUE_HEX)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_CONFIRM).performClick()
        composeRule.waitForIdle()
        composeRule.inputEmoji(emoji = TYPED_EMOJI)
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.descriptionInput().performTextInput(TYPED_DESCRIPTION)
        composeRule.onNode(hasHexText() and hasClickAction()).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(TYPED_TITLE).assertExists()
        composeRule.emojiInput().assert(hasText(TYPED_EMOJI))
        composeRule.descriptionInput().assert(hasText(TYPED_DESCRIPTION))
        composeRule.onNodeWithText(BLUE_HEX, substring = true).assertExists()
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
    }

    @Test
    fun `TC-d26f834f-e81a-4a0c-a23c-51a386bb0682 메모리 정리 뒤 복원하면 입력 내용과 고른 연결을 모두 복원한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        val viewModel = screenTestViewModel()
        val linkedTag = testTag(title = Arb.alphanumericString(prefix = "LinkedTag").next())
        val typedTitle = Arb.alphanumericString(prefix = "TagTitle").next()
        val typedDescription = Arb.alphanumericString(prefix = "TagDescription").next()
        val savedStateHandle = SavedStateHandle()
        var nextLinkViewModel = realLinkViewModel(tagList = listOf(linkedTag), savedStateHandle = savedStateHandle)
        lateinit var linkViewModel: TagAddLinkViewModel
        restorationTester.setContent {
            // 메모리 정리 뒤에는 ViewModel도 새로 만들어지므로, 복원으로 컴포지션을 다시 만들 때만 저장된 값으로 만든 새 ViewModel을 받게 한다.
            linkViewModel = remember { nextLinkViewModel }
            TagAddScreenTestTheme {
                TagAddScreen(
                    isEntryFocusRequested = true,
                    navigateToTagAdd = {},
                    addedResultRequestKey = null,
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    navigateToDetail = {},
                    addViewModel = viewModel,
                    linkViewModel = linkViewModel,
                    componentVisibleProvider = { TagAddScaffoldComponentVisible() },
                )
            }
        }
        composeRule.runOnIdle { linkViewModel.link(id = linkedTag.id) }
        val initialColorHex = currentColorHex()
        composeRule.onNodeWithText(initialColorHex, substring = true).performScrollTo().performClick()
        composeRule.onNode(hasSetTextAction() and hasText(initialColorHex)).performTextReplacement(BLUE_HEX)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_CONFIRM).performClick()
        composeRule.waitForIdle()
        composeRule.inputEmoji(emoji = TYPED_EMOJI)
        composeRule.titleInput().performTextInput(typedTitle)
        composeRule.descriptionInput().performTextInput(typedDescription)
        composeRule.onNodeWithText(linkedTag.detail.title).assertExists()
        val linkViewModelBeforeRestore = linkViewModel
        // 시스템이 앱을 정리하면 SavedStateHandle도 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
        nextLinkViewModel =
            realLinkViewModel(
                tagList = listOf(linkedTag),
                savedStateHandle = SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }),
            )

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.titleInput().assert(hasText(typedTitle))
        composeRule.emojiInput().assert(hasText(TYPED_EMOJI))
        composeRule.descriptionInput().assert(hasText(typedDescription))
        composeRule.onNodeWithText(BLUE_HEX, substring = true).assertExists()
        composeRule.onNodeWithText(linkedTag.detail.title).assertExists()
        composeRule.runOnIdle {
            (linkViewModel === linkViewModelBeforeRestore) shouldBe false
            linkViewModel.selectionUiState.value.linkedTagIdSet shouldBe setOf(linkedTag.id)
        }
    }

    @Test
    fun `TC-7ba61220-06e2-42de-8f81-2b9454545a6e 저장에 실패하면 안내 없이 작성 내용과 고른 연결을 유지하고 같은 내용으로 다시 추가할 수 있다`() {
        val linkedTag = testTag(title = WORK_TAG_TITLE)
        val useCase = mockk<AddTagUseCase>()
        coEvery { useCase(any()) } returns Result.failure(IllegalStateException("저장 실패"))
        composeRule.setContent {
            TagAddScreenTestTheme {
                TagAddScreen(
                    isEntryFocusRequested = true,
                    navigateToTagAdd = {},
                    addedResultRequestKey = null,
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    navigateToDetail = {},
                    addViewModel = TagAddViewModel(addTagUseCase = useCase),
                    linkViewModel =
                        screenTestLinkViewModel(
                            uiState = MutableStateFlow(TagLinkInputUiState(linkedTagList = listOf(linkedTag))),
                            selectionUiState = MutableStateFlow(TagAddLinkSelectionUiState(linkedTagIdSet = setOf(linkedTag.id))),
                        ),
                    componentVisibleProvider = { TagAddScaffoldComponentVisible() },
                )
            }
        }
        changeColor(hex = BLUE_HEX)
        composeRule.inputEmoji(emoji = TYPED_EMOJI)
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.descriptionInput().performTextInput(TYPED_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_ADD_SUCCEEDED_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_TITLE_BLANK_MESSAGE).assertDoesNotExist()
        composeRule.emojiInput().assert(hasText(TYPED_EMOJI))
        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.descriptionInput().assert(hasText(TYPED_DESCRIPTION))
        currentColorHex() shouldBe BLUE_HEX
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        val expected =
            AddTagUseCase.Parameter(
                detail =
                    TagDetail(
                        emoji = TYPED_EMOJI,
                        title = TYPED_TITLE,
                        description = TYPED_DESCRIPTION,
                        color = BLUE_COLOR,
                    ),
                linkedTagIdSet = setOf(linkedTag.id),
            )
        coVerify(exactly = 2) { useCase(expected) }
    }

    @Test
    fun `TC-517526f6-8822-45ae-83e9-f4838625f001 추가를 실행하면 처리가 끝날 때까지 진행 상태를 표시한다`() {
        val addResult = CompletableDeferred<Result<Uuid>>()
        val useCase = mockk<AddTagUseCase>()
        coEvery { useCase(any()) } coAnswers { addResult.await() }
        setTagAddScreen(viewModel = TagAddViewModel(addTagUseCase = useCase))
        composeRule.onNode(addProgressMatcher(), useUnmergedTree = true).assertDoesNotExist()

        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(addProgressMatcher(), useUnmergedTree = true).assertExists()

        addResult.complete(Result.success(Arb.kotlinUuid().next()))
        composeRule.waitForIdle()

        composeRule.onNode(addProgressMatcher(), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `TC-067aa72f-abbf-4a8d-aaf1-a3f1e1f1bb4b 컬러를 바꾸지 않고 추가하면 처음 제시한 컬러로 추가를 요청한다`() {
        val viewModel = screenTestViewModel()
        val detailSlot = slot<TagDetail>()
        every { viewModel.add(capture(detailSlot), any()) } just Runs
        setTagAddScreen(viewModel = viewModel)
        val initialColorHex = currentColorHex()

        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        "#%06X".format(detailSlot.captured.color.toInt() and RGB_MASK) shouldBe initialColorHex
        detailSlot.captured.description shouldBe ""
    }

    // 앱을 다시 실행하면 저장해 둔 화면 상태도, 화면 상태를 들고 있던 객체도 없으므로 새 키와 새 인스턴스로 화면을 다시 구성한다.
    @Test
    fun `TC-7ba682b6-cecf-49fb-9305-f7eb447753cf 앱을 다시 실행한 뒤 새로 진입하면 새로운 입력 상태로 시작한다`() {
        var launchCount by mutableIntStateOf(0)
        composeRule.setContent {
            key(launchCount) {
                TagAddScreenTestTheme {
                    TagAddScreen(
                        isEntryFocusRequested = true,
                        navigateToTagAdd = {},
                        addedResultRequestKey = null,
                        tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                        navigateUp = {},
                        navigateToDetail = {},
                        addViewModel = remember { screenTestViewModel() },
                        linkViewModel = remember { screenTestLinkViewModel() },
                        componentVisibleProvider = { TagAddScaffoldComponentVisible() },
                    )
                }
            }
        }
        changeColor(hex = BLUE_HEX)
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.descriptionInput().performTextInput(TYPED_DESCRIPTION)
        composeRule.waitForIdle()
        currentColorHex() shouldBe BLUE_HEX

        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(TYPED_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(TYPED_DESCRIPTION).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(""))
        composeRule.descriptionInput().assert(hasText(""))
        // 새 무작위 컬러가 고른 컬러와 우연히 같을 확률은 약 1,600만 분의 1이라 새 컬러 제시를 값의 변화로 판정한다.
        currentColorHex() shouldNotBe BLUE_HEX
    }

    // 화면을 떠나면 저장해 둔 화면 상태도, 화면 상태를 들고 있던 객체도 사라지므로 다시 진입한 화면은 새 키와 새 인스턴스로 구성한다.
    @Test
    fun `TC-a54f9661-82c2-4fe5-a8b0-b48a904eac4c 추가를 실행하지 않고 화면을 떠나면 입력한 내용은 저장되지 않고 사라진다`() {
        val linkedTag = testTag(title = WORK_TAG_TITLE)
        val addTagUseCase = mockk<AddTagUseCase>()
        coEvery { addTagUseCase(any()) } returns Result.success(Arb.kotlinUuid().next())
        val enteredAddViewModelList = List(ENTRY_COUNT) { TagAddViewModel(addTagUseCase = addTagUseCase) }
        val enteredLinkViewModelList = List(ENTRY_COUNT) { realLinkViewModel(tagList = listOf(linkedTag)) }
        var entryCount by mutableIntStateOf(0)
        var navigateUpCount = 0
        composeRule.setContent {
            key(entryCount) {
                TagAddScreenTestTheme {
                    TagAddScreen(
                        isEntryFocusRequested = true,
                        navigateToTagAdd = {},
                        addedResultRequestKey = null,
                        tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                        navigateUp = { navigateUpCount += 1 },
                        navigateToDetail = {},
                        addViewModel = enteredAddViewModelList[entryCount],
                        linkViewModel = enteredLinkViewModelList[entryCount],
                        componentVisibleProvider = { TagAddScaffoldComponentVisible() },
                    )
                }
            }
        }
        composeRule.runOnIdle { enteredLinkViewModelList[0].link(id = linkedTag.id) }
        composeRule.inputEmoji(emoji = TYPED_EMOJI)
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.descriptionInput().performTextInput(TYPED_DESCRIPTION)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        coVerify(exactly = 0) { addTagUseCase(any()) }

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        navigateUpCount shouldBe 1
        composeRule.runOnIdle { entryCount += 1 }
        composeRule.waitForIdle()

        coVerify(exactly = 0) { addTagUseCase(any()) }
        composeRule.emojiInput().assert(hasText(DEFAULT_EMOJI_LABEL))
        composeRule.titleInput().assert(hasText(""))
        composeRule.descriptionInput().assert(hasText(""))
        composeRule.onNodeWithText(TYPED_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertDoesNotExist()
        composeRule.runOnIdle {
            enteredLinkViewModelList[1]
                .selectionUiState.value.linkedTagIdSet
                .shouldBeEmpty()
        }
    }

    private fun assertFocusMovesToTitle(effect: TagAddEffect) {
        val effectChannel = Channel<TagAddEffect>(capacity = Channel.BUFFERED)
        val viewModel = screenTestViewModel(effect = effectChannel.receiveAsFlow())
        every { viewModel.add(any(), any()) } answers { effectChannel.trySend(effect).getOrThrow() }
        setTagAddScreen(viewModel = viewModel)

        composeRule.descriptionInput().performTextInput(TYPED_DESCRIPTION)
        composeRule.descriptionInput().assertIsFocused()

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.titleInput().assertIsFocused()
        composeRule.descriptionInput().assertIsNotFocused()
    }

    private fun assertSuccessResetsInput(triggerAdd: () -> Unit) {
        val effect = Channel<TagAddEffect>(capacity = Channel.BUFFERED)
        val viewModel = screenTestViewModel(effect = effect.receiveAsFlow())
        every { viewModel.add(any(), any()) } answers { effect.trySend(TagAddEffect.AddSucceeded(id = Uuid.random())).getOrThrow() }
        setTagAddScreen(viewModel = viewModel)

        changeColor(hex = BLUE_HEX)
        composeRule.inputEmoji(emoji = TYPED_EMOJI)
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.descriptionInput().performTextInput(TYPED_DESCRIPTION)
        currentColorHex() shouldBe BLUE_HEX

        triggerAdd()
        composeRule.waitForIdle()

        verify(exactly = 1) { viewModel.add(any(), any()) }
        composeRule.onNodeWithText(TYPED_TITLE).assertDoesNotExist()
        composeRule.emojiInput().assert(hasText(DEFAULT_EMOJI_LABEL))
        composeRule.descriptionInput().assert(hasText(""))
        // 새 무작위 컬러가 고른 컬러와 우연히 같을 확률은 약 1,600만 분의 1이라 새 컬러 제시를 값의 변화로 판정한다.
        currentColorHex() shouldNotBe BLUE_HEX
        composeRule.titleInput().assertIsFocused()
    }

    private fun changeColor(hex: String) {
        val currentHex = currentColorHex()
        composeRule.onNodeWithText(currentHex, substring = true).performScrollTo().performClick()
        composeRule.onNode(hasSetTextAction() and hasText(currentHex)).performTextReplacement(hex)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_CONFIRM).performClick()
        composeRule.waitForIdle()
    }

    private fun assertTitleBlankRetainsInput(initialTitle: String) {
        val effect = Channel<TagAddEffect>(capacity = Channel.BUFFERED)
        val viewModel = screenTestViewModel(effect = effect.receiveAsFlow())
        every { viewModel.add(any(), any()) } answers { effect.trySend(TagAddEffect.TitleBlank).getOrThrow() }
        setTagAddScreen(viewModel = viewModel)

        if (initialTitle.isNotEmpty()) {
            composeRule.titleInput().performTextInput(initialTitle)
        }
        composeRule.inputEmoji(emoji = TYPED_EMOJI)
        composeRule.descriptionInput().performTextInput(TYPED_DESCRIPTION)
        val initialColorHex = currentColorHex()

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { viewModel.add(any(), any()) }
        composeRule
            .titleInput()
            .assert(hasText(initialTitle))
            .assertIsFocused()
        composeRule.emojiInput().assert(hasText(TYPED_EMOJI))
        composeRule.descriptionInput().assert(hasText(TYPED_DESCRIPTION))
        composeRule.onNodeWithText(initialColorHex, substring = true).assertExists()
    }

    private fun realLinkViewModel(
        tagList: List<Tag>,
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): TagAddLinkViewModel {
        val pageTagUseCase = mockk<PageTagUseCase>()
        every { pageTagUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.empty()))
        val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
        every { getSelectedTagUseCase(parameter = any()) } answers {
            val tagIdSet = firstArg<Set<Uuid>>()
            flowOf(Result.success(tagList.filter { tag -> tag.id in tagIdSet }))
        }
        return TagAddLinkViewModel(savedStateHandle = savedStateHandle, pageTagUseCase = pageTagUseCase, getSelectedTagUseCase = getSelectedTagUseCase)
    }

    private fun currentColorHex(): String =
        composeRule
            .onNode(hasHexText() and hasClickAction())
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .firstNotNullOf { text -> hexRegex.find(text.text)?.value }

    private fun setTagAddScreen(
        viewModel: TagAddViewModel,
        navigateUp: () -> Unit = {},
    ) {
        composeRule.setContent {
            TagAddScreenTestTheme {
                TagAddScreen(
                    isEntryFocusRequested = true,
                    navigateToTagAdd = {},
                    addedResultRequestKey = null,
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = navigateUp,
                    navigateToDetail = {},
                    addViewModel = viewModel,
                    linkViewModel = screenTestLinkViewModel(),
                    componentVisibleProvider = { TagAddScaffoldComponentVisible() },
                )
            }
        }
    }

    public companion object {
        private const val TYPED_TITLE = "TagTitleInput"
        private const val TYPED_DESCRIPTION = "TagDescriptionInput"
        private const val TYPED_EMOJI = "\uD83C\uDFC3"
        private const val WHITESPACE_TITLE = "   "
        private const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        private const val DEFAULT_ADD_BUTTON_DESCRIPTION = "Add tag"
        private const val DEFAULT_CONFIRM = "Confirm"
        private const val BLUE_HEX = "#0000FF"
        private val BLUE_COLOR: Long = 0xFF0000FF.toInt().toLong()
        private const val DEFAULT_ADD_SUCCEEDED_MESSAGE = "Tag added."
        private const val DEFAULT_TITLE_BLANK_MESSAGE = "Please enter a title."
        private const val RGB_MASK = 0xFFFFFF
        private const val ENTRY_COUNT = 2

        private val hexRegex = Regex(pattern = "#[0-9A-F]{6}")

        private fun addProgressMatcher(): SemanticsMatcher = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate).and(hasAnyAncestor(hasContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION)))

        private fun hasHexText(): SemanticsMatcher =
            SemanticsMatcher(description = "Hex color text") { node ->
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    ?.any { hexRegex.containsMatchIn(it.text) } == true
            }
    }
}

@RunWith(RobolectricTestRunner::class)
class TagAddScreenMessageTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-c7217b52-27a1-464a-b12d-007ce3057594 기본 환경 추가 성공 안내`() {
        assertMessage(effect = TagAddEffect.AddSucceeded(id = Uuid.random()), expectedMessage = DEFAULT_ADD_SUCCEEDED_MESSAGE)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-c7217b52-27a1-464a-b12d-007ce3057594 한국어 추가 성공 안내`() {
        assertMessage(effect = TagAddEffect.AddSucceeded(id = Uuid.random()), expectedMessage = KOREAN_ADD_SUCCEEDED_MESSAGE)
    }

    @Test
    fun `TC-7ca9cee2-f50c-417f-935d-95a116d2bf92 기본 환경 제목 미입력 안내`() {
        assertMessage(effect = TagAddEffect.TitleBlank, expectedMessage = DEFAULT_TITLE_BLANK_MESSAGE)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-7ca9cee2-f50c-417f-935d-95a116d2bf92 한국어 제목 미입력 안내`() {
        assertMessage(effect = TagAddEffect.TitleBlank, expectedMessage = KOREAN_TITLE_BLANK_MESSAGE)
    }

    private fun assertMessage(
        effect: TagAddEffect,
        expectedMessage: String,
    ) {
        val effectChannel = Channel<TagAddEffect>(capacity = Channel.BUFFERED)
        val viewModel = screenTestViewModel(effect = effectChannel.receiveAsFlow())
        every { viewModel.add(any(), any()) } answers { effectChannel.trySend(effect).getOrThrow() }
        composeRule.setContent {
            TagAddScreenTestTheme {
                TagAddScreen(
                    isEntryFocusRequested = true,
                    navigateToTagAdd = {},
                    addedResultRequestKey = null,
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    navigateToDetail = {},
                    addViewModel = viewModel,
                    linkViewModel = screenTestLinkViewModel(),
                    componentVisibleProvider = { TagAddScaffoldComponentVisible() },
                )
            }
        }

        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.titleInput().performKeyInput {
            keyDown(Key.MetaLeft)
            keyDown(Key.Enter)
            keyUp(Key.Enter)
            keyUp(Key.MetaLeft)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(expectedMessage).assertExists()
    }

    public companion object {
        private const val TYPED_TITLE = "TagTitleInput"
        private const val DEFAULT_ADD_SUCCEEDED_MESSAGE = "Tag added."
        private const val KOREAN_ADD_SUCCEEDED_MESSAGE = "태그가 추가되었습니다."
        private const val DEFAULT_TITLE_BLANK_MESSAGE = "Please enter a title."
        private const val KOREAN_TITLE_BLANK_MESSAGE = "제목을 입력해 주세요."
    }
}
