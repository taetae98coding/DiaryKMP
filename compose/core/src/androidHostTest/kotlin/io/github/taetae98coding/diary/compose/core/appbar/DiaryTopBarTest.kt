package io.github.taetae98coding.diary.compose.core.appbar

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.compose.icon.Delete
import io.github.taetae98coding.diary.compose.icon.DiaryIcons
import io.github.taetae98coding.diary.compose.icon.FilterList
import io.github.taetae98coding.diary.compose.icon.OpenInNew
import io.github.taetae98coding.diary.compose.icon.Undo
import io.github.taetae98coding.diary.compose.icon.Verified
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiaryTopBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `아이콘 버튼을 누르면 동작을 한 번 실행한다`() {
        val contentDescription = Arb.nonBlankString().next()
        var clickCount = 0
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        IconAction(
                            icon = DiaryIcons.Delete,
                            contentDescription = contentDescription,
                            onClick = { clickCount += 1 },
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(contentDescription).performClick()
        composeRule.waitForIdle()

        clickCount shouldBe 1
    }

    @Test
    fun `진행 중인 아이콘 버튼은 진행 표시로 바뀌어도 버튼 이름을 유지한다`() {
        val contentDescription = Arb.nonBlankString().next()
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        IconAction(
                            icon = DiaryIcons.Delete,
                            contentDescription = contentDescription,
                            onClick = {},
                            isInProgress = true,
                        )
                    },
                )
            }
        }

        composeRule
            .onNode(
                hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate) and hasAnyAncestor(hasContentDescription(contentDescription)),
                useUnmergedTree = true,
            ).assertExists()
    }

    @Test
    fun `비활성 아이콘 버튼은 누를 수 없다`() {
        val contentDescription = Arb.nonBlankString().next()
        var isEnabled by mutableStateOf(false)
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        IconAction(
                            icon = DiaryIcons.Undo,
                            contentDescription = contentDescription,
                            onClick = {},
                            isEnabled = isEnabled,
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(contentDescription).assertIsNotEnabled()

        composeRule.runOnIdle { isEnabled = true }

        composeRule.onNodeWithContentDescription(contentDescription).assertIsEnabled()
    }

    @Test
    fun `표시하지 않기로 한 아이콘 버튼은 사라진다`() {
        val contentDescription = Arb.nonBlankString().next()
        var isVisible by mutableStateOf(true)
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        IconAction(
                            icon = DiaryIcons.OpenInNew,
                            contentDescription = contentDescription,
                            onClick = {},
                            isVisible = isVisible,
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(contentDescription).assertExists()

        composeRule.runOnIdle { isVisible = false }

        composeRule.onNodeWithContentDescription(contentDescription).assertDoesNotExist()
    }

    @Test
    fun `켬끔 버튼은 켜짐 여부를 켬끔 상태로 알린다`() {
        val contentDescription = Arb.nonBlankString().next()
        var isChecked by mutableStateOf(false)
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        ToggleAction(
                            icon = DiaryIcons.Verified,
                            contentDescription = contentDescription,
                            isChecked = isChecked,
                            onClick = {},
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(contentDescription).assertIsOff()

        composeRule.runOnIdle { isChecked = true }

        composeRule.onNodeWithContentDescription(contentDescription).assertIsOn()
    }

    @Test
    fun `적용 상태 버튼은 적용되었을 때만 적용 상태 문구를 알린다`() {
        val contentDescription = Arb.nonBlankString().next()
        val appliedStateDescription = Arb.nonBlankString().next()
        var isApplied by mutableStateOf(false)
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        AppliedAction(
                            icon = DiaryIcons.FilterList,
                            contentDescription = contentDescription,
                            isApplied = isApplied,
                            appliedStateDescription = appliedStateDescription,
                            onClick = {},
                        )
                    },
                )
            }
        }

        composeRule
            .onNodeWithContentDescription(contentDescription)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        composeRule.runOnIdle { isApplied = true }

        composeRule.onNode(hasContentDescription(contentDescription) and hasStateDescription(appliedStateDescription)).assertExists()
    }

    @Test
    fun `글자 버튼은 보이는 글자와 함께 접근성 이름으로 알린다`() {
        val text = Arb.nonBlankString().next()
        val contentDescription = Arb.nonBlankString().next()
        var clickCount = 0
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        TextAction(
                            text = text,
                            contentDescription = contentDescription,
                            onClick = { clickCount += 1 },
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithText(text).assertExists()
        composeRule.onNodeWithContentDescription(contentDescription).performClick()
        composeRule.waitForIdle()

        clickCount shouldBe 1
    }

    @Test
    fun `더보기 메뉴 항목을 누르면 메뉴를 닫고 동작을 한 번 실행한다`() {
        val firstText = "첫 항목"
        val secondText = "둘째 항목"
        var clickCount = 0
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        MoreAction(
                            items =
                                listOf(
                                    DiaryTopBarMenuItem(icon = DiaryIcons.Undo, text = firstText, onClick = { clickCount += 1 }),
                                    DiaryTopBarMenuItem(icon = DiaryIcons.Delete, text = secondText, onClick = {}, isDestructive = true),
                                ),
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithText(firstText).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(MORE_BUTTON_DESCRIPTION).performClick()
        composeRule.onNodeWithText(secondText).assertExists()
        composeRule.onNodeWithText(firstText).performClick()
        composeRule.waitForIdle()

        clickCount shouldBe 1
        composeRule.onNodeWithText(firstText).assertDoesNotExist()
    }

    @Test
    fun `더보기 메뉴 항목이 처리 중이면 더보기 버튼이 진행 표시로 바뀌고 그 항목은 누를 수 없다`() {
        val text = "처리 중 항목"
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        MoreAction(
                            items = listOf(DiaryTopBarMenuItem(icon = DiaryIcons.Delete, text = text, onClick = {}, isInProgress = true)),
                        )
                    },
                )
            }
        }

        composeRule
            .onNode(
                hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate) and hasAnyAncestor(hasContentDescription(MORE_BUTTON_DESCRIPTION)),
                useUnmergedTree = true,
            ).assertExists()

        composeRule.onNodeWithContentDescription(MORE_BUTTON_DESCRIPTION).performClick()
        composeRule.onNodeWithText(text).assertIsNotEnabled()
    }

    @Test
    fun `비활성 더보기 메뉴 항목은 메뉴에 남고 누를 수 없다`() {
        val text = "비활성 항목"
        var clickCount = 0
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {},
                    actions = {
                        MoreAction(
                            items =
                                listOf(
                                    DiaryTopBarMenuItem(icon = DiaryIcons.Undo, text = text, onClick = { clickCount += 1 }, isEnabled = false),
                                ),
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(MORE_BUTTON_DESCRIPTION).performClick()
        composeRule.onNodeWithText(text).assertIsNotEnabled()
        composeRule.onNodeWithText(text).performClick()
        composeRule.waitForIdle()

        clickCount shouldBe 0
    }

    @Test
    fun `글자 제목은 보조 제목과 함께 표시한다`() {
        val title = Arb.nonBlankString().next()
        val subtitle = Arb.nonBlankString().next()
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(title = { Title(text = title, subtitle = subtitle, isMarquee = true) })
            }
        }

        composeRule.onNodeWithText(title).assertExists()
        composeRule.onNodeWithText(subtitle).assertExists()
    }

    @Test
    fun `누를 수 있는 제목은 펼침 여부에 맞는 화살표 이름을 알리고 누르면 동작을 실행한다`() {
        val title = Arb.nonBlankString().next()
        val expandContentDescription = Arb.nonBlankString().next()
        val collapseContentDescription = Arb.nonBlankString().next()
        var isExpanded by mutableStateOf(false)
        var clickCount = 0
        composeRule.setContent {
            DiaryTheme {
                DiaryTopBar(
                    title = {
                        TitleButton(
                            text = title,
                            isExpanded = isExpanded,
                            expandContentDescription = expandContentDescription,
                            collapseContentDescription = collapseContentDescription,
                            onClick = { clickCount += 1 },
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(expandContentDescription, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText(title, useUnmergedTree = true).performClick()
        composeRule.runOnIdle { isExpanded = true }

        composeRule.onNodeWithContentDescription(collapseContentDescription, useUnmergedTree = true).assertExists()
        clickCount shouldBe 1
    }

    @Test
    fun `검색 제목에 입력한 글자는 검색어 상태에 반영된다`() {
        val placeholder = Arb.nonBlankString().next()
        val query = Arb.nonBlankString().next()
        val state = TextFieldState()
        composeRule.setContent {
            DiaryTheme {
                val focusRequester = remember { FocusRequester() }

                DiaryTopBar(
                    title = {
                        SearchTitle(
                            state = state,
                            placeholder = placeholder,
                            focusRequester = focusRequester,
                        )
                    },
                )
            }
        }

        composeRule.onNode(hasSetTextAction()).performTextInput(query)
        composeRule.waitForIdle()

        state.text.toString() shouldBe query
    }

    private companion object {
        const val MORE_BUTTON_DESCRIPTION = "More options"
    }
}
