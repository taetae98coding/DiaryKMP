package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.core.model.location.Coordinate
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.memo.ui.TEST_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.memo.ui.closeDialogByBack
import io.github.taetae98coding.diary.feature.memo.ui.gemini.screenTestGeminiViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlacePickerMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PICKER_SEARCH_EMPTY_DESCRIPTION
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PICKER_SEARCH_EMPTY_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PICKER_TAG_ADD
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PICKER_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PRIMARY_SET_DESCRIPTION
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PRIMARY_UNSET_DESCRIPTION
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_TAG_SELECT_LABEL
import io.github.taetae98coding.diary.feature.memo.ui.tag.EXERCISE_TAG_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.tag.WORK_TAG_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.tag.awaitTagPickerRows
import io.github.taetae98coding.diary.feature.memo.ui.tag.dialogNodeWithText
import io.github.taetae98coding.diary.feature.memo.ui.tag.dialogNodesWithContentDescription
import io.github.taetae98coding.diary.feature.memo.ui.tag.hasPrimaryTagState
import io.github.taetae98coding.diary.feature.memo.ui.tag.refreshFailedTagPagingData
import io.github.taetae98coding.diary.feature.memo.ui.tag.refreshingTagPagingData
import io.github.taetae98coding.diary.feature.memo.ui.tag.tagPagingDataOf
import io.github.taetae98coding.diary.feature.memo.ui.tag.tagPickerList
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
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

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MemoAddScreenTagTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-c1df03b8-28d1-4fc8-830a-de144502b77e 목록에서 태그를 선택하면 태그 칩으로 즉시 표시된다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = tagList))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onNode(hasPrimaryTagState()).assertDoesNotExist()
    }

    @Test
    fun `TC-21f8c835-da42-4244-ae10-fbf6f5e61986 목록에서 선택을 해제하면 태그 칩이 즉시 사라진다`() {
        val tag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = listOf(tag)))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-309d3012-79cc-4fab-a565-217ce5974f69 대표 태그로 지정하면 그 태그가 함께 선택된다`() {
        val tag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = listOf(tag)))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[0].performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNode(hasPrimaryTagState()).assertExists()
    }

    @Test
    fun `TC-82a02e1f-1f62-400f-afdd-6ace6348b225 대표 태그 지정 버튼을 다시 누르면 대표 지정만 해제된다`() {
        val tag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = listOf(tag)))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[0].performClick()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_UNSET_DESCRIPTION)[0].performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNode(hasPrimaryTagState()).assertDoesNotExist()
    }

    @Test
    fun `TC-da5e9e79-7573-4944-b64f-c59f065f1a63 다른 태그를 대표로 지정하면 이전 대표 지정이 해제된다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = tagList))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).performClick()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[1].performClick()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[0].performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)
        composeRule.onNode(hasPrimaryTagState()).assert(hasText(WORK_TAG_TITLE))
    }

    @Test
    fun `TC-5adc87bc-d0b7-46db-a114-1cdbb02f1e15 대표 태그의 선택을 해제하면 대표 지정도 해제된다`() {
        val tag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = listOf(tag)))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[0].performClick()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertDoesNotExist()
        composeRule.onNode(hasPrimaryTagState()).assertDoesNotExist()
    }

    @Test
    fun `TC-39d55be9-24bb-4cf6-a389-20fa8a9896be 태그 칩을 누르면 그 태그의 TagDetail 화면으로 이동한다`() {
        val workTag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        val exerciseTag = Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()
        val navigatedTagIdList = mutableListOf<Uuid>()
        setMemoAddScreen(
            viewModels = screenTestRealViewModel(tagList = listOf(workTag, exerciseTag)),
            navigateToTagAdd = {},
            navigateToTagDetail = { id -> navigatedTagIdList += id },
            navigateToPlaceAdd = {},
            navigateToPlaceDetail = {},
        )
        selectWorkTagAndPrimaryExerciseTag()

        composeRule.onNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).performClick()

        navigatedTagIdList shouldBe listOf(workTag.id, exerciseTag.id)
    }

    @Test
    fun `TC-bc8f0644-67fb-42ed-a0d2-51d37a8ed57f 태그 칩을 눌러도 선택 상태와 태그 선택 목록은 바뀌지 않는다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = tagList))
        selectWorkTagAndPrimaryExerciseTag()

        composeRule.onNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)
    }

    @Test
    fun `TC-bc8f0644-67fb-42ed-a0d2-51d37a8ed57f 대표 태그 칩을 눌러도 선택 상태와 대표 지정, 태그 선택 목록은 바뀌지 않는다`() {
        val navigatedTagIdList = mutableListOf<Uuid>()
        val workTag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        val exerciseTag = Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = listOf(workTag, exerciseTag)), navigateToTagDetail = navigatedTagIdList::add)
        selectWorkTagAndPrimaryExerciseTag()

        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).performClick()
        composeRule.waitForIdle()

        navigatedTagIdList shouldBe listOf(exerciseTag.id)
        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)
    }

    @Test
    fun `TC-0ea08012-439b-4031-a888-6f907add02b3 목록을 닫아도 반영된 선택과 대표 태그 지정이 유지된다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = tagList))

        selectWorkTagAndPrimaryExerciseTag()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)
    }

    private fun selectWorkTagAndPrimaryExerciseTag() {
        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[1].performClick()
        composeRule.closeDialogByBack()
    }

    private fun setMemoAddScreen(
        viewModels: MemoAddScreenViewModels,
        navigateToTagAdd: () -> Unit = {},
        navigateToTagDetail: (Uuid) -> Unit = {},
        navigateToPlaceAdd: (Coordinate?) -> Unit = {},
        navigateToPlaceDetail: (Uuid) -> Unit = {},
    ) {
        composeRule.setContent {
            MemoAddScreenTestTheme {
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
                    navigateToTagAdd = navigateToTagAdd,
                    navigateToTagDetail = navigateToTagDetail,
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToPlaceAdd = navigateToPlaceAdd,
                    navigateToPlaceDetail = navigateToPlaceDetail,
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
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MemoAddScreenTagPickerOpenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-a7665b43-1935-4b4d-be6c-f4e535aba82e 추가 항목을 누르면 선택할 수 있는 태그 목록이 열린다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        var tagAddCount = 0
        setMemoAddScreen(
            viewModels = screenTestRealViewModel(tagList = tagList),
            navigateToTagAdd = { tagAddCount += 1 },
        )

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertExists()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onAllNodes(isToggleable() and isOff() and hasAnyAncestor(isDialog())).assertCountEquals(2)
        composeRule.onAllNodes(isOn() and hasAnyAncestor(isDialog())).assertCountEquals(0)
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION).assertCountEquals(2)
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_UNSET_DESCRIPTION).assertCountEquals(0)
        tagAddCount shouldBe 0
    }

    @Test
    fun `TC-04da6fa8-1127-4c91-a27b-321b1d89ef8d 목록의 끝으로 이동하면 다음 태그가 이어서 나타난다`() {
        val tagList = List(PICKER_TAG_COUNT) { index -> Arb.tag(title = "$PICKER_TAG_TITLE_PREFIX${index.toString().padStart(length = 3, padChar = '0')}", isFinished = false).next() }
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = tagList))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(tagList.first().detail.title).assertIsDisplayed()
        composeRule.dialogNodeWithText(tagList.last().detail.title).assertDoesNotExist()

        composeRule.tagPickerList().performScrollToIndex(tagList.lastIndex)
        composeRule.waitForIdle()

        composeRule.dialogNodeWithText(tagList.last().detail.title).assertIsDisplayed()
    }

    @Test
    fun `TC-524ea6a0-e707-4df6-a415-2d0386e269c6 목록을 닫았다가 다시 열면 앞부분부터 나타난다`() {
        val tagList = List(PICKER_TAG_COUNT) { index -> Arb.tag(title = "$PICKER_TAG_TITLE_PREFIX${index.toString().padStart(length = 3, padChar = '0')}", isFinished = false).next() }
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagList = tagList))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.tagPickerList().performScrollToIndex(tagList.lastIndex)
        composeRule.waitForIdle()
        composeRule.dialogNodeWithText(tagList.first().detail.title).assertIsNotDisplayed()

        composeRule.closeDialogByBack()
        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()

        composeRule.dialogNodeWithText(tagList.first().detail.title).assertIsDisplayed()
    }

    @Test
    fun `TC-61ce1729-5728-49b9-b04e-9f713d2730b3 TC-c1cd15ed-c8e9-43ce-9f36-edbeb4a1768b 나타낼 태그가 없으면 목록을 연 적이 없어도 첫 누름에 추가 항목이 TagAdd 이동을 요청한다`() {
        var tagAddCount = 0
        setMemoAddScreen(
            viewModels = screenTestRealViewModel(tagList = emptyList()),
            navigateToTagAdd = { tagAddCount += 1 },
        )

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.waitForIdle()

        tagAddCount shouldBe 1
        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-2a50e362-551c-4bfc-a9f1-b648e2c3d532 목록의 대상을 처음 불러오지 못하면 추가 항목이 목록을 연다`() {
        var tagAddCount = 0
        setMemoAddScreen(
            viewModels = screenTestRealViewModel(tagPagingDataFlow = MutableStateFlow(refreshFailedTagPagingData())),
            navigateToTagAdd = { tagAddCount += 1 },
        )

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertExists()
        tagAddCount shouldBe 0
    }

    @Test
    fun `TC-2a50e362-551c-4bfc-a9f1-b648e2c3d532 태그 조회 기능이 실패해도 추가 항목이 목록을 연다`() {
        val pageTagUseCase = mockk<PageTagUseCase>()
        every { pageTagUseCase(parameter = any()) } returns MutableStateFlow(Result.failure(IllegalStateException("page failed")))
        val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
        every { getSelectedTagUseCase(parameter = any()) } returns MutableStateFlow(Result.success(emptyList()))
        var tagAddCount = 0
        setMemoAddScreen(
            viewModels =
                screenTestRealViewModel().copy(
                    tagViewModel =
                        MemoAddTagViewModel(
                            savedStateHandle = SavedStateHandle(),
                            initialPrimaryTagId = null,
                            pageTagUseCase = pageTagUseCase,
                            getSelectedTagUseCase = getSelectedTagUseCase,
                        ),
                ),
            navigateToTagAdd = { tagAddCount += 1 },
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertExists()
        tagAddCount shouldBe 0
    }

    @Test
    fun `TC-ec1e3b41-50f1-4163-ac7c-fa73a23f2f0a 처음 불러오지 못한 채 연 목록에는 오류 안내나 재시도 동작이 없다`() {
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagPagingDataFlow = MutableStateFlow(refreshFailedTagPagingData())))

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertExists()
        // 오류 안내나 재시도 항목이 없으므로 목록 영역에는 아무 항목도 없다.
        composeRule
            .tagPickerList()
            .fetchSemanticsNode()
            .children
            .shouldBeEmpty()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_TITLE).assertDoesNotExist()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).assertExists()
    }

    @Test
    fun `TC-97a11e8c-7a85-4d1b-ad40-90e913faf0cc 목록의 대상을 확인하는 중에는 추가 항목이 목록을 연다`() {
        var tagAddCount = 0
        setMemoAddScreen(
            viewModels = screenTestRealViewModel(tagPagingDataFlow = MutableStateFlow(refreshingTagPagingData())),
            navigateToTagAdd = { tagAddCount += 1 },
        )

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertExists()
        tagAddCount shouldBe 0
    }

    @Test
    fun `TC-f7129b78-9d3a-4fcb-8cf0-3eafe7a9d64a 확인 중에 연 목록이 대상 없음으로 확정되면 목록 영역이 비어 있는 채로 유지된다`() {
        val tagPagingDataFlow = MutableStateFlow(refreshingTagPagingData())
        setMemoAddScreen(viewModels = screenTestRealViewModel(tagPagingDataFlow = tagPagingDataFlow))
        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.waitForIdle()

        tagPagingDataFlow.value = tagPagingDataOf(emptyList())
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertExists()
        composeRule.onAllNodes(isToggleable() and hasAnyAncestor(isDialog())).assertCountEquals(0)
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_TITLE).assertDoesNotExist()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_DESCRIPTION).assertDoesNotExist()
    }

    private fun setMemoAddScreen(
        viewModels: MemoAddScreenViewModels,
        navigateToTagAdd: () -> Unit = {},
    ) {
        composeRule.setContent {
            MemoAddScreenTestTheme {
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
                    navigateToTagAdd = navigateToTagAdd,
                    navigateToTagDetail = {},
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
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

    private companion object {
        private const val PICKER_TAG_COUNT: Int = 30
        private const val PICKER_TAG_TITLE_PREFIX: String = "MemoTagPicker"
    }
}

@RunWith(RobolectricTestRunner::class)
class MemoAddScreenTagRequestTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-5ecde1bd-ae2b-4038-98ea-8419376d06da TagDetail 메모 탭에서 진입하면 대상 태그를 대표 태그로 표시한다`() {
        val initialPrimaryTag = Arb.tag(title = INITIAL_PRIMARY_TAG_TITLE, isFinished = false).next()

        setMemoAddScreen(
            viewModels =
                screenTestRealViewModel(
                    initialPrimaryTagId = initialPrimaryTag.id,
                    tagList = listOf(initialPrimaryTag),
                ),
        )

        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo()
        composeRule.onNodeWithText(INITIAL_PRIMARY_TAG_TITLE).assertExists()
        composeRule.onNode(hasPrimaryTagState()).assertExists()
    }

    @Test
    fun `TagDetail 메모 탭에서 진입한 대상 태그를 메모 추가 요청에 전달한다`() {
        val initialPrimaryTag = Arb.tag(title = INITIAL_PRIMARY_TAG_TITLE, isFinished = false).next()
        val addMemoUseCase = successAddMemoUseCase()
        setMemoAddScreen(
            viewModels =
                screenTestRealViewModel(
                    initialPrimaryTagId = initialPrimaryTag.id,
                    tagList = listOf(initialPrimaryTag),
                    addMemoUseCase = addMemoUseCase,
                ),
        )

        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(TYPED_TITLE)
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 1) {
            addMemoUseCase(
                match<AddMemoUseCase.Parameter> { parameter ->
                    parameter.primaryTagId == initialPrimaryTag.id &&
                        parameter.tagIdSet == setOf(initialPrimaryTag.id)
                },
            )
        }
    }

    @Test
    @Config(qualifiers = "w480dp-h1200dp")
    fun `TC-b9902342-135c-4bdd-8577-92cbf8bb5233 추가에 성공해도 선택한 태그와 대표 태그 지정이 유지된다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        setMemoAddScreen(
            viewModels =
                screenTestRealViewModel(
                    tagList = tagList,
                    addMemoUseCase = successAddMemoUseCase(),
                ),
        )

        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(TYPED_TITLE)
        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[1].performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onNode(hasPrimaryTagState()).assertExists()
    }

    @Test
    @Config(qualifiers = "w480dp-h1200dp")
    fun `선택한 태그와 대표 태그를 추가 요청에 전달한다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        val addMemoUseCase = successAddMemoUseCase()
        setMemoAddScreen(
            viewModels =
                screenTestRealViewModel(
                    tagList = tagList,
                    addMemoUseCase = addMemoUseCase,
                ),
        )

        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(TYPED_TITLE)
        composeRule.onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).performClick()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[0].performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 1) {
            addMemoUseCase(
                match<AddMemoUseCase.Parameter> { parameter ->
                    parameter.primaryTagId == tagList.first().id &&
                        parameter.tagIdSet == setOf(tagList.first().id, tagList.last().id)
                },
            )
        }
    }

    private fun setMemoAddScreen(
        viewModels: MemoAddScreenViewModels,
        navigateToTagAdd: () -> Unit = {},
        navigateToTagDetail: (Uuid) -> Unit = {},
        navigateToPlaceAdd: (Coordinate?) -> Unit = {},
        navigateToPlaceDetail: (Uuid) -> Unit = {},
    ) {
        composeRule.setContent {
            MemoAddScreenTestTheme {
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
                    navigateToTagAdd = navigateToTagAdd,
                    navigateToTagDetail = navigateToTagDetail,
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToPlaceAdd = navigateToPlaceAdd,
                    navigateToPlaceDetail = navigateToPlaceDetail,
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

    public companion object {
        private const val TYPED_TITLE = "MemoTitleInput"
        private const val INITIAL_PRIMARY_TAG_TITLE = "InitialPrimaryTag"
        private const val DEFAULT_ADD_BUTTON_DESCRIPTION = "Add memo"

        private fun successAddMemoUseCase(): AddMemoUseCase {
            val addMemoUseCase = mockk<AddMemoUseCase>()
            coEvery { addMemoUseCase(any<AddMemoUseCase.Parameter>()) } returns Result.success(Uuid.random())

            return addMemoUseCase
        }
    }
}
