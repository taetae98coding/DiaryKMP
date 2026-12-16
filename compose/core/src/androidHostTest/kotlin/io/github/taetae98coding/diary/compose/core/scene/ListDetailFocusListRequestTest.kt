package io.github.taetae98coding.diary.compose.core.scene

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import io.github.taetae98coding.diary.compose.testing.performAddShortcut
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h800dp")
class ListDetailFocusListRequestTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val host = ListDetailFocusTestHost()

    @Test
    fun `초점이 있던 상세 영역의 화면이 사라져 초점이 없으면 목록의 단축키 처리기가 초점을 받는다`() {
        host.backStack.addAll(listOf(PlainDetailKey, InputDetailKey))
        composeRule.setContent { host.FocusNavDisplay() }
        composeRule.onNodeWithTag(DETAIL_INPUT_TAG).performClick()
        composeRule.onNodeWithTag(DETAIL_INPUT_TAG).assertIsFocused()

        composeRule.runOnIdle { host.backStack.removeLastOrNull() }
        composeRule.waitForIdle()
        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.listAddCount shouldBe 1
    }

    @Test
    fun `상세 영역에 새로 놓인 화면이 단축키를 처리하면 목록 대신 그 화면이 초점을 받는다`() {
        host.backStack.addAll(listOf(ShortcutDetailKey, InputDetailKey))
        composeRule.setContent { host.FocusNavDisplay() }
        composeRule.onNodeWithTag(DETAIL_INPUT_TAG).performClick()
        composeRule.onNodeWithTag(DETAIL_INPUT_TAG).assertIsFocused()

        composeRule.runOnIdle { host.backStack.removeLastOrNull() }
        composeRule.waitForIdle()
        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.detailAddCount shouldBe 1
        host.listAddCount shouldBe 0
    }

    @Test
    fun `초점이 있던 placeholder가 상세로 바뀌어 초점이 없으면 목록의 단축키 처리기가 초점을 받는다`() {
        composeRule.setContent { host.FocusNavDisplay() }
        composeRule.onNodeWithTag(PLACEHOLDER_INPUT_TAG).performClick()
        composeRule.onNodeWithTag(PLACEHOLDER_INPUT_TAG).assertIsFocused()

        composeRule.runOnIdle { host.backStack.add(PlainDetailKey) }
        composeRule.waitForIdle()
        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.listAddCount shouldBe 1
    }
}
