package io.github.taetae98coding.diary.compose.core.pulltorefresh

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class DiaryPullToRefreshBoxTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-53783ffd-5370-4a38-96b9-ea65406c86e0 진행 표시가 보이는 동안 당겨도 새로고침을 요청하지 않는다`() {
        var refreshCount = 0
        composeRule.setContent {
            DiaryTheme {
                DiaryPullToRefreshBox(
                    onRefresh = { refreshCount++ },
                    modifier = Modifier.fillMaxSize(),
                    isRefreshingProvider = { true },
                ) {
                    PullToRefreshGestureBox(modifier = Modifier.fillMaxSize())
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(PULL_TO_REFRESH_TEST_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        refreshCount shouldBe 0
        composeRule.onNodeWithContentDescription(REFRESHING_CONTENT_DESCRIPTION).assertIsDisplayed()
    }

    @Test
    fun `진행 표시가 없으면 당겼다가 놓을 때 새로고침을 한 번 요청한다`() {
        var refreshCount = 0
        composeRule.setContent {
            DiaryTheme {
                DiaryPullToRefreshBox(
                    onRefresh = { refreshCount++ },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    PullToRefreshGestureBox(modifier = Modifier.fillMaxSize())
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(PULL_TO_REFRESH_TEST_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        refreshCount shouldBe 1
    }

    private companion object {
        const val REFRESHING_CONTENT_DESCRIPTION = "Refreshing"
    }
}
