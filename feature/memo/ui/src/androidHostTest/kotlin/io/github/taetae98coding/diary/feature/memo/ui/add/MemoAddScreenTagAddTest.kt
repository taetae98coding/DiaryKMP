package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.result.ResultEventBus
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.feature.memo.ui.TEST_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.memo.ui.closeDialogByBack
import io.github.taetae98coding.diary.feature.memo.ui.gemini.screenTestGeminiViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlacePickerMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.feature.memo.ui.sendTagAddedResult
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PICKER_TAG_ADD
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PICKER_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_PRIMARY_SET_DESCRIPTION
import io.github.taetae98coding.diary.feature.memo.ui.tag.DEFAULT_TAG_SELECT_LABEL
import io.github.taetae98coding.diary.feature.memo.ui.tag.EXERCISE_TAG_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.tag.WORK_TAG_TITLE
import io.github.taetae98coding.diary.feature.memo.ui.tag.awaitTagPickerRows
import io.github.taetae98coding.diary.feature.memo.ui.tag.dialogNodeWithText
import io.github.taetae98coding.diary.feature.memo.ui.tag.dialogNodesWithContentDescription
import io.github.taetae98coding.diary.feature.memo.ui.tag.hasPrimaryTagState
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

internal const val FIRST_ADDED_TAG_TITLE: String = "MemoTagFirstAdded"
internal val OTHER_ADD_REQUEST_KEY: Uuid = Uuid.parse("10000000-0000-0000-0000-000000000002")
internal const val SECOND_ADDED_TAG_TITLE: String = "MemoTagSecondAdded"

internal fun ComposeContentTestRule.openTagPicker() {
    onNodeWithText(DEFAULT_TAG_SELECT_LABEL).performScrollTo().performClick()
    waitForIdle()
}

internal fun ComposeContentTestRule.setMemoAddScreenForTagAdd(
    viewModels: MemoAddScreenViewModels,
    navigateToTagAdd: () -> Unit = {},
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

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MemoAddScreenTagAddTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-b0fb7327-b66b-40b9-b9c4-faa017b04f26 목록의 태그 추가 항목을 누르면 목록이 닫히고 TagAdd 이동을 요청한다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        var tagAddCount = 0
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = tagList),
            navigateToTagAdd = { tagAddCount += 1 },
        )

        composeRule.openTagPicker()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).performClick()
        composeRule.waitForIdle()

        tagAddCount shouldBe 1
        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-d11b50b3-121d-4983-88d6-1a660df2c883 태그를 하나도 추가하지 않고 돌아오면 선택과 대표 태그 지정이 그대로 유지된다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        var tagAddCount = 0
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = tagList),
            navigateToTagAdd = { tagAddCount += 1 },
        )
        composeRule.selectWorkTagAndPrimaryExerciseTag()

        composeRule.openTagPicker()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).performClick()
        composeRule.waitForIdle()

        tagAddCount shouldBe 1
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)
    }

    @Test
    fun `TC-c6fbd2c0-5893-496c-a939-9d69e0c0e39c TagAdd 화면에서 돌아와도 태그 선택 목록이 저절로 열리지 않는다`() {
        val addedTag = Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = listOf(addedTag)),
            resultEventBus = resultEventBus,
        )
        composeRule.openTagPicker()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).performClick()
        composeRule.waitForIdle()

        resultEventBus.sendTagAddedResult(id = addedTag.id)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertIsDisplayed()
    }

    private fun ComposeContentTestRule.selectWorkTagAndPrimaryExerciseTag() {
        openTagPicker()
        awaitTagPickerRows()
        dialogNodeWithText(WORK_TAG_TITLE).performClick()
        dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[1].performClick()
        closeDialogByBack()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MemoAddScreenTagAddedResultTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-1b126340-2892-425b-9c0e-af03b7126bbe TagAdd 화면에서 추가한 태그 하나가 돌아왔을 때 선택된다`() {
        val selectedTag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        val addedTag = Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = listOf(selectedTag, addedTag)),
            resultEventBus = resultEventBus,
        )
        composeRule.selectTag(title = WORK_TAG_TITLE)

        resultEventBus.sendTagAddedResult(id = addedTag.id)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
    }

    @Test
    fun `TC-1b126340-2892-425b-9c0e-af03b7126bbe TagAdd 화면에서 추가한 태그 여러 개가 돌아왔을 때 모두 선택된다`() {
        val selectedTag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        val firstAddedTag = Arb.tag(title = FIRST_ADDED_TAG_TITLE, isFinished = false).next()
        val secondAddedTag = Arb.tag(title = SECOND_ADDED_TAG_TITLE, isFinished = false).next()
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = listOf(selectedTag, firstAddedTag, secondAddedTag)),
            resultEventBus = resultEventBus,
        )
        composeRule.selectTag(title = WORK_TAG_TITLE)

        resultEventBus.sendTagAddedResult(id = firstAddedTag.id)
        resultEventBus.sendTagAddedResult(id = secondAddedTag.id)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(FIRST_ADDED_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(SECOND_ADDED_TAG_TITLE).assertExists()
    }

    @Test
    fun `TC-877ab043-5848-4383-9fcd-5b946be8b873 대표 태그를 지정하지 않았으면 자동 선택 후에도 대표 태그가 없다`() {
        val addedTag = Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = listOf(addedTag)),
            resultEventBus = resultEventBus,
        )

        resultEventBus.sendTagAddedResult(id = addedTag.id)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(0)
    }

    @Test
    fun `TC-877ab043-5848-4383-9fcd-5b946be8b873 대표 태그를 지정했으면 자동 선택 후에도 대표 태그 지정이 유지된다`() {
        val primaryTag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        val addedTag = Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = listOf(primaryTag, addedTag)),
            resultEventBus = resultEventBus,
        )
        composeRule.selectPrimaryTag(index = 0)

        resultEventBus.sendTagAddedResult(id = addedTag.id)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)
        composeRule.onNode(hasPrimaryTagState() and hasText(WORK_TAG_TITLE)).assertExists()
    }

    @Test
    fun `TC-5e392596-9dec-42ea-99c5-3790e3891bab 자동 선택된 태그의 선택을 해제하면 다시 선택되지 않는다`() {
        val addedTag = Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = listOf(addedTag)),
            resultEventBus = resultEventBus,
        )
        resultEventBus.sendTagAddedResult(id = addedTag.id)
        composeRule.waitForIdle()

        composeRule.openTagPicker()
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).performClick()
        composeRule.closeDialogByBack()

        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-1e495bf2-5f43-4927-829f-0086fd4a60e9 이 입력에서 이동하지 않은 TagAdd 화면의 태그는 자동 선택되지 않는다`() {
        val addedTag = Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()
        val resultEventBus = ResultEventBus()
        composeRule.setMemoAddScreenForTagAdd(
            viewModels = screenTestRealViewModel(tagList = listOf(addedTag)),
            resultEventBus = resultEventBus,
        )

        resultEventBus.sendTagAddedResult(id = addedTag.id, requestKey = OTHER_ADD_REQUEST_KEY)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertDoesNotExist()
    }

    private fun ComposeContentTestRule.selectTag(title: String) {
        openTagPicker()
        awaitTagPickerRows()
        dialogNodeWithText(title).performClick()
        closeDialogByBack()
    }

    private fun ComposeContentTestRule.selectPrimaryTag(index: Int) {
        openTagPicker()
        awaitTagPickerRows()
        dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[index].performClick()
        closeDialogByBack()
    }
}
