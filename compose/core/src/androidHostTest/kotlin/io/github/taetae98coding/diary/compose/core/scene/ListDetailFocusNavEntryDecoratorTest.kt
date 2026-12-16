package io.github.taetae98coding.diary.compose.core.scene

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import io.github.taetae98coding.diary.compose.testing.performAddShortcut
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h800dp")
class ListDetailFocusNavEntryDecoratorTest {
    @get:Rule
    val composeRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

    private val host = ListDetailFocusTestHost()

    @Test
    fun `초점이 목록에 있으면 상세 영역의 화면이 사라져도 초점을 옮기지 않는다`() {
        host.backStack.add(InputDetailKey)
        composeRule.setContent { host.FocusNavDisplay() }
        composeRule.onNodeWithTag(LIST_ITEM_TAG).requestFocus()
        composeRule.onNodeWithTag(LIST_ITEM_TAG).assertIsFocused()

        composeRule.runOnIdle { host.backStack.removeLastOrNull() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(LIST_ITEM_TAG).assertIsFocused()
    }

    @Test
    fun `목록에 초점을 둔 채 화면이 다시 만들어지면 목록의 단축키 처리기만 초점을 받는다`() {
        host.backStack.add(ShortcutDetailKey)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { host.FocusNavDisplay() }
        composeRule.onNodeWithTag(LIST_ITEM_TAG).requestFocus()
        composeRule.onNodeWithTag(LIST_ITEM_TAG).assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.listAddCount shouldBe 1
        host.detailAddCount shouldBe 0
    }

    @Test
    fun `상세에 초점을 둔 채 화면이 다시 만들어지면 상세의 단축키 처리기만 초점을 받는다`() {
        host.backStack.add(ShortcutDetailKey)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { host.FocusNavDisplay() }
        composeRule.onNodeWithTag(DETAIL_ITEM_TAG).requestFocus()
        composeRule.onNodeWithTag(DETAIL_ITEM_TAG).assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.detailAddCount shouldBe 1
        host.listAddCount shouldBe 0
    }

    @Test
    fun `목록에 초점을 둔 채 다시 만들어진 뒤 상세를 바꿨다가 되돌리면 되돌아온 상세의 단축키 처리기가 초점을 받는다`() {
        host.backStack.add(ShortcutDetailKey)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { host.FocusNavDisplay() }
        composeRule.onNodeWithTag(LIST_ITEM_TAG).requestFocus()
        composeRule.onNodeWithTag(LIST_ITEM_TAG).assertIsFocused()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.runOnIdle { host.backStack.add(OtherShortcutDetailKey) }
        composeRule.waitForIdle()
        composeRule.runOnIdle { host.backStack.removeLastOrNull() }
        composeRule.waitForIdle()
        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.detailAddCount shouldBe 1
        host.listAddCount shouldBe 0
    }

    @Test
    fun `목록과 상세가 처음 함께 열리면 상세의 단축키 처리기만 초점을 받는다`() {
        host.backStack.add(ShortcutDetailKey)
        composeRule.setContent { host.FocusNavDisplay() }
        composeRule.waitForIdle()

        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.detailAddCount shouldBe 1
        host.listAddCount shouldBe 0
    }
}
