package io.github.taetae98coding.diary.feature.checklist.ui.add

import androidx.compose.runtime.remember
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.paging.PagingData
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.checklist.ui.ChecklistTagTestTheme
import io.github.taetae98coding.diary.feature.checklist.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.checklist.ui.addTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.checklist.ui.clickEntityTagInput
import io.github.taetae98coding.diary.feature.checklist.ui.detail.descriptionInput
import io.github.taetae98coding.diary.feature.checklist.ui.detail.itemInput
import io.github.taetae98coding.diary.feature.checklist.ui.detail.titleInput
import io.github.taetae98coding.diary.feature.checklist.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.feature.checklist.ui.sendTagAddedResult
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class ChecklistAddTagInputTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-f4697366-0c8b-4af7-85b9-49425cd1b02d 추가에 성공해도 고른 태그는 유지한다`() {
        val tag = Arb.tag(title = SELECTED_TAG_TITLE).next()
        val viewModel = succeedingViewModel()
        setScreen(viewModel = viewModel, tagViewModel = addTagScreenTestViewModel(tagList = listOf(tag)))
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.waitForIdle()

        clickAdd()

        composeRule.titleInput().assert(hasText(""))
        composeRule.onNodeWithText(SELECTED_TAG_TITLE).assertExists()
        verify(exactly = 1) { viewModel.add(detail = any(), itemContentList = any(), tagIdSet = setOf(tag.id)) }
    }

    @Test
    fun `TC-b12e27fa-50c0-48cb-91fe-b46336c19d2d 화면이 재생성되어도 고른 태그가 유지된다`() {
        val tag = Arb.tag(title = SELECTED_TAG_TITLE).next()
        val tagViewModel = addTagScreenTestViewModel(tagList = listOf(tag))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            ChecklistTagTestTheme {
                ChecklistAddScreen(
                    isEntryFocusRequested = true,
                    navigateUp = {},
                    navigateToTagAdd = {},
                    navigateToTagDetail = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    componentVisibleProvider = { ChecklistAddScaffoldComponentVisible() },
                    addViewModel = relaxedViewModel(),
                    tagViewModel = tagViewModel,
                )
            }
        }
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(SELECTED_TAG_TITLE).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.onNodeWithText(SELECTED_TAG_TITLE).assertExists()
    }

    @Test
    fun `TC-de45b55f-01f5-4d78-9e0c-a14acc5abd19 TagDetail 체크리스트 탭에서 진입했으면 복원 뒤 입력과 그 탭의 태그, 더 고른 태그가 남는다`() {
        assertMemoryRestore(initialTag = Arb.tag(title = INITIAL_TAG_TITLE).next())
    }

    @Test
    fun `TC-de45b55f-01f5-4d78-9e0c-a14acc5abd19 ChecklistHome에서 진입했으면 복원 뒤 입력과 고른 태그가 남는다`() {
        assertMemoryRestore(initialTag = null)
    }

    @Test
    fun `TagAdd 화면에서 추가한 태그가 돌아오면 고른 태그로 더한다`() {
        val addedTag = Arb.tag(title = SELECTED_TAG_TITLE).next()
        val tagViewModel = addTagScreenTestViewModel()
        val resultEventBus = ResultEventBus()
        setScreen(tagViewModel = tagViewModel, resultEventBus = resultEventBus)

        resultEventBus.sendTagAddedResult(id = addedTag.id)
        composeRule.waitForIdle()

        verify(exactly = 1) { tagViewModel.add(tagId = addedTag.id) }
    }

    @Test
    fun `고를 수 있는 태그가 없으면 태그 추가 칩이 TagAdd 이동을 요청한다`() {
        var tagAddCount = 0
        setScreen(navigateToTagAdd = { tagAddCount += 1 })

        composeRule.clickEntityTagInput()

        tagAddCount shouldBe 1
    }

    private fun assertMemoryRestore(initialTag: Tag?) {
        val otherTag = Arb.tag(title = OTHER_TAG_TITLE).next()
        val allTagList = listOfNotNull(initialTag, otherTag)
        val tagViewModelList = mutableListOf<EntityAddTagViewModel>()
        val savedStateHandleList = mutableListOf<SavedStateHandle>()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            val tagViewModel =
                remember {
                    val savedStateHandle = savedStateHandleList.lastOrNull()?.restored() ?: SavedStateHandle()
                    savedStateHandleList += savedStateHandle
                    tagViewModel(initialTagId = initialTag?.id, allTagList = allTagList, savedStateHandle = savedStateHandle).also(tagViewModelList::add)
                }

            ChecklistTagTestTheme {
                ChecklistAddScreen(
                    isEntryFocusRequested = true,
                    navigateUp = {},
                    navigateToTagAdd = {},
                    navigateToTagDetail = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    componentVisibleProvider = { ChecklistAddScaffoldComponentVisible() },
                    addViewModel = remember { relaxedViewModel() },
                    tagViewModel = tagViewModel,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.descriptionInput().performTextInput(TYPED_DESCRIPTION)
        composeRule.itemInput().performTextInput(ADDED_ITEM)
        composeRule.itemInput().performImeAction()
        composeRule.waitForIdle()
        composeRule.itemInput().assert(hasText(""))
        composeRule.onNodeWithText(ADDED_ITEM).assertExists()
        composeRule.runOnIdle { tagViewModelList.last().add(tagId = otherTag.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        tagViewModelList.size shouldBe 2
        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.descriptionInput().assert(hasText(TYPED_DESCRIPTION))
        composeRule.onNodeWithText(ADDED_ITEM).assertExists()
        allTagList.forEach { tag -> composeRule.onNodeWithText(tag.detail.title).assertExists() }
        composeRule.runOnIdle {
            tagViewModelList
                .last()
                .selectionUiState.value.tagIdSet shouldBe allTagList.map(Tag::id).toSet()
        }
    }

    private fun setScreen(
        viewModel: ChecklistAddViewModel = relaxedViewModel(),
        tagViewModel: EntityAddTagViewModel = addTagScreenTestViewModel(),
        navigateToTagAdd: () -> Unit = {},
        resultEventBus: ResultEventBus = ResultEventBus(),
    ) {
        composeRule.setContent {
            ChecklistTagTestTheme(resultEventBus = resultEventBus) {
                ChecklistAddScreen(
                    isEntryFocusRequested = true,
                    navigateUp = {},
                    navigateToTagAdd = navigateToTagAdd,
                    navigateToTagDetail = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    componentVisibleProvider = { ChecklistAddScaffoldComponentVisible() },
                    addViewModel = viewModel,
                    tagViewModel = tagViewModel,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun clickAdd() {
        composeRule.onNodeWithContentDescription(DEFAULT_ADD).performClick()
        composeRule.waitForIdle()
    }

    private fun relaxedViewModel(): ChecklistAddViewModel =
        mockk<ChecklistAddViewModel>(relaxed = true).apply {
            every { uiState } returns MutableStateFlow(ChecklistAddUiState())
            every { effect } returns emptyFlow()
        }

    private fun succeedingViewModel(): ChecklistAddViewModel {
        val channel = Channel<ChecklistAddEffect>(capacity = Channel.BUFFERED)
        return mockk<ChecklistAddViewModel>(relaxed = true).apply {
            every { uiState } returns MutableStateFlow(ChecklistAddUiState())
            every { effect } returns channel.receiveAsFlow()
            every { add(detail = any(), itemContentList = any(), tagIdSet = any()) } answers { channel.trySend(ChecklistAddEffect.AddSucceeded) }
        }
    }

    private fun tagViewModel(
        initialTagId: Uuid?,
        allTagList: List<Tag>,
        savedStateHandle: SavedStateHandle,
    ): EntityAddTagViewModel {
        val pageTagUseCase = mockk<PageTagUseCase>()
        every { pageTagUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(allTagList)))
        val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
        every { getSelectedTagUseCase(parameter = any()) } answers {
            val idSet = firstArg<Set<Uuid>>()
            flowOf(Result.success(allTagList.filter { tag -> tag.id in idSet }))
        }

        return EntityAddTagViewModel(
            savedStateHandle = savedStateHandle,
            initialTagId = initialTagId,
            pageTagUseCase = pageTagUseCase,
            getSelectedTagUseCase = getSelectedTagUseCase,
        )
    }

    private companion object {
        const val DEFAULT_ADD = "Add checklist"
        const val TYPED_TITLE = "ChecklistAddTagTypedTitle"
        const val TYPED_DESCRIPTION = "ChecklistAddTagTypedDescription"
        const val ADDED_ITEM = "ChecklistAddTagAddedItem"
        const val SELECTED_TAG_TITLE = "ChecklistAddSelectedTag"
        const val INITIAL_TAG_TITLE = "ChecklistAddRestoreInitialTag"
        const val OTHER_TAG_TITLE = "ChecklistAddRestoreOtherTag"
    }
}

private fun SavedStateHandle.restored(): SavedStateHandle = SavedStateHandle(keys().associateWith { key -> get<Any>(key) })
