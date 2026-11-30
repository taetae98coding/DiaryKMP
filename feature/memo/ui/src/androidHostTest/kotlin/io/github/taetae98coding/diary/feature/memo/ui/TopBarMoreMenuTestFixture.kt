package io.github.taetae98coding.diary.feature.memo.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick

internal const val DEFAULT_MORE_BUTTON_DESCRIPTION = "More options"
internal const val KOREAN_MORE_BUTTON_DESCRIPTION = "더보기"

internal fun ComposeTestRule.onMoreButton(description: String = DEFAULT_MORE_BUTTON_DESCRIPTION): SemanticsNodeInteraction = onNode(hasContentDescription(description) and hasClickAction())

internal fun ComposeTestRule.onMoreMenuItem(
    text: String,
    moreButtonDescription: String = DEFAULT_MORE_BUTTON_DESCRIPTION,
): SemanticsNodeInteraction {
    onMoreButton(description = moreButtonDescription).performClick()
    waitForIdle()
    return onNode(hasText(text) and hasClickAction())
}
