package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.retain.LocalRetainedValuesStoreProvider
import androidx.compose.runtime.retain.ManagedRetainedValuesStore
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoUseCase
import io.github.taetae98coding.diary.feature.memo.ui.TEST_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.memo.ui.gemini.screenTestGeminiViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlacePickerMapViewModel
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.todayIn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
class MemoAddScreenRetentionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-57275378-6577-4ed4-8418-78a8eb3f56b0 화면이 다시 만들어져 복원되어도 입력한 제목, 설명, 컬러, 기간을 유지한다`() {
        val title = "title-${Arb.nonBlankString().next()}"
        val description = "description-${Arb.nonBlankString().next()}"
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault()).toDefaultDisplayText()
        val viewModels = screenTestViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            MemoAddScreenTestTheme {
                TestMemoAddScreen(viewModels = viewModels)
            }
        }

        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(title)
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput(description)
        composeRule.onNode(hasRole(Role.Switch)).performScrollTo().performClick()
        composeRule.waitForIdle()
        val color = composeRule.colorHexText()

        // 화면 구성 변경과 메모리 정리 뒤 복원은 모두 저장해 둔 화면 상태로 입력 내용을 다시 채운다.
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(title))
        composeRule.onAllNodes(hasSetTextAction())[1].assert(hasText(description))
        composeRule.colorHexText() shouldBe color
        composeRule.onNode(hasRole(Role.Switch)).assertIsOn()
        composeRule.onNode(hasRole(Role.Checkbox)).assertIsOn()
        composeRule.onAllNodesWithText(today).assertCountEquals(2)
    }

    @Test
    fun `TC-91c79196-39ac-4ba8-964f-0e6c4f20ba85 저장에 실패하면 안내 없이 작성 내용을 유지하고 진행 상태만 해제한다`() {
        val title = "title-${Arb.nonBlankString().next()}"
        val description = "description-${Arb.nonBlankString().next()}"
        val addMemoUseCase = mockk<AddMemoUseCase>()
        coEvery { addMemoUseCase(any<AddMemoUseCase.Parameter>()) } returns Result.failure(IllegalStateException(Arb.string().next()))
        val viewModels = screenTestRealViewModel(addMemoUseCase = addMemoUseCase)
        composeRule.setContent {
            MemoAddScreenTestTheme {
                TestMemoAddScreen(viewModels = viewModels)
            }
        }

        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(title)
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput(description)
        val color = composeRule.colorHexText()

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_ADD_SUCCEEDED_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_TITLE_BLANK_MESSAGE).assertDoesNotExist()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(title))
        composeRule.onAllNodes(hasSetTextAction())[1].assert(hasText(description))
        composeRule.colorHexText() shouldBe color
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()

        composeRule.onAllNodes(hasSetTextAction()).onFirst().performKeyInput {
            keyDown(Key.MetaLeft)
            keyDown(Key.Enter)
            keyUp(Key.Enter)
            keyUp(Key.MetaLeft)
        }
        composeRule.waitForIdle()

        coVerify(exactly = 2) { addMemoUseCase(any<AddMemoUseCase.Parameter>()) }
    }

    @Test
    fun `TC-b0a211ff-74a0-4b92-bb58-1ace0c91aab4 화면이 재생성되면 표시 중이던 추가 성공 안내를 다시 표시하지 않는다`() {
        assertFeedbackNotRestored(effect = MemoAddEffect.AddSucceeded, message = DEFAULT_ADD_SUCCEEDED_MESSAGE)
    }

    @Test
    fun `TC-b0a211ff-74a0-4b92-bb58-1ace0c91aab4 화면이 재생성되면 표시 중이던 제목 미입력 안내를 다시 표시하지 않는다`() {
        assertFeedbackNotRestored(effect = MemoAddEffect.TitleBlank, message = DEFAULT_TITLE_BLANK_MESSAGE)
    }

    private fun assertFeedbackNotRestored(
        effect: MemoAddEffect,
        message: String,
    ) {
        val effectChannel = Channel<MemoAddEffect>(capacity = Channel.BUFFERED)
        val viewModels = screenTestViewModel(effect = effectChannel.receiveAsFlow())
        every { viewModels.viewModel.add(detail = any(), tagSelection = any(), webIdSet = any(), contactIdSet = any(), placeIdSet = any()) } answers {
            effectChannel.trySend(effect).getOrThrow()
        }
        val restorationTester = StateRestorationTester(composeRule)
        // 화면이 다시 만들어지는 동안에는 저장 상태와 retain 값이 함께 남는다.
        val store = ManagedRetainedValuesStore()
        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = store) {
                MemoAddScreenTestTheme {
                    TestMemoAddScreen(viewModels = viewModels)
                }
            }
        }

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(message).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(message).assertDoesNotExist()
    }

    @Test
    fun `TC-e51cf05e-9137-4ec1-a8fe-be53183e2e9e 화면이 재생성되면 제목 입력에 초점을 다시 두지 않는다`() {
        // 화면이 다시 만들어지는 동안에는 저장 상태와 retain 값이 함께 남는다.
        assertTitleFocusAfterRestore(store = ManagedRetainedValuesStore(), isTitleFocused = false)
    }

    @Test
    fun `TC-a968f53f-57b0-48cc-abcc-fb0db77bd94c 시스템이 앱을 정리한 뒤 복원하면 제목 입력에 다시 초점을 둔다`() {
        // 시스템이 앱을 정리하면 retain 값은 남지 않고 저장 상태만 되살아난다.
        assertTitleFocusAfterRestore(store = null, isTitleFocused = true)
    }

    private fun assertTitleFocusAfterRestore(
        store: ManagedRetainedValuesStore?,
        isTitleFocused: Boolean,
    ) {
        val viewModels = screenTestViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            if (store == null) {
                MemoAddScreenTestTheme { TestMemoAddScreen(viewModels = viewModels) }
            } else {
                LocalRetainedValuesStoreProvider(store = store) {
                    MemoAddScreenTestTheme { TestMemoAddScreen(viewModels = viewModels) }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsFocused()
        composeRule.onAllNodes(hasSetTextAction())[1].performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsNotFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        if (isTitleFocused) {
            composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsFocused()
        } else {
            composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsNotFocused()
        }
    }

    public companion object {
        private const val DEFAULT_ADD_BUTTON_DESCRIPTION = "Add memo"
        private const val DEFAULT_ADD_SUCCEEDED_MESSAGE = "Memo added."
        private const val DEFAULT_TITLE_BLANK_MESSAGE = "Please enter a title."
        private val DEFAULT_MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        private fun hasRole(role: Role): SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

        private fun LocalDate.toDefaultDisplayText(): String = "${DEFAULT_MONTH_NAMES[month.number - 1]} $day, $year"
    }
}

@Composable
private fun TestMemoAddScreen(viewModels: MemoAddScreenViewModels) {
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
        navigateToTagAdd = {},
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
