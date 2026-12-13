@file:OptIn(ExperimentalTestApi::class)

package io.github.taetae98coding.diary.compose.core.input

import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.ImeAction
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import io.mockk.verify
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class DiaryTitleInputTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-2b021010-a337-4c45-9992-0d5829d9011a 기본 환경에서 제목 입력 라벨은 Title이다`() {
        setDiaryTitleInput()

        composeRule.onNodeWithText(DEFAULT_LABEL).assertExists()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-2b021010-a337-4c45-9992-0d5829d9011a 한국어 환경에서 제목 입력 라벨은 제목이다`() {
        setDiaryTitleInput()

        composeRule.onNodeWithText(KOREAN_LABEL).assertExists()
    }

    @Test
    fun `TC-2db1e950-9dda-4d43-9a57-320e104fa91d 엔터를 눌러도 줄이 나뉘지 않는다`() {
        lateinit var state: DiaryTitleInputState
        setDiaryTitleInput(initialText = INITIAL_TEXT, onState = { state = it })
        composeRule.onNode(hasSetTextAction()).performClick()

        composeRule.onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }

        composeRule.runOnIdle { state.text.toString() shouldBe INITIAL_TEXT }
    }

    @Test
    fun `TC-8df8ab42-439e-4746-b70d-5769edc28a60 줄바꿈이 섞인 글을 붙여 넣으면 공백으로 바꾼다`() {
        lateinit var state: DiaryTitleInputState
        setDiaryTitleInput(onState = { state = it })

        listOf(
            "장보기\n우유" to "장보기 우유",
            "장보기\n\n우유" to "장보기  우유",
            "장보기\r\n우유" to "장보기 우유",
        ).forEach { (pasted, expected) ->
            composeRule.runOnIdle { state.textFieldState.clearText() }
            composeRule.onNode(hasSetTextAction()).performTextInput(pasted)

            composeRule.runOnIdle { state.text.toString() shouldBe expected }
        }
    }

    @Test
    fun `TC-6ebff0ef-7ef6-484f-9320-797193da9091 입력 칸의 폭보다 긴 제목을 입력해도 입력 칸이 여러 줄로 늘어나지 않는다`() {
        lateinit var state: DiaryTitleInputState
        setDiaryTitleInput(initialText = INITIAL_TEXT, onState = { state = it })
        val shortTitleHeight = titleInputHeight()

        composeRule.runOnIdle { state.textFieldState.setTextAndPlaceCursorAtEnd(LONG_TITLE) }
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction()).assert(hasText(LONG_TITLE))
        titleInputLineCount() shouldBe 1
        titleInputHeight() shouldBe shortTitleHeight
    }

    private fun titleInputHeight(): Int =
        composeRule
            .onNode(hasSetTextAction())
            .fetchSemanticsNode()
            .size.height

    private fun titleInputLineCount(): Int {
        val layoutResultList = mutableListOf<TextLayoutResult>()
        val _ =
            composeRule
                .onNode(hasSetTextAction())
                .fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult]
                .action
                ?.invoke(layoutResultList)

        return layoutResultList.single().lineCount
    }

    @Test
    fun `TC-0669514d-68cd-47d0-840c-c01e3ac05c18 지우기 버튼을 선택하면 텍스트가 비워지고 초점이 제목 입력에 남는다`() {
        lateinit var state: DiaryTitleInputState
        setDiaryTitleInput(initialText = INITIAL_TEXT, onState = { state = it })

        composeRule.onNodeWithContentDescription(DEFAULT_CLEAR_DESCRIPTION).performClick()

        composeRule.runOnIdle { state.text.toString() shouldBe "" }
        composeRule.onNodeWithText(INITIAL_TEXT).assertDoesNotExist()
        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `TC-48afecbd-f64f-495f-87a8-885a6bbd09fc 제목이 비어 있으면 지우기 버튼이 표시되지 않는다`() {
        setDiaryTitleInput()

        composeRule.onNodeWithContentDescription(DEFAULT_CLEAR_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-eade93ed-5de8-4a91-8b56-229784e11052 기본 환경에서 제목이 채워져 있어도 Title 라벨이 보이고 필수 표시는 없다`() {
        setDiaryTitleInput(initialText = INITIAL_TEXT)

        composeRule.onNode(hasSetTextAction()).assert(hasText(INITIAL_TEXT))
        composeRule.onNodeWithText(DEFAULT_LABEL).assertExists()
        composeRule.onAllNodes(hasText(REQUIRED_MARK, substring = true)).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-eade93ed-5de8-4a91-8b56-229784e11052 한국어 환경에서 제목이 채워져 있어도 제목 라벨이 보이고 필수 표시는 없다`() {
        setDiaryTitleInput(initialText = INITIAL_TEXT)

        composeRule.onNode(hasSetTextAction()).assert(hasText(INITIAL_TEXT))
        composeRule.onNodeWithText(KOREAN_LABEL).assertExists()
        composeRule.onAllNodes(hasText(REQUIRED_MARK, substring = true)).assertCountEquals(0)
    }

    @Test
    fun `TC-017127f2-99e1-49fa-a911-f3d3c1b3fecf 화면 키보드에서 입력을 마치는 키를 누르면 화면 키보드가 닫히고 초점은 옮겨 가지 않는다`() {
        val keyboardController = mockk<SoftwareKeyboardController>(relaxed = true)
        composeRule.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboardController) {
                DiaryTheme {
                    DiaryTitleInput(state = rememberDiaryTitleInputState(initialText = INITIAL_TEXT))
                }
            }
        }
        val title = composeRule.onNode(hasSetTextAction())
        title.performClick()
        title.assertIsFocused()

        title.performImeAction()
        composeRule.waitForIdle()

        title.fetchSemanticsNode().config[SemanticsProperties.ImeAction] shouldBe ImeAction.Done
        verify { keyboardController.hide() }
        title.assertIsFocused()
        composeRule.onNodeWithContentDescription(DEFAULT_CLEAR_DESCRIPTION).assertIsNotFocused()
    }

    private fun setDiaryTitleInput(
        initialText: String = "",
        onState: (DiaryTitleInputState) -> Unit = {},
    ) {
        composeRule.setContent {
            DiaryTheme {
                val state = rememberDiaryTitleInputState(initialText = initialText)
                onState(state)
                DiaryTitleInput(state = state)
            }
        }
    }

    public companion object {
        private const val DEFAULT_LABEL = "Title"
        private const val KOREAN_LABEL = "제목"
        private const val INITIAL_TEXT = "DiaryTitleInputValue"
        private val LONG_TITLE = List(40) { index -> "긴제목$index" }.joinToString(separator = " ")
        private const val DEFAULT_CLEAR_DESCRIPTION = "Clear text"
        private const val REQUIRED_MARK = "*"
    }
}
