package io.github.taetae98coding.diary.compose.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProviderTestFixture.DEFAULT_GOOGLE_LABEL
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProviderTestFixture.DEFAULT_NAVER_LABEL
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProviderTestFixture.DEFAULT_PROVIDER_CONTENT_DESCRIPTION
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProviderTestFixture.LAYOUT_TEST_TAG
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProviderTestFixture.MAP_TEST_TAG
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.absoluteValue

@RunWith(RobolectricTestRunner::class)
class DiaryMapOverlayLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-fe283bf5-5baf-4313-83d8-bd22352e4ab4 지도 위 전환 컨트롤로 제공자를 선택한다`() {
        setDiaryMapOverlayLayout()

        composeRule.onNodeWithText(DEFAULT_GOOGLE_LABEL).performClick()

        composeRule.onNodeWithText(DEFAULT_GOOGLE_LABEL).assertIsSelected()
        composeRule.onNodeWithText(DEFAULT_NAVER_LABEL).assertIsNotSelected()
    }

    @Test
    fun `TC-efd37f6d-3995-4458-a194-024402f8162c 지도가 영역을 채우고 전환 컨트롤이 위쪽 가운데에 겹친다`() {
        setDiaryMapOverlayLayout()

        val layoutBounds = composeRule.onNodeWithTag(LAYOUT_TEST_TAG).getUnclippedBoundsInRoot()
        val mapBounds = composeRule.onNodeWithTag(MAP_TEST_TAG).getUnclippedBoundsInRoot()
        val selectorBounds = composeRule.onNodeWithContentDescription(DEFAULT_PROVIDER_CONTENT_DESCRIPTION).getUnclippedBoundsInRoot()

        mapBounds.left shouldBe layoutBounds.left
        mapBounds.top shouldBe layoutBounds.top
        mapBounds.right shouldBe layoutBounds.right
        mapBounds.bottom shouldBe layoutBounds.bottom

        selectorBounds.top shouldBeGreaterThan mapBounds.top
        selectorBounds.bottom shouldBeLessThan (mapBounds.top + mapBounds.bottom) / 2
        selectorBounds.left shouldBeGreaterThan mapBounds.left
        selectorBounds.right shouldBeLessThan mapBounds.right
        ((selectorBounds.left + selectorBounds.right) / 2 - (mapBounds.left + mapBounds.right) / 2).value.absoluteValue shouldBeLessThan 1F
    }

    private fun setDiaryMapOverlayLayout() {
        composeRule.setContent {
            DiaryTheme {
                DiaryMapOverlayLayout(
                    state = rememberDiaryMapState(),
                    modifier =
                        Modifier
                            .requiredSize(width = COMPONENT_WIDTH, height = COMPONENT_HEIGHT)
                            .testTag(LAYOUT_TEST_TAG),
                    map = { Box(modifier = Modifier.fillMaxSize().testTag(MAP_TEST_TAG)) },
                )
            }
        }
    }

    private companion object {
        val COMPONENT_WIDTH = 300.dp
        val COMPONENT_HEIGHT = 400.dp
    }
}
