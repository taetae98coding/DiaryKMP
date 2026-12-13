package io.github.taetae98coding.diary.feature.tag.ui.detail

import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.tag.usecase.DeleteTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.FindTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.FinishTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.RestartTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.UpdateTagUseCase
import io.github.taetae98coding.diary.feature.tag.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeViewModel
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
class TagDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-a51bbc33-302d-4e16-a3f9-3d4cd2c501f6 첫진입 시 조회한 제목이 상단 바와 입력 칸에 채워진다`() {
        val uiState = MutableStateFlow<TagDetailUiState>(TagDetailUiState.Loading)
        setTagDetailScreen(screenTestViewModel(uiState = uiState))
        composeRule.waitForIdle()

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()

        val detail = storedTagDetail()
        uiState.value = tagDetailUiState(detail = detail)

        composeRule.waitForIdle()

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        composeRule.emojiInput().assert(hasText(STORED_EMOJI))
        composeRule.titleInput().assert(hasText(TAG_TITLE))
        composeRule.descriptionInput().assert(hasText(STORED_DESCRIPTION))
        composeRule.colorHexText() shouldBe STORED_COLOR.toHexColorText()
        composeRule.onNodeWithText(detail.emojiWithTitle).assertExists()
    }

    @Test
    fun `TC-75ee027a-01d9-4f54-8c5b-773df6fec5a4 진입할 때는 어느 입력에도 초점을 두지 않는다`() {
        setTagDetailScreen(storedLoadedViewModel())
        composeRule.waitForIdle()

        composeRule.emojiInput().assertIsNotFocused()
        composeRule.titleInput().assertIsNotFocused()
        composeRule.descriptionInput().assertIsNotFocused()
    }

    @Test
    fun `TC-18be6cac-d671-479d-bafc-87a099949731 조회할 수 없으면 로딩 상태를 유지한다`() {
        setTagDetailScreen(screenTestViewModel())

        composeRule.waitForIdle()

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        composeRule.onNodeWithText(REMOVED_DEFAULT_TITLE).assertDoesNotExist()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_DELETE_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-30d16c71-591c-4070-8d95-5319bcb05f79 뒤로가기 버튼을 선택하면 이전 화면으로 돌아간다`() {
        var navigateUpCount = 0
        setTagDetailScreen(
            viewModel = screenTestViewModel(),
            navigateUp = { navigateUpCount += 1 },
        )

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()

        navigateUpCount shouldBe 1
    }

    @Test
    fun `TC-43a810db-4b08-4160-b96b-4632afdf1fe1 입력 칸을 수정해도 상단 바 제목은 유지된다`() {
        setTagDetailScreen(titleLoadedViewModel())
        composeRule.waitForIdle()

        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.waitForIdle()

        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
        composeRule.onAllNodesWithText(TAG_TITLE).assertCountEquals(1)
    }

    @Test
    fun `TC-4ba65230-3030-42c1-ba79-112023560c92 화면 재생성 후에도 수정 중이던 내용이 유지된다`() {
        val restorationTester = StateRestorationTester(composeRule)
        val viewModel = storedLoadedViewModel()
        restorationTester.setContent {
            TagDetailScreenTestHost {
                TagDetailScreen(
                    navigateToTagAdd = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    navigateToDetail = {},
                    navigateToMemoAdd = {},
                    navigateToMemoDetail = {},
                    navigateToMemoFinishedList = {},
                    id = FIRST_TAG_ID,
                    componentVisibleProvider = { TagDetailScaffoldComponentVisible() },
                    detailViewModel = viewModel,
                    scopeViewModel = remember { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
                    placeMapViewModel = metroViewModel(),
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToPlaceAdd = {},
                    navigateToPlaceDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToChecklistAdd = {},
                    navigateToChecklistDetail = {},
                    navigateToMusicAdd = {},
                    navigateToMusicDetail = {},
                    navigateToQrAdd = {},
                    navigateToQrDetail = {},
                    navigateToDDayAdd = {},
                    navigateToDDayDetail = {},
                    navigateToRoutineAdd = {},
                    navigateToRoutineDetail = {},
                    navigateToRoutineFinishedList = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.inputEmoji(emoji = EDITED_EMOJI)
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.descriptionInput().performTextInput(EDIT_SUFFIX)
        composeRule.changeColor(hex = EDITED_COLOR_HEX)
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.emojiInput().assert(hasText(EDITED_EMOJI))
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
        composeRule.descriptionInput().assert(hasText(STORED_DESCRIPTION + EDIT_SUFFIX))
        composeRule.colorHexText() shouldBe EDITED_COLOR_HEX
        composeRule.onNodeWithText(storedTagDetail().emojiWithTitle).assertExists()
    }

    @Test
    fun `TC-d90dfd7b-9f08-4106-bc5b-6243d67fc4ac 다른 태그를 선택하면 새 태그 내용으로 바뀐다`() {
        val uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = storedTagDetail()))
        setTagDetailScreen(screenTestViewModel(uiState))
        composeRule.waitForIdle()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.descriptionInput().performTextInput(EDIT_SUFFIX)
        val secondDetail =
            tagDetail(
                title = SECOND_TAG_TITLE,
                emoji = SECOND_EMOJI,
                description = SECOND_DESCRIPTION,
                color = SECOND_COLOR,
            )

        uiState.value = tagDetailUiState(id = SECOND_TAG_ID, detail = secondDetail)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(secondDetail.emojiWithTitle).assertExists()
        composeRule.emojiInput().assert(hasText(SECOND_EMOJI))
        composeRule.titleInput().assert(hasText(SECOND_TAG_TITLE))
        composeRule.descriptionInput().assert(hasText(SECOND_DESCRIPTION))
        composeRule.colorHexText() shouldBe SECOND_COLOR.toHexColorText()
        composeRule.onNodeWithText(TAG_TITLE + EDIT_SUFFIX).assertDoesNotExist()
        composeRule.onNodeWithText(STORED_DESCRIPTION + EDIT_SUFFIX).assertDoesNotExist()
    }

    @Test
    fun `TC-c58fdf38-e167-45d0-80f6-b0f5b17dfc33 같은 태그 제목 변경은 상단 바에 반영하고 입력값은 유지한다`() {
        val uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = storedTagDetail()))
        setTagDetailScreen(screenTestViewModel(uiState))
        composeRule.waitForIdle()
        composeRule.inputEmoji(emoji = EDITED_EMOJI)
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        val changedDetail = storedTagDetail().copy(emoji = CHANGED_EMOJI, title = CHANGED_TAG_TITLE)

        uiState.value = tagDetailUiState(id = FIRST_TAG_ID, detail = changedDetail)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(changedDetail.emojiWithTitle).assertExists()
        composeRule.emojiInput().assert(hasText(EDITED_EMOJI))
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
    }

    private fun setTagDetailScreen(
        viewModel: TagDetailViewModel,
        navigateUp: () -> Unit = {},
    ) {
        composeRule.setContent {
            TagDetailScreenTestHost {
                TagDetailScreen(
                    navigateToTagAdd = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = navigateUp,
                    navigateToDetail = {},
                    navigateToMemoAdd = {},
                    navigateToMemoDetail = {},
                    navigateToMemoFinishedList = {},
                    id = FIRST_TAG_ID,
                    componentVisibleProvider = { TagDetailScaffoldComponentVisible() },
                    detailViewModel = viewModel,
                    scopeViewModel = remember { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
                    placeMapViewModel = metroViewModel(),
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToPlaceAdd = {},
                    navigateToPlaceDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToChecklistAdd = {},
                    navigateToChecklistDetail = {},
                    navigateToMusicAdd = {},
                    navigateToMusicDetail = {},
                    navigateToQrAdd = {},
                    navigateToQrDetail = {},
                    navigateToDDayAdd = {},
                    navigateToDDayDetail = {},
                    navigateToRoutineAdd = {},
                    navigateToRoutineDetail = {},
                    navigateToRoutineFinishedList = {},
                )
            }
        }
    }

    public companion object {
        private const val REMOVED_DEFAULT_TITLE = "Tag"
        private const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        private const val SECOND_TAG_TITLE = "SecondTagDetailTitle"
        private const val CHANGED_TAG_TITLE = "ChangedTagDetailTitle"
        private val SECOND_TAG_ID: Uuid = Uuid.parse("00000000-0000-0000-0000-000000000002")

        private fun titleLoadedViewModel(): TagDetailViewModel = screenTestViewModel(uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = tagDetail(TAG_TITLE))))
    }
}

@RunWith(RobolectricTestRunner::class)
class TagDetailScreenUpdateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-347205e6-8a83-41c7-9843-7d0bcdc0c5aa 수정 버튼으로 수정을 실행해도 수정 중이던 내용이 유지된다`() {
        assertUpdateRetainsInput {
            composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).performClick()
        }
    }

    @Test
    fun `TC-347205e6-8a83-41c7-9843-7d0bcdc0c5aa 단축키로 수정을 실행해도 수정 중이던 내용이 유지된다`() {
        assertUpdateRetainsInput {
            composeRule.titleInput().performKeyInput {
                keyDown(Key.MetaLeft)
                keyDown(Key.Enter)
                keyUp(Key.Enter)
                keyUp(Key.MetaLeft)
            }
        }
    }

    @Test
    fun `TC-c89e5de3-73b0-44cf-8bc1-0474afde975a 수정 버튼은 이모지 제목 설명 컬러 중 하나라도 저장 내용과 다를 때만 나타난다`() {
        setTagDetailScreen(storedLoadedViewModel())
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()

        listOf(
            { composeRule.inputEmoji(emoji = EDITED_EMOJI) } to { composeRule.inputEmoji(emoji = STORED_EMOJI) },
            { composeRule.titleInput().performTextReplacement(TAG_TITLE + EDIT_SUFFIX) } to { composeRule.titleInput().performTextReplacement(TAG_TITLE) },
            {
                composeRule.descriptionInput().performTextReplacement(STORED_DESCRIPTION + EDIT_SUFFIX)
            } to { composeRule.descriptionInput().performTextReplacement(STORED_DESCRIPTION) },
            { composeRule.changeColor(hex = EDITED_COLOR_HEX) } to { composeRule.changeColor(hex = STORED_COLOR.toHexColorText()) },
        ).forEach { (edit, revert) ->
            edit()
            composeRule.waitForIdle()

            composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertExists()

            revert()
            composeRule.waitForIdle()

            composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()
        }
    }

    @Test
    fun `TC-643e14f7-0fe3-4f86-b506-394b20785f21 제목 앞에 공백만 더하면 수정 동작을 제공하지 않는다`() {
        setTagDetailScreen(storedLoadedViewModel())
        composeRule.waitForIdle()

        composeRule.titleInput().performTextReplacement(" $TAG_TITLE")
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-a472e4f6-4936-4858-b5f4-9e72540c8fd0 수정 저장에 실패하면 안내 없이 입력 내용을 유지하고 진행 상태를 해제해 다시 수정할 수 있다`() {
        val storedTag =
            Tag(
                id = FIRST_TAG_ID,
                detail = storedTagDetail(),
                isFinished = false,
                isDeleted = false,
                updatedAt = Instant.DISTANT_PAST,
                createdAt = Instant.DISTANT_PAST,
            )
        val findTagUseCase = mockk<FindTagUseCase>()
        every { findTagUseCase(FIRST_TAG_ID) } returns flowOf(Result.success(storedTag))
        val updateTagUseCase = mockk<UpdateTagUseCase>()
        coEvery { updateTagUseCase(any()) } returns Result.failure(IllegalStateException(SAVE_FAILURE_MESSAGE))
        val viewModel =
            TagDetailViewModel(
                id = FIRST_TAG_ID,
                findTagUseCase = findTagUseCase,
                updateTagUseCase = updateTagUseCase,
                finishTagUseCase = mockk(relaxed = true),
                restartTagUseCase = mockk(relaxed = true),
                deleteTagUseCase = mockk(relaxed = true),
            )
        setTagDetailScreen(viewModel)
        composeRule.waitForIdle()
        editAllInput()

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(UPDATE_SUCCEEDED_MESSAGE).assertDoesNotExist()
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        assertEditedInputRetained()

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 2) { updateTagUseCase(UpdateTagUseCase.Parameter(id = FIRST_TAG_ID, detail = editedTagDetail())) }
    }

    @Test
    fun `TC-0c1d98e3-cb0b-4561-9dfb-cdcd85cdc3c0 수정을 처리하는 동안 수정 버튼이 이름을 유지한 채 진행 표시로 바뀐다`() {
        val uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = tagDetail(TAG_TITLE), isInProgress = true))
        setTagDetailScreen(screenTestViewModel(uiState))
        composeRule.waitForIdle()

        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.waitForIdle()

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assert(hasClickAction())
    }

    private fun assertUpdateRetainsInput(triggerUpdate: () -> Unit) {
        val viewModel = storedLoadedViewModel()
        every { viewModel.update(any()) } just Runs
        setTagDetailScreen(viewModel)
        composeRule.waitForIdle()
        editAllInput()

        triggerUpdate()
        composeRule.waitForIdle()

        verify(exactly = 1) { viewModel.update(editedTagDetail()) }
        assertEditedInputRetained()
    }

    private fun editAllInput() {
        composeRule.inputEmoji(emoji = EDITED_EMOJI)
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.descriptionInput().performTextInput(EDIT_SUFFIX)
        composeRule.changeColor(hex = EDITED_COLOR_HEX)
    }

    private fun assertEditedInputRetained() {
        composeRule.emojiInput().assert(hasText(EDITED_EMOJI))
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
        composeRule.descriptionInput().assert(hasText(STORED_DESCRIPTION + EDIT_SUFFIX))
        composeRule.colorHexText() shouldBe EDITED_COLOR_HEX
    }

    private fun setTagDetailScreen(viewModel: TagDetailViewModel) {
        composeRule.setContent {
            TagDetailScreenTestHost {
                TagDetailScreen(
                    navigateToTagAdd = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    navigateToDetail = {},
                    navigateToMemoAdd = {},
                    navigateToMemoDetail = {},
                    navigateToMemoFinishedList = {},
                    id = FIRST_TAG_ID,
                    componentVisibleProvider = { TagDetailScaffoldComponentVisible() },
                    detailViewModel = viewModel,
                    scopeViewModel = remember { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
                    placeMapViewModel = metroViewModel(),
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToPlaceAdd = {},
                    navigateToPlaceDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToChecklistAdd = {},
                    navigateToChecklistDetail = {},
                    navigateToMusicAdd = {},
                    navigateToMusicDetail = {},
                    navigateToQrAdd = {},
                    navigateToQrDetail = {},
                    navigateToDDayAdd = {},
                    navigateToDDayDetail = {},
                    navigateToRoutineAdd = {},
                    navigateToRoutineDetail = {},
                    navigateToRoutineFinishedList = {},
                )
            }
        }
    }

    public companion object {
        private fun titleLoadedViewModel(): TagDetailViewModel = screenTestViewModel(uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = tagDetail(TAG_TITLE))))
    }
}

@RunWith(RobolectricTestRunner::class)
class TagDetailScreenActionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-aa21761d-2411-4041-b8a5-ded7a770d81b 완료되지 않은 태그를 완료하면 완료 버튼이 다시 시작 동작으로 바뀐다`() {
        val uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = tagDetail(TAG_TITLE), isFinished = false))
        val viewModel = screenTestViewModel(uiState)
        every { viewModel.finish() } answers { uiState.value = uiState.value.copy(isFinished = true) }
        setTagDetailScreen(viewModel)
        composeRule.waitForIdle()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)

        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
    }

    @Test
    fun `TC-1753a9fa-be8a-469f-9068-0ca895dae589 완료된 태그를 다시 시작하면 완료 버튼이 완료 동작으로 바뀐다`() {
        val uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = tagDetail(TAG_TITLE), isFinished = true))
        val viewModel = screenTestViewModel(uiState)
        every { viewModel.restart() } answers { uiState.value = uiState.value.copy(isFinished = false) }
        setTagDetailScreen(viewModel)
        composeRule.waitForIdle()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)

        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
    }

    @Test
    fun `TC-d2fb1c8b-cce8-4559-8770-f4ea37448da5 완료에 실패하면 안내 없이 화면에 남아 입력 내용을 유지하고 다시 완료할 수 있다`() {
        val finishTagUseCase = mockk<FinishTagUseCase>()
        coEvery { finishTagUseCase(any()) } returns Result.failure(IllegalStateException(SAVE_FAILURE_MESSAGE))
        val viewModel = failingActionViewModel(isFinished = false, finishTagUseCase = finishTagUseCase)
        var navigateUpCount = 0
        setTagDetailScreen(
            viewModel = viewModel,
            navigateUp = { navigateUpCount += 1 },
        )
        composeRule.waitForIdle()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)

        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 0
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))

        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 2) { finishTagUseCase(parameter = FIRST_TAG_ID) }
        navigateUpCount shouldBe 0
    }

    @Test
    fun `TC-d2fb1c8b-cce8-4559-8770-f4ea37448da5 다시 시작에 실패하면 안내 없이 화면에 남아 입력 내용을 유지하고 다시 시작할 수 있다`() {
        val restartTagUseCase = mockk<RestartTagUseCase>()
        coEvery { restartTagUseCase(any()) } returns Result.failure(IllegalStateException(SAVE_FAILURE_MESSAGE))
        val viewModel = failingActionViewModel(isFinished = true, restartTagUseCase = restartTagUseCase)
        var navigateUpCount = 0
        setTagDetailScreen(
            viewModel = viewModel,
            navigateUp = { navigateUpCount += 1 },
        )
        composeRule.waitForIdle()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)

        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 0
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))

        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 2) { restartTagUseCase(parameter = FIRST_TAG_ID) }
        navigateUpCount shouldBe 0
    }

    @Test
    fun `TC-26fe06e0-1644-4d0b-9787-27d69f252e70 태그를 삭제하면 뒤로가기와 같은 동작으로 화면에서 빠져나간다`() {
        var navigateUpCount = 0
        val effectChannel = Channel<TagDetailEffect>(capacity = Channel.BUFFERED)
        val viewModel =
            screenTestViewModel(
                uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = tagDetail(TAG_TITLE), isFinished = false)),
                effect = effectChannel.receiveAsFlow(),
            )
        every { viewModel.delete() } answers { effectChannel.trySend(TagDetailEffect.DeleteSucceeded).getOrThrow() }
        setTagDetailScreen(
            viewModel = viewModel,
            navigateUp = { navigateUpCount += 1 },
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_DELETE_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 1
    }

    @Test
    fun `TC-dc0fdee9-0949-4538-9fc5-fd078d6e377d 삭제 저장에 실패하면 안내 없이 화면에 남아 입력 내용을 유지하고 다시 삭제할 수 있다`() {
        val storedTag =
            Arb
                .tag()
                .next()
                .copy(
                    id = FIRST_TAG_ID,
                    detail = tagDetail(TAG_TITLE),
                    isFinished = false,
                    isDeleted = false,
                )
        val findTagUseCase = mockk<FindTagUseCase>()
        every { findTagUseCase(FIRST_TAG_ID) } returns flowOf(Result.success(storedTag))
        val deleteTagUseCase = mockk<DeleteTagUseCase>()
        coEvery { deleteTagUseCase(any()) } returns Result.failure(IllegalStateException(SAVE_FAILURE_MESSAGE))
        val viewModel =
            TagDetailViewModel(
                id = FIRST_TAG_ID,
                findTagUseCase = findTagUseCase,
                updateTagUseCase = mockk(relaxed = true),
                finishTagUseCase = mockk(relaxed = true),
                restartTagUseCase = mockk(relaxed = true),
                deleteTagUseCase = deleteTagUseCase,
            )
        var navigateUpCount = 0
        setTagDetailScreen(
            viewModel = viewModel,
            navigateUp = { navigateUpCount += 1 },
        )
        composeRule.waitForIdle()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)

        composeRule.onNodeWithContentDescription(DEFAULT_DELETE_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 0
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))

        composeRule.onNodeWithContentDescription(DEFAULT_DELETE_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 2) { deleteTagUseCase(parameter = FIRST_TAG_ID) }
        navigateUpCount shouldBe 0
    }

    private fun failingActionViewModel(
        isFinished: Boolean,
        finishTagUseCase: FinishTagUseCase = mockk(relaxed = true),
        restartTagUseCase: RestartTagUseCase = mockk(relaxed = true),
    ): TagDetailViewModel {
        val storedTag =
            Arb
                .tag()
                .next()
                .copy(
                    id = FIRST_TAG_ID,
                    detail = tagDetail(TAG_TITLE),
                    isFinished = isFinished,
                    isDeleted = false,
                )
        val findTagUseCase = mockk<FindTagUseCase>()
        every { findTagUseCase(FIRST_TAG_ID) } returns flowOf(Result.success(storedTag))

        return TagDetailViewModel(
            id = FIRST_TAG_ID,
            findTagUseCase = findTagUseCase,
            updateTagUseCase = mockk(relaxed = true),
            finishTagUseCase = finishTagUseCase,
            restartTagUseCase = restartTagUseCase,
            deleteTagUseCase = mockk(relaxed = true),
        )
    }

    private fun setTagDetailScreen(
        viewModel: TagDetailViewModel,
        navigateUp: () -> Unit = {},
    ) {
        composeRule.setContent {
            TagDetailScreenTestHost {
                TagDetailScreen(
                    navigateToTagAdd = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = navigateUp,
                    navigateToDetail = {},
                    navigateToMemoAdd = {},
                    navigateToMemoDetail = {},
                    navigateToMemoFinishedList = {},
                    id = FIRST_TAG_ID,
                    componentVisibleProvider = { TagDetailScaffoldComponentVisible() },
                    detailViewModel = viewModel,
                    scopeViewModel = remember { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
                    placeMapViewModel = metroViewModel(),
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToPlaceAdd = {},
                    navigateToPlaceDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToChecklistAdd = {},
                    navigateToChecklistDetail = {},
                    navigateToMusicAdd = {},
                    navigateToMusicDetail = {},
                    navigateToQrAdd = {},
                    navigateToQrDetail = {},
                    navigateToDDayAdd = {},
                    navigateToDDayDetail = {},
                    navigateToRoutineAdd = {},
                    navigateToRoutineDetail = {},
                    navigateToRoutineFinishedList = {},
                )
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
class TagDetailScreenMessageTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `기본 환경 수정 버튼 접근성 이름`() {
        assertUpdateButtonDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 수정 버튼 접근성 이름`() {
        assertUpdateButtonDescription(KOREAN_UPDATE_BUTTON_DESCRIPTION)
    }

    @Test
    fun `TC-b38740b4-17e4-4360-8b43-e4ee5f0d1c79 기본 환경 수정 성공 안내`() {
        assertMessage(effect = TagDetailEffect.UpdateSucceeded, expectedMessage = DEFAULT_UPDATE_SUCCEEDED_MESSAGE)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-b38740b4-17e4-4360-8b43-e4ee5f0d1c79 한국어 수정 성공 안내`() {
        assertMessage(effect = TagDetailEffect.UpdateSucceeded, expectedMessage = KOREAN_UPDATE_SUCCEEDED_MESSAGE)
    }

    private fun assertUpdateButtonDescription(expectedDescription: String) {
        composeRule.setContent {
            TagDetailScreenTestHost {
                TagDetailScreen(
                    navigateToTagAdd = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    navigateToDetail = {},
                    navigateToMemoAdd = {},
                    navigateToMemoDetail = {},
                    navigateToMemoFinishedList = {},
                    id = FIRST_TAG_ID,
                    componentVisibleProvider = { TagDetailScaffoldComponentVisible() },
                    detailViewModel = titleLoadedViewModel(),
                    scopeViewModel = remember { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
                    placeMapViewModel = metroViewModel(),
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToPlaceAdd = {},
                    navigateToPlaceDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToChecklistAdd = {},
                    navigateToChecklistDetail = {},
                    navigateToMusicAdd = {},
                    navigateToMusicDetail = {},
                    navigateToQrAdd = {},
                    navigateToQrDetail = {},
                    navigateToDDayAdd = {},
                    navigateToDDayDetail = {},
                    navigateToRoutineAdd = {},
                    navigateToRoutineDetail = {},
                    navigateToRoutineFinishedList = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(expectedDescription).assertExists()
    }

    private fun assertMessage(
        effect: TagDetailEffect,
        expectedMessage: String,
    ) {
        val effectChannel = Channel<TagDetailEffect>(capacity = Channel.BUFFERED)
        val viewModel =
            screenTestViewModel(
                uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = tagDetail(TAG_TITLE))),
                effect = effectChannel.receiveAsFlow(),
            )
        every { viewModel.update(any()) } answers { effectChannel.trySend(effect).getOrThrow() }
        composeRule.setContent {
            TagDetailScreenTestHost {
                TagDetailScreen(
                    navigateToTagAdd = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    navigateToDetail = {},
                    navigateToMemoAdd = {},
                    navigateToMemoDetail = {},
                    navigateToMemoFinishedList = {},
                    id = FIRST_TAG_ID,
                    componentVisibleProvider = { TagDetailScaffoldComponentVisible() },
                    detailViewModel = viewModel,
                    scopeViewModel = remember { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
                    placeMapViewModel = metroViewModel(),
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToPlaceAdd = {},
                    navigateToPlaceDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToChecklistAdd = {},
                    navigateToChecklistDetail = {},
                    navigateToMusicAdd = {},
                    navigateToMusicDetail = {},
                    navigateToQrAdd = {},
                    navigateToQrDetail = {},
                    navigateToDDayAdd = {},
                    navigateToDDayDetail = {},
                    navigateToRoutineAdd = {},
                    navigateToRoutineDetail = {},
                    navigateToRoutineFinishedList = {},
                )
            }
        }

        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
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
        private const val KOREAN_UPDATE_BUTTON_DESCRIPTION = "태그 수정"
        private const val DEFAULT_UPDATE_SUCCEEDED_MESSAGE = "Tag updated."
        private const val KOREAN_UPDATE_SUCCEEDED_MESSAGE = "태그가 수정되었습니다."

        private fun titleLoadedViewModel(): TagDetailViewModel = screenTestViewModel(uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = tagDetail(TAG_TITLE))))
    }
}

private const val STORED_EMOJI = "\uD83C\uDFC3"
private const val EDITED_EMOJI = "\uD83C\uDFCA"
private const val CHANGED_EMOJI = "\uD83D\uDEB4"
private const val SECOND_EMOJI = "\uD83C\uDFAF"
private const val STORED_DESCRIPTION = "TagDetailDescription"
private const val SECOND_DESCRIPTION = "SecondTagDetailDescription"
private val STORED_COLOR: Long = 0xFFFF0000.toInt().toLong()
private val SECOND_COLOR: Long = 0xFF00FF00.toInt().toLong()
private const val EDITED_COLOR_HEX = "#0000FF"
private val EDITED_COLOR: Long = 0xFF0000FF.toInt().toLong()
private const val UPDATE_SUCCEEDED_MESSAGE = "Tag updated."

private fun storedTagDetail(): TagDetail =
    tagDetail(
        title = TAG_TITLE,
        emoji = STORED_EMOJI,
        description = STORED_DESCRIPTION,
        color = STORED_COLOR,
    )

private fun editedTagDetail(): TagDetail =
    tagDetail(
        title = TAG_TITLE + EDIT_SUFFIX,
        emoji = EDITED_EMOJI,
        description = STORED_DESCRIPTION + EDIT_SUFFIX,
        color = EDITED_COLOR,
    )

private fun storedLoadedViewModel(): TagDetailViewModel = screenTestViewModel(uiState = MutableStateFlow(tagDetailUiState(id = FIRST_TAG_ID, detail = storedTagDetail())))

private const val SAVE_FAILURE_MESSAGE = "저장 실패"
