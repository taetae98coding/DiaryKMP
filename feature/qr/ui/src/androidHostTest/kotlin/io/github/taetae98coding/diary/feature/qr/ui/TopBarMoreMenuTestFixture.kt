package io.github.taetae98coding.diary.feature.qr.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick

internal const val DEFAULT_MORE_BUTTON_DESCRIPTION = "More options"
internal const val KOREAN_MORE_BUTTON_DESCRIPTION = "더보기"

internal fun moreButton(): SemanticsMatcher = (hasContentDescription(DEFAULT_MORE_BUTTON_DESCRIPTION) or hasContentDescription(KOREAN_MORE_BUTTON_DESCRIPTION)) and hasClickAction()

internal fun ComposeTestRule.onMoreButton(): SemanticsNodeInteraction = onNode(moreButton())

// 메뉴 밖을 누르는 입력은 테스트에서 팝업에 닿지 않으므로, 이미 열려 있으면 다시 누르지 않고 열린 메뉴를 그대로 쓴다.
internal fun ComposeTestRule.openMoreMenu() {
    openMoreMenuUnless(matcher = moreMenuItem())
}

internal fun ComposeTestRule.onMoreMenuItem(text: String): SemanticsNodeInteraction {
    val item = moreMenuItem() and hasText(text)
    openMoreMenuUnless(matcher = item)
    return onNode(item)
}

internal fun ComposeTestRule.moreMenuItemNameList(): List<String> {
    openMoreMenu()
    return onAllNodes(moreMenuItem())
        .fetchSemanticsNodes()
        .map { node ->
            node.config
                .getOrNull(SemanticsProperties.Text)
                .orEmpty()
                .joinToString { text -> text.text }
        }
}

private fun moreMenuItem(): SemanticsMatcher = hasClickAction() and hasAnyAncestor(isPopup())

private fun ComposeTestRule.openMoreMenuUnless(matcher: SemanticsMatcher) {
    if (onAllNodes(matcher).fetchSemanticsNodes().isEmpty()) {
        onMoreButton().performClick()
        waitForIdle()
    }
}
