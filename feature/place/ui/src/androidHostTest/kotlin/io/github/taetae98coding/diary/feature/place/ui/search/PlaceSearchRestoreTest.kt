package io.github.taetae98coding.diary.feature.place.ui.search

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProvider
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaceSearchRestoreTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val restorationTester = StateRestorationTester(composeRule)

    @Test
    fun `TC-89e24b36-c412-43be-bd90-3960942f8d94 종료 뒤 복원하면 다시 나타난 검색어로 다시 검색을 요청한다`() {
        val query = randomText(prefix = QUERY_PREFIX)
        val searchList = setRestorablePlaceSearchEffect()

        composeRule.onNodeWithText(DEFAULT_QUERY_PLACEHOLDER).performTextInput(query)
        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS * 2)
        searchList.size shouldBe 1

        composeRule.mainClock.autoAdvance = true
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.mainClock.autoAdvance = false
        composeRule.waitForIdle()

        composeRule.onNodeWithText(query).assertExists()
        searchList.size shouldBe 1

        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS / 2)
        composeRule.waitForIdle()
        searchList.size shouldBe 1

        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS * 2)
        composeRule.waitForIdle()
        searchList.size shouldBe 2
        searchList.last().query shouldBe query
    }

    private fun setRestorablePlaceSearchEffect(): List<PlaceSearchRequest> {
        val searchList = mutableListOf<PlaceSearchRequest>()

        composeRule.mainClock.autoAdvance = false
        restorationTester.setContent {
            DiaryTheme {
                val state = rememberPlaceSearchDialogState(initialProvider = DiaryMapProvider.NAVER)

                PlaceSearchEffect(
                    state = state,
                    onSearch = { request -> searchList += request },
                    onClear = {},
                )
                PlaceSearchQueryInput(
                    state = state,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        return searchList
    }

    private companion object {
        private const val QUERY_PREFIX = "query"
    }
}
