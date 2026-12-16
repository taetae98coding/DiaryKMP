package io.github.taetae98coding.diary.feature.tag.ui

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import io.github.taetae98coding.diary.compose.testing.performAddShortcut
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.selectTagDetailTab
import io.kotest.matchers.shouldBe
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class TagHomeDetailFocusShortcutTest {
    @get:Rule
    val composeRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

    private val host by lazy { TagHomeDetailShortcutHost(composeRule = composeRule) }

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-8b72b467-8eb8-4569-91e0-a023724c1c8f 목록에 초점이 있으면 Cmd A는 태그 추가만 실행한다`() {
        host.setTagHomeWithDetail()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onAllNodesWithContentDescription(DEFAULT_TAG_ADD_DESCRIPTION).onFirst().requestFocus()
        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        host.tagAddCount shouldBe 1
        host.memoAddCount shouldBe 0
    }

    @Test
    fun `TC-d46bb6fb-98d5-46af-9083-9b785d60e514 키보드로 탭을 바꿔도 초점이 고른 탭에 남는다`() {
        host.setTagHomeWithDetail()
        val memoTab = composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION)

        memoTab.performScrollTo().requestFocus()
        memoTab.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()

        memoTab.assertIsSelected()
        memoTab.assertIsFocused()
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp")
    fun `TC-8079cc17-eb17-471e-8e63-6f48b0dc4352 목록으로 초점을 옮긴 뒤 화면이 다시 만들어지면 Cmd A는 태그 추가만 실행한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        host.setTagHomeWithDetailInListDetailScene(restorationTester = restorationTester)
        selectMemoTabWithKeyboard()
        composeRule.onAllNodesWithContentDescription(DEFAULT_TAG_ADD_DESCRIPTION).onFirst().requestFocus()
        composeRule.onAllNodesWithContentDescription(DEFAULT_TAG_ADD_DESCRIPTION).onFirst().assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        host.tagAddCount shouldBe 1
        host.memoAddCount shouldBe 0
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp")
    fun `TC-815f1d46-1175-4096-a7d8-50c36ed0c9a7 상세에 초점을 둔 채 화면이 다시 만들어지면 Cmd A는 메모 추가만 실행한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        host.setTagHomeWithDetailInListDetailScene(restorationTester = restorationTester)
        selectMemoTabWithKeyboard()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        host.memoAddCount shouldBe 1
        host.tagAddCount shouldBe 0
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp")
    fun `TC-00d583ab-28ce-49bb-8dd0-cefad9049ed0 목록에 초점을 둔 채 다른 화면에 다녀오면 Cmd A는 태그 추가만 실행한다`() {
        host.setTagHomeWithDetailInListDetailScene()
        selectMemoTabWithKeyboard()
        composeRule.onAllNodesWithContentDescription(DEFAULT_TAG_ADD_DESCRIPTION).onFirst().requestFocus()
        composeRule.onAllNodesWithContentDescription(DEFAULT_TAG_ADD_DESCRIPTION).onFirst().assertIsFocused()

        host.openOtherScreen()
        host.navigateBack()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        host.tagAddCount shouldBe 1
        host.memoAddCount shouldBe 0
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp")
    fun `TC-3891412f-c7aa-4744-bfa4-b4a3ac6b759b 다시 만들어진 뒤 연 다른 태그 상세를 닫으면 Cmd A는 다시 놓인 상세의 메모 추가만 실행한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        host.setTagHomeWithDetailInListDetailScene(restorationTester = restorationTester)
        selectMemoTabWithKeyboard()
        composeRule.onAllNodesWithContentDescription(DEFAULT_TAG_ADD_DESCRIPTION).onFirst().requestFocus()
        composeRule.onAllNodesWithContentDescription(DEFAULT_TAG_ADD_DESCRIPTION).onFirst().assertIsFocused()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        host.openOtherTagDetail()
        host.navigateBack()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        host.memoAddCount shouldBe 1
        host.tagAddCount shouldBe 0
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp")
    fun `TC-d5d5a3ac-d0a9-4b3e-aaf2-eb6c163b6a14 목록과 상세가 처음 함께 열리면 Cmd A는 메모 추가만 실행한다`() {
        host.setTagHomeWithDetailInListDetailScene()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onAllNodes(isRoot()).onFirst().performAddShortcut()
        composeRule.waitForIdle()

        host.memoAddCount shouldBe 1
        host.tagAddCount shouldBe 0
    }

    private fun selectMemoTabWithKeyboard() {
        val memoTab = composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION)
        memoTab.performScrollTo().requestFocus()
        memoTab.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
    }

    private companion object {
        const val DEFAULT_TAG_ADD_DESCRIPTION = "Add tag"
    }
}
