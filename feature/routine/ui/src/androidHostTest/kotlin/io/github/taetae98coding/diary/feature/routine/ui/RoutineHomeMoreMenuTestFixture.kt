package io.github.taetae98coding.diary.feature.routine.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction

internal const val DEFAULT_MORE_BUTTON_DESCRIPTION = "More options"
internal const val KOREAN_MORE_BUTTON_DESCRIPTION = "더보기"

internal fun routineHomeMoreButton(): SemanticsMatcher = (hasContentDescription(DEFAULT_MORE_BUTTON_DESCRIPTION) or hasContentDescription(KOREAN_MORE_BUTTON_DESCRIPTION)) and hasClickAction()

internal fun ComposeTestRule.clickRoutineHomeMoreMenuItem(name: String) {
    val item = routineHomeMoreMenuItem() and hasText(name)
    if (onAllNodes(item).fetchSemanticsNodes().isEmpty()) {
        onNode(routineHomeMoreButton()).performClick()
        waitForIdle()
    }
    onNode(item).performClick()
    waitForIdle()
}

// 메뉴를 열어 항목 이름을 모은 뒤 다시 닫아, 이어지는 조작이 열린 메뉴에 가리지 않게 한다.
internal fun ComposeTestRule.routineHomeMoreMenuItemNameList(): List<String> {
    onNode(routineHomeMoreButton()).performClick()
    waitForIdle()
    val nameList =
        onAllNodes(routineHomeMoreMenuItem())
            .fetchSemanticsNodes()
            .map { node ->
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    .orEmpty()
                    .joinToString { text -> text.text }
            }
    onNode(routineHomeMoreButton()).performSemanticsAction(SemanticsActions.Collapse)
    waitForIdle()
    return nameList
}

private fun routineHomeMoreMenuItem(): SemanticsMatcher = hasClickAction() and hasAnyAncestor(isPopup())
