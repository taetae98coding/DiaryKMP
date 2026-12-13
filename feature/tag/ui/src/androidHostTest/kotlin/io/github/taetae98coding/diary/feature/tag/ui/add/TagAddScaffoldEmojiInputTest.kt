package io.github.taetae98coding.diary.feature.tag.ui.add

import android.view.MotionEvent
import androidx.activity.ComponentDialog
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.feature.tag.ui.form.rememberTagAddFormState
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
class TagAddScaffoldEmojiInputTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-438b9bcd-6a71-41bf-b022-79251f519873 이모지 입력에는 문자 하나만 남는다`() {
        setTagAddScaffold()

        listOf(
            RUNNER to RUNNER,
            MAN_RUNNING to MAN_RUNNING,
            RUNNER + SWIMMER to SWIMMER,
            KOREA_FLAG + JAPAN_FLAG to JAPAN_FLAG,
            "abc" to "c",
            NON_EMOJI_CHARACTER to NON_EMOJI_CHARACTER,
        ).forEach { (input, expected) ->
            composeRule.emojiInput().performClick()
            composeRule.waitForIdle()
            composeRule.emojiDialogInput().performTextReplacement(input)
            composeRule.waitForIdle()

            composeRule
                .emojiDialogInput()
                .fetchSemanticsNode()
                .config[SemanticsProperties.EditableText]
                .text shouldBe expected

            composeRule.onNodeWithText(DEFAULT_EMOJI_CONFIRM).performClick()
            composeRule.waitForIdle()

            composeRule.emojiInput().assert(hasText(expected))
        }
    }

    @Test
    fun `TC-708ee5cd-3c4a-40a6-9985-9adaf7f9c9be 이모지 입력에 문자가 있으면 새로 입력한 문자로 대체된다`() {
        setTagAddScaffold()

        composeRule.emojiInput().performClick()
        composeRule.waitForIdle()
        composeRule.emojiDialogInput().performTextReplacement(RUNNER)
        composeRule.waitForIdle()
        composeRule.emojiDialogInput().performTextInput(SWIMMER)
        composeRule.waitForIdle()

        composeRule
            .emojiDialogInput()
            .fetchSemanticsNode()
            .config[SemanticsProperties.EditableText]
            .text shouldBe SWIMMER

        composeRule.onNodeWithText(DEFAULT_EMOJI_CONFIRM).performClick()
        composeRule.waitForIdle()

        composeRule.emojiInput().assert(hasText(SWIMMER))
    }

    @Test
    fun `TC-51826b66-72d3-4bf5-aad0-4e7918aacee7 이모지 입력 창에서 확인하면 반영하고 확인하지 않고 닫으면 이모지를 그대로 둔다`() {
        setTagAddScaffold()

        listOf(
            EmojiDialogCase(name = "확인", edited = SWIMMER, close = ::confirm, expected = SWIMMER),
            EmojiDialogCase(name = "비운 채 확인", edited = "", close = ::confirm, expected = DEFAULT_EMOJI_LABEL),
            EmojiDialogCase(name = "취소", edited = SWIMMER, close = ::cancel, expected = RUNNER),
            EmojiDialogCase(name = "뒤로가기", edited = SWIMMER, close = ::pressBack, expected = RUNNER),
            EmojiDialogCase(name = "입력 창 바깥 선택", edited = SWIMMER, close = ::clickOutside, expected = RUNNER),
        ).forEach { case ->
            withClue(case.name) {
                setEmoji(RUNNER)
                composeRule.emojiInput().performClick()
                composeRule.waitForIdle()
                composeRule
                    .emojiDialogInput()
                    .fetchSemanticsNode()
                    .config[SemanticsProperties.EditableText]
                    .text shouldBe RUNNER

                composeRule.emojiDialogInput().performTextReplacement(case.edited)
                composeRule.waitForIdle()
                case.close()
                composeRule.waitForIdle()

                composeRule.onAllNodes(isDialog()).fetchSemanticsNodes().size shouldBe 0
                composeRule.emojiInput().assert(hasText(case.expected))
            }
        }
    }

    private fun setEmoji(emoji: String) {
        composeRule.emojiInput().performClick()
        composeRule.waitForIdle()
        composeRule.emojiDialogInput().performTextReplacement(emoji)
        confirm()
        composeRule.waitForIdle()
    }

    private fun confirm() {
        composeRule.onNodeWithText(DEFAULT_EMOJI_CONFIRM).performClick()
    }

    private fun cancel() {
        composeRule.onNodeWithText(DEFAULT_EMOJI_CANCEL).performClick()
    }

    // 시스템 뒤로가기와 바깥 누르기는 입력 창이 띄운 실제 Dialog 창으로 들어오므로 그 창에 직접 보낸다.
    private fun pressBack() {
        composeRule.runOnIdle { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
    }

    private fun clickOutside() {
        composeRule.runOnIdle {
            val dialog = ShadowDialog.getLatestDialog()
            listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
                val event = MotionEvent.obtain(0L, 0L, action, OUTSIDE_POSITION, OUTSIDE_POSITION, 0)
                val _ = dialog.dispatchTouchEvent(event)
                event.recycle()
            }
        }
    }

    @Test
    fun `기본 환경에서 이모지 입력 라벨은 Emoji이다`() {
        setTagAddScaffold()

        composeRule.onNodeWithText(DEFAULT_EMOJI_LABEL).assertExists()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 환경에서 이모지 입력 라벨은 이모지이다`() {
        setTagAddScaffold()

        composeRule.onNodeWithText(KOREAN_EMOJI_LABEL).assertExists()
    }

    private fun setTagAddScaffold() {
        composeRule.setContent {
            DiaryTheme {
                TagAddScaffold(
                    state = rememberTagAddFormState(initialColor = Color.Red),
                    uiStateProvider = { TagAddUiState() },
                    onEvent = {},
                    onLinkPickerEvent = {},
                )
            }
        }
    }

    public companion object {
        private const val KOREAN_EMOJI_LABEL = "이모지"
        private const val RUNNER = "🏃"
        private const val OUTSIDE_POSITION = -100F
        private const val SWIMMER = "🏊"
        private const val MAN_RUNNING = "🏃‍♂️"
        private const val KOREA_FLAG = "🇰🇷"
        private const val JAPAN_FLAG = "🇯🇵"
        private const val NON_EMOJI_CHARACTER = "가"
    }
}

private data class EmojiDialogCase(
    val name: String,
    val edited: String,
    val close: () -> Unit,
    val expected: String,
)
