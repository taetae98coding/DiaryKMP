package io.github.taetae98coding.diary.feature.place.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick

internal const val DEFAULT_MORE_BUTTON_DESCRIPTION = "More options"

internal fun ComposeTestRule.onMoreButton(): SemanticsNodeInteraction = onNode(hasContentDescription(DEFAULT_MORE_BUTTON_DESCRIPTION) and hasClickAction())

internal fun ComposeTestRule.onMoreMenuItem(text: String): SemanticsNodeInteraction {
    onMoreButton().performClick()
    waitForIdle()
    return onNode(hasText(text) and hasClickAction())
}
