package io.github.taetae98coding.diary.feature.tag.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import io.github.taetae98coding.diary.compose.testing.performAddShortcut
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_DETAIL_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_PLACE_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_WEB_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.selectTagDetailTab
import io.kotest.matchers.shouldBe
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TagHomeDetailShortcutTest {
    @get:Rule
    val composeRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

    private val host by lazy { TagHomeDetailShortcutHost(composeRule = composeRule) }

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-519a46e3-4587-4da1-9190-7f193d0253a6 상세에 초점이 있으면 Cmd A는 고른 탭의 추가만 실행한다`() {
        host.setTagHomeWithDetail()

        listOf(
            DEFAULT_MEMO_TAB_DESCRIPTION to { host.memoAddCount },
            DEFAULT_WEB_TAB_DESCRIPTION to { host.webAddCount },
            DEFAULT_PLACE_TAB_DESCRIPTION to { host.placeAddCount },
        ).forEach { (tabDescription, addCount) ->
            // 상세 영역에 초점을 두도록 키보드로 탭에 초점을 두고 고른다.
            val tab = composeRule.onNodeWithContentDescription(tabDescription)
            tab.performScrollTo().requestFocus()
            tab.performKeyInput { pressKey(Key.Enter) }
            composeRule.waitForIdle()
            tab.assertIsSelected()
            tab.assertIsFocused()
            val before = addCount()

            composeRule.onRoot().performAddShortcut()
            composeRule.waitForIdle()

            addCount() shouldBe before + 1
            host.tagAddCount shouldBe 0
        }
    }

    @Test
    fun `목록과 함께 표시한 TagDetail이 목록의 추가 단축키보다 늦게 나타나도 메모 탭을 고르면 Cmd A는 메모 추가를 실행한다`() {
        val isDetailVisible = mutableStateOf(false)
        host.setTagHomeWithDetail(isDetailVisible = isDetailVisible)

        isDetailVisible.value = true
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.memoAddCount shouldBe 1
        host.tagAddCount shouldBe 0
    }

    @Test
    fun `목록의 추가 단축키가 TagDetail보다 늦게 켜진 뒤 메모 탭을 고르면 Cmd A는 메모 추가만 실행한다`() {
        val isListAddVisible = mutableStateOf(false)
        host.setTagHomeWithDetail(isListAddVisible = isListAddVisible)
        isListAddVisible.value = true
        composeRule.waitForIdle()

        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.memoAddCount shouldBe 1
        host.tagAddCount shouldBe 0
    }

    @Test
    fun `목록과 함께 표시한 TagDetail에서 태그 디테일 탭으로 돌아오면 Cmd A로 그 탭의 추가를 실행하지 않는다`() {
        host.setTagHomeWithDetail()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.selectTagDetailTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onRoot().performAddShortcut()
        composeRule.waitForIdle()

        host.memoAddCount shouldBe 0
        host.webAddCount shouldBe 0
        host.placeAddCount shouldBe 0
    }
}
