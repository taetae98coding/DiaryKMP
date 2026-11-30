package io.github.taetae98coding.diary.feature.place.ui.detail

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.map.MapProvider
import io.github.taetae98coding.diary.feature.place.ui.onMoreMenuItem
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaceDetailTopBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-20cd9320-9756-4480-8f8d-2cbe24bfaf4e 지도가 표시되면 상단 바에서 장소 검색을 제공한다`() {
        composeRule.setContent {
            DiaryTheme {
                PlaceDetailTopBar(
                    onEvent = {},
                    uiStateProvider = { content().copy(defaultProvider = MapProvider.NAVER) },
                )
            }
        }

        composeRule.onMoreMenuItem(DEFAULT_SEARCH_MENU_ITEM_TEXT).assert(hasClickAction())
    }

    @Test
    fun `TC-d754884d-a7f4-414b-b145-940491fcdad9 지도가 표시되지 않으면 검색을 제공하지 않는다`() {
        composeRule.setPlaceDetailScreen(viewModel = screenTestViewModel())

        composeRule.waitForIdle()

        composeRule.onMoreMenuItem(DEFAULT_DELETE_MENU_ITEM_TEXT).assert(hasClickAction())
        composeRule
            .onAllNodes(hasText(DEFAULT_SEARCH_MENU_ITEM_TEXT))
            .fetchSemanticsNodes()
            .size shouldBe 0
    }
}
