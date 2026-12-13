package io.github.taetae98coding.diary.feature.memo.ui.gemini

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.feature.memo.ui.TEST_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddScreen
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddScreenTestTheme
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddScreenViewModels
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddUiState
import io.github.taetae98coding.diary.feature.memo.ui.add.screenTestViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlacePickerMapViewModel
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MemoGeminiSettingRequiredTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-061303d8-59e2-40eb-aec4-eca114a536e4 기본 환경에서 설정이 갖춰지지 않으면 열지 않고 SettingGemini 화면으로 이동한다`() {
        assertSettingRequired(buttonDescription = DEFAULT_BUTTON_DESCRIPTION, removedMessage = DEFAULT_REMOVED_SETTING_REQUIRED_MESSAGE, dialogTitle = DEFAULT_DIALOG_TITLE)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-061303d8-59e2-40eb-aec4-eca114a536e4 한국어 환경에서 설정이 갖춰지지 않으면 열지 않고 SettingGemini 화면으로 이동한다`() {
        assertSettingRequired(buttonDescription = KOREAN_BUTTON_DESCRIPTION, removedMessage = KOREAN_REMOVED_SETTING_REQUIRED_MESSAGE, dialogTitle = KOREAN_DIALOG_TITLE)
    }

    @Test
    fun `TC-bb3ccdfd-81fa-459b-bae5-0895c588a2fc 메모 추가를 처리하는 중에도 생성 요청을 처리한다`() {
        val geminiViewModel = screenTestGeminiViewModel(uiState = MutableStateFlow(MemoGeminiUiState(isButtonVisible = true, step = MemoGeminiStep.PROMPT)))
        val viewModels = screenTestViewModel(uiState = MemoAddUiState(isInProgress = true))
        setMemoAddScreen(viewModels = viewModels, geminiViewModel = geminiViewModel)

        composeRule.onNode(hasText(DEFAULT_PROMPT_LABEL) and hasSetTextAction()).performTextInput(PROMPT)
        composeRule.onNodeWithText(DEFAULT_GENERATE_ACTION).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { geminiViewModel.generate(any()) }
    }

    private fun assertSettingRequired(
        buttonDescription: String,
        removedMessage: String,
        dialogTitle: String,
    ) {
        var geminiSettingCount = 0
        val effect = Channel<MemoGeminiEffect>(capacity = Channel.BUFFERED)
        val geminiViewModel = screenTestGeminiViewModel(uiState = MutableStateFlow(MemoGeminiUiState(isButtonVisible = true)))
        every { geminiViewModel.effect } returns effect.receiveAsFlow()
        every { geminiViewModel.open() } answers { effect.trySend(MemoGeminiEffect.SettingRequired).getOrThrow() }
        setMemoAddScreen(viewModels = screenTestViewModel(), geminiViewModel = geminiViewModel, navigateToGeminiSetting = { geminiSettingCount += 1 })

        composeRule.onNodeWithContentDescription(buttonDescription).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { geminiViewModel.open() }
        verify(exactly = 0) { geminiViewModel.generate(any()) }
        geminiSettingCount shouldBe 1
        composeRule.onNodeWithText(removedMessage).assertDoesNotExist()
        composeRule.onNodeWithText(dialogTitle).assertDoesNotExist()
    }

    private fun setMemoAddScreen(
        viewModels: MemoAddScreenViewModels,
        geminiViewModel: MemoGeminiViewModel,
        navigateToGeminiSetting: () -> Unit = {},
    ) {
        composeRule.setContent {
            MemoAddScreenTestTheme {
                MemoAddScreen(
                    navigateUp = {},
                    navigateToTagAdd = {},
                    navigateToTagDetail = {},
                    navigateToWebAdd = {},
                    navigateToWebDetail = {},
                    navigateToContactAdd = {},
                    navigateToContactDetail = {},
                    navigateToPlaceAdd = {},
                    navigateToPlaceDetail = {},
                    navigateToGeminiSetting = navigateToGeminiSetting,
                    initialTitle = "",
                    initialDescription = "",
                    initialDateTime = null,
                    addRequestKey = TEST_ADD_REQUEST_KEY,
                    componentVisibleProvider = { MemoAddScaffoldComponentVisible() },
                    isStandalone = true,
                    isEntryFocusRequested = true,
                    addViewModel = viewModels.viewModel,
                    tagViewModel = viewModels.tagViewModel,
                    webViewModel = viewModels.webViewModel,
                    contactViewModel = viewModels.contactViewModel,
                    placeViewModel = viewModels.placeViewModel,
                    placeMapViewModel = screenTestPlaceMapViewModel(),
                    placePickerMapViewModel = screenTestPlacePickerMapViewModel(),
                    geminiViewModel = geminiViewModel,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        private const val DEFAULT_BUTTON_DESCRIPTION = "Write with Gemini"
        private const val DEFAULT_PROMPT_LABEL = "Prompt"
        private const val DEFAULT_GENERATE_ACTION = "Generate"
        private const val PROMPT = "GeminiPromptWhileAdding"
        private const val DEFAULT_REMOVED_SETTING_REQUIRED_MESSAGE = "Please finish Gemini settings first."
        private const val DEFAULT_DIALOG_TITLE = "Write with Gemini"
        private const val KOREAN_BUTTON_DESCRIPTION = "Gemini 작성"
        private const val KOREAN_REMOVED_SETTING_REQUIRED_MESSAGE = "Gemini 설정을 먼저 완료해 주세요."
        private const val KOREAN_DIALOG_TITLE = "Gemini 작성"
    }
}
