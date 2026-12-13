package io.github.taetae98coding.diary.compose.core.shortcut

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AddShortcutFocusTest {
    @get:Rule
    val composeRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

    @Test
    fun `TC-6bda09c9-e386-487c-82be-46b9801b3b42 사용자가 옮긴 초점은 추가를 다시 실행할 수 있게 되어도 단축키 영역으로 돌아오지 않는다`() {
        var isEnabled by mutableStateOf(false)
        val otherFocusRequester = FocusRequester()
        composeRule.setContent {
            Box(modifier = Modifier.size(100.dp).addShortcut(isEnabledProvider = { isEnabled }) {}) {
                Box(
                    modifier =
                        Modifier
                            .size(10.dp)
                            .testTag(OTHER_TEST_TAG)
                            .focusRequester(otherFocusRequester)
                            .focusable(),
                )
            }
        }
        composeRule.runOnIdle { otherFocusRequester.requestFocus() }
        composeRule.onNodeWithTag(OTHER_TEST_TAG).assertIsFocused()

        composeRule.runOnIdle { isEnabled = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(OTHER_TEST_TAG).assertIsFocused()
    }

    private companion object {
        const val OTHER_TEST_TAG = "AddShortcutOther"
    }
}
