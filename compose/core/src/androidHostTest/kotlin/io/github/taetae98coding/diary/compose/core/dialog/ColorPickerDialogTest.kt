package io.github.taetae98coding.diary.compose.core.dialog

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ColorPickerDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-0649b2e2-c62b-40c2-b02d-0cd8e84d9e2f R G B 슬라이더를 각각 움직이면 미리보기 컬러와 Hex 입력 칸이 함께 갱신된다`() {
        val state = setColorPickerDialog(initialColor = Color.Black)

        listOf(
            RED_HEX to Color.Red,
            YELLOW_HEX to Color.Yellow,
            WHITE_HEX to Color.White,
        ).forEachIndexed { index, (expectedHex, expectedColor) ->
            composeRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))[index]
                .performSemanticsAction(SemanticsActions.SetProgress) { val _ = it(CHANNEL_MAX) }
            composeRule.waitForIdle()

            composeRule.onNode(hasSetTextAction()).assert(hasText(expectedHex))
            composeRule.runOnIdle { state.color shouldBe expectedColor }
        }
    }

    @Test
    fun `TC-9b101c98-5fd7-41c4-a92b-3efc4def6ac0 무작위 컬러 버튼을 누르면 편집 컬러가 무작위 컬러로 갱신된다`() {
        setColorPickerDialog(initialColor = Color.Black)

        composeRule.onNodeWithContentDescription(DEFAULT_RANDOM_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        val hexText =
            composeRule
                .onNode(hasSetTextAction())
                .fetchSemanticsNode()
                .config[SemanticsProperties.EditableText]
                .text

        HEX_REGEX.matches(hexText) shouldBe true

        val rgb = hexText.removePrefix("#").toInt(radix = 16)
        assertChannelSliders(
            red = (rgb shr 16 and 0xFF).toFloat(),
            green = (rgb shr 8 and 0xFF).toFloat(),
            blue = (rgb and 0xFF).toFloat(),
        )
    }

    @Test
    fun `TC-55fc5ea7-b73d-477f-973f-a07b22b75764 유효한 Hex 입력만 편집 컬러에 반영한다`() {
        val state = setColorPickerDialog(initialColor = BASE_COLOR)

        listOf(
            "#3A7BD5" to TYPED_COLOR,
            "3A7BD5" to TYPED_COLOR,
            "#3a7bd5" to TYPED_COLOR,
            "#3A7BD" to BASE_COLOR,
            "#3A7BD5F" to BASE_COLOR,
            "#GGGGGG" to BASE_COLOR,
            "" to BASE_COLOR,
        ).forEach { (input, expectedColor) ->
            composeRule.onNode(hasSetTextAction()).performTextReplacement(BASE_HEX)
            composeRule.waitForIdle()

            if (input.isEmpty()) {
                composeRule.onNode(hasSetTextAction()).performTextClearance()
            } else {
                composeRule.onNode(hasSetTextAction()).performTextReplacement(input)
            }
            composeRule.waitForIdle()

            composeRule.runOnIdle { state.color shouldBe expectedColor }
            val channels = if (expectedColor == TYPED_COLOR) TYPED_CHANNELS else BASE_CHANNELS
            assertChannelSliders(red = channels[0], green = channels[1], blue = channels[2])
        }
    }

    @Test
    fun `TC-55fc5ea7-b73d-477f-973f-a07b22b75764 전환 중에 다시 입력한 유효한 Hex도 반영한다`() {
        val state = setColorPickerDialog(initialColor = BASE_COLOR)

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(hasSetTextAction()).performTextReplacement(TYPED_HEX)
        composeRule.mainClock.advanceTimeBy(TRANSITION_PART_MILLIS)
        composeRule.runOnIdle { state.color shouldNotBe TYPED_COLOR }

        composeRule.onNode(hasSetTextAction()).performTextReplacement(SECOND_HEX)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction()).assert(hasText(SECOND_HEX))
        composeRule.runOnIdle { state.color shouldBe SECOND_COLOR }
    }

    @Test
    fun `TC-c0f0cdd2-379c-4ab8-b49d-e31dd07ae25f 전환 중에 확인하면 마지막으로 입력한 유효 컬러를 확정한다`() {
        var confirmedColor: Color? = null
        val state = setColorPickerDialog(initialColor = BASE_COLOR, onConfirm = { confirmedColor = it })

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(hasSetTextAction()).performTextReplacement(TYPED_HEX)
        composeRule.mainClock.advanceTimeBy(TRANSITION_PART_MILLIS)
        composeRule.runOnIdle { state.color shouldNotBe TYPED_COLOR }

        composeRule.onNodeWithText(DEFAULT_CONFIRM).performClick()

        confirmedColor shouldBe TYPED_COLOR
    }

    private fun assertChannelSliders(
        red: Float,
        green: Float,
        blue: Float,
    ) {
        val values =
            composeRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
                .fetchSemanticsNodes()
                .map { it.config[SemanticsProperties.ProgressBarRangeInfo].current }

        values shouldContainExactly listOf(red, green, blue)
    }

    private fun setColorPickerDialog(
        initialColor: Color,
        onConfirm: (Color) -> Unit = {},
    ): ColorPickerState {
        lateinit var state: ColorPickerState
        composeRule.setContent {
            state = rememberColorPickerState(initialColor = initialColor)
            DiaryTheme {
                ColorPickerDialog(
                    state = state,
                    onDismissRequest = {},
                    onConfirm = onConfirm,
                )
            }
        }
        return state
    }

    public companion object {
        private const val CHANNEL_MAX = 255F
        private const val RED_HEX = "#FF0000"
        private const val YELLOW_HEX = "#FFFF00"
        private const val WHITE_HEX = "#FFFFFF"
        private const val BASE_HEX = "#102030"
        private const val TYPED_HEX = "#3A7BD5"
        private const val SECOND_HEX = "#C04080"
        private const val DEFAULT_CONFIRM = "Confirm"
        private const val TRANSITION_PART_MILLIS = 48L
        private const val DEFAULT_RANDOM_DESCRIPTION = "Random color"
        private val BASE_COLOR = Color(color = 0xFF102030.toInt())
        private val TYPED_COLOR = Color(color = 0xFF3A7BD5.toInt())
        private val SECOND_COLOR = Color(color = 0xFFC04080.toInt())
        private val BASE_CHANNELS = listOf(16F, 32F, 48F)
        private val TYPED_CHANNELS = listOf(58F, 123F, 213F)
        private val HEX_REGEX = Regex(pattern = "#[0-9A-F]{6}")
    }
}
