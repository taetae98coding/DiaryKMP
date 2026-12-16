package io.github.taetae98coding.diary.feature.web.ui.add

import androidx.compose.runtime.remember
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.web.WebDetail
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.web.ui.TEST_TAG_ADD_REQUEST_KEY
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class WebAddMemoryRestoreTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-629dab81-b24f-4a0d-b9da-5a5798bf2315 TagDetail 웹 탭에서 진입했으면 복원 뒤 입력과 그 탭의 태그와 더 고른 태그가 남는다`() {
        val initialTag = webTestTag(title = INITIAL_TAG_TITLE)
        val otherTag = webTestTag(title = OTHER_TAG_TITLE)

        assertMemoryRestore(
            initialTag = initialTag,
            otherTag = otherTag,
            expectedTitleListAfterRestore = listOf(INITIAL_TAG_TITLE),
        )
    }

    @Test
    fun `TC-629dab81-b24f-4a0d-b9da-5a5798bf2315 그 밖의 경로로 진입했으면 복원 뒤 입력과 더 고른 태그가 남는다`() {
        val otherTag = webTestTag(title = OTHER_TAG_TITLE)

        assertMemoryRestore(
            initialTag = null,
            otherTag = otherTag,
            expectedTitleListAfterRestore = emptyList(),
        )
    }

    private fun assertMemoryRestore(
        initialTag: Tag?,
        otherTag: Tag,
        expectedTitleListAfterRestore: List<String>,
    ) {
        val allTagList = listOfNotNull(initialTag, otherTag)
        val tagViewModelList = mutableListOf<EntityAddTagViewModel>()
        val savedStateHandleList = mutableListOf<SavedStateHandle>()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            // 메모리 정리 뒤에는 태그 선택을 들고 있던 객체도 새로 만들어지므로, 앞선 객체의 저장 상태로 새로 만든다.
            val tagViewModel =
                remember {
                    restoredTagViewModel(savedStateHandleList = savedStateHandleList) { savedStateHandle -> tagViewModel(initialTagId = initialTag?.id, allTagList = allTagList, savedStateHandle = savedStateHandle) }.also(tagViewModelList::add)
                }

            WebAddScreenTestTheme {
                WebAddScreen(
                    addedResultRequestKey = null,
                    initialDetail = WebDetail.EMPTY,
                    navigateToTagAdd = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    componentVisibleProvider = { WebAddScaffoldComponentVisible() },
                    addViewModel = remember { screenTestViewModel() },
                    isEntryFocusRequested = true,
                    navigateToTagDetail = {},
                    tagViewModel = tagViewModel,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.fillAllInput()
        composeRule.runOnIdle { tagViewModelList.last().add(tagId = otherTag.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        tagViewModelList.size shouldBe 2
        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.descriptionInput().assert(hasText(TYPED_DESCRIPTION))
        composeRule.urlInput().assert(hasText(TYPED_URL))
        composeRule.headerNameInput().assert(hasText(TYPED_FIRST_HEADER_NAME))
        composeRule.headerValueInput().assert(hasText(TYPED_FIRST_HEADER_VALUE))
        composeRule.headerNameInput(row = 1).assert(hasText(TYPED_SECOND_HEADER_NAME))
        composeRule.headerValueInput(row = 1).assert(hasText(TYPED_SECOND_HEADER_VALUE))
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()
        expectedTitleListAfterRestore.forEach { title -> composeRule.onNodeWithText(title).assertExists() }
        composeRule.runOnIdle {
            tagViewModelList
                .last()
                .selectionUiState.value.tagIdSet shouldBe setOfNotNull(initialTag?.id, otherTag.id)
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
        const val INITIAL_TAG_TITLE = "WebAddRestoreInitialTag"
        const val OTHER_TAG_TITLE = "WebAddRestoreOtherTag"
    }
}

// 처음에는 빈 저장 상태로, 그 뒤에는 앞선 객체의 저장 상태를 되살린 값으로 만든다.
private fun restoredTagViewModel(
    savedStateHandleList: MutableList<SavedStateHandle>,
    create: (SavedStateHandle) -> EntityAddTagViewModel,
): EntityAddTagViewModel {
    val savedStateHandle = savedStateHandleList.lastOrNull()?.let { previous -> SavedStateHandle(initialState = previous.keys().associateWith { key -> previous.get<Any?>(key) }) } ?: SavedStateHandle()
    savedStateHandleList += savedStateHandle

    return create(savedStateHandle)
}
