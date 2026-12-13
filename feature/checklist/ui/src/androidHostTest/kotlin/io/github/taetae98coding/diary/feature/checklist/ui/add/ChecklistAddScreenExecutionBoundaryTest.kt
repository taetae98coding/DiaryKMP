package io.github.taetae98coding.diary.feature.checklist.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.LocalRetainedValuesStoreProvider
import androidx.compose.runtime.retain.ManagedRetainedValuesStore
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.domain.checklist.usecase.AddChecklistUseCase
import io.github.taetae98coding.diary.feature.checklist.ui.ChecklistTagTestTheme
import io.github.taetae98coding.diary.feature.checklist.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.checklist.ui.addTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.checklist.ui.editableText
import io.github.taetae98coding.diary.feature.checklist.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class ChecklistAddScreenExecutionBoundaryTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-071a5f36-702a-4301-9770-3f819bfce754 화면이 재생성되어도 제목 입력으로 초점을 다시 옮기지 않는다`() {
        val viewModel = relaxedViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        val store = ManagedRetainedValuesStore()
        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = store) { ChecklistAddScreenContent(viewModel = viewModel) }
        }
        moveFocusFromTitleToItem()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        titleInput().assertIsNotFocused()
    }

    @Test
    fun `TC-9366878e-6df0-4fad-b77e-bb061e93ed7e 시스템이 앱을 정리했다가 되살리면 제목 입력에 다시 초점을 둔다`() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            ChecklistAddScreenContent(viewModel = remember { relaxedViewModel() })
        }
        moveFocusFromTitleToItem()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        titleInput().assertIsFocused()
    }

    @Test
    fun `TC-45ee41a6-4a15-4e46-9121-80b3cd07f03e 추가를 처리하는 동안 화면이 재생성되어도 추가가 이어서 진행된다`() {
        val gate = CompletableDeferred<Unit>()
        val useCase = mockk<AddChecklistUseCase>()
        coEvery { useCase(parameter = any()) } coAnswers {
            gate.await()
            Result.success(Arb.kotlinUuid().next())
        }
        val viewModel = ChecklistAddViewModel(addChecklistUseCase = useCase)
        val restorationTester = StateRestorationTester(composeRule)
        val store = ManagedRetainedValuesStore()
        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = store) { ChecklistAddScreenContent(viewModel = viewModel) }
        }
        composeRule.waitForIdle()
        titleInput().performTextInput(TRIP)
        clickAdd()
        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertExists()
        gate.complete(Unit)
        composeRule.waitForIdle()

        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertDoesNotExist()
        titleInput().editableText() shouldBe ""
        composeRule.onNodeWithText(DEFAULT_ADD_SUCCEEDED).assertExists()
        coVerify(exactly = 1) { useCase(parameter = any()) }
    }

    private fun moveFocusFromTitleToItem() {
        composeRule.waitForIdle()
        titleInput().assertIsFocused()
        itemInput().performClick()
        composeRule.waitForIdle()
        itemInput().assertIsFocused()
    }

    private fun clickAdd() {
        composeRule.onNode(hasContentDescription(DEFAULT_ADD)).performClick()
        composeRule.waitForIdle()
    }

    private fun titleInput(): SemanticsNodeInteraction = composeRule.onAllNodes(hasSetTextAction())[TITLE_INPUT_INDEX]

    private fun itemInput(): SemanticsNodeInteraction = composeRule.onAllNodes(hasSetTextAction())[ITEM_INPUT_INDEX]

    @Composable
    private fun ChecklistAddScreenContent(viewModel: ChecklistAddViewModel) {
        ChecklistTagTestTheme {
            ChecklistAddScreen(
                isEntryFocusRequested = true,
                navigateUp = {},
                componentVisibleProvider = { ChecklistAddScaffoldComponentVisible() },
                addViewModel = viewModel,
                navigateToTagAdd = {},
                navigateToTagDetail = {},
                tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                tagViewModel = addTagScreenTestViewModel(),
            )
        }
    }

    private fun relaxedViewModel(): ChecklistAddViewModel =
        mockk<ChecklistAddViewModel>(relaxed = true).apply {
            every { uiState } returns MutableStateFlow(ChecklistAddUiState())
            every { effect } returns Channel<ChecklistAddEffect>().receiveAsFlow()
        }

    private fun progressIndicator(): SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

    private companion object {
        const val TITLE_INPUT_INDEX = 0
        const val ITEM_INPUT_INDEX = 2
        const val DEFAULT_ADD = "Add checklist"
        const val DEFAULT_ADD_SUCCEEDED = "Checklist added."
        const val TRIP = "여행 준비"
    }
}
