package io.github.taetae98coding.diary.feature.place.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProvider
import io.github.taetae98coding.diary.compose.place.toCoordinateBounds
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.domain.place.usecase.FetchSearchedPlaceUseCase
import io.github.taetae98coding.diary.feature.place.ui.boundsAround
import io.github.taetae98coding.diary.feature.place.ui.diaryMapCoordinateInFormPrecision
import io.github.taetae98coding.diary.feature.place.ui.reportCamera
import io.github.taetae98coding.diary.feature.place.ui.resetAndroidUiDispatcher
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// 화면 재생성은 화면 상태를 들고 있는 객체를 남기므로, 검색 결과를 가진 ViewModel은 재생성 전후에 같은 인스턴스를 쓴다.
@RunWith(RobolectricTestRunner::class)
class PlaceSearchRecreationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val restorationTester = StateRestorationTester(composeRule)

    private val requestList = mutableListOf<FetchSearchedPlaceUseCase.Parameter>()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-a5797d28-315e-419e-ac64-a0f9378692e4 네이버로 받은 결과는 화면이 재생성되어도 다시 검색하지 않는다`() {
        val query = randomText(prefix = QUERY_PREFIX)
        val placeName = randomText(prefix = PLACE_PREFIX)
        lateinit var state: PlaceSearchDialogState
        setRecreatableDialog(initialProvider = DiaryMapProvider.NAVER, placeName = placeName) { value -> state = value }

        composeRule.onNodeWithText(DEFAULT_QUERY_PLACEHOLDER).performTextInput(query)
        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS * 2)
        composeRule.onNodeWithText(placeName).assertExists()
        requestList.size shouldBe 1

        recreate()

        composeRule.onNodeWithText(query).assertExists()
        composeRule.onNodeWithText(placeName).assertExists()
        requestList.size shouldBe 1
    }

    @Test
    fun `TC-a5797d28-315e-419e-ac64-a0f9378692e4 Google에서 목록의 장소로 지도를 옮긴 뒤 화면이 재생성되어도 다시 검색하지 않는다`() {
        val query = randomText(prefix = QUERY_PREFIX)
        val placeName = randomText(prefix = PLACE_PREFIX)
        val userCenter = Arb.diaryMapCoordinateInFormPrecision().next()
        val shownCoordinate = Arb.diaryMapCoordinateInFormPrecision().next()
        lateinit var state: PlaceSearchDialogState
        setRecreatableDialog(initialProvider = DiaryMapProvider.GOOGLE, placeName = placeName) { value -> state = value }

        composeRule.runOnIdle { state.mapState.reportCamera(center = userCenter, bounds = boundsAround(center = userCenter, span = BOUNDS_SPAN)) }
        composeRule.onNodeWithText(DEFAULT_QUERY_PLACEHOLDER).performTextInput(query)
        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS * 2)
        composeRule.runOnIdle {
            state.showOnMap(shownCoordinate)
            state.mapState.reportCamera(center = shownCoordinate, bounds = boundsAround(center = shownCoordinate, span = BOUNDS_SPAN))
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS * 2)
        val requestCountBeforeRecreation = requestList.size

        recreate()

        composeRule.onNodeWithText(query).assertExists()
        composeRule.onNodeWithText(placeName).assertExists()
        requestList.size shouldBe requestCountBeforeRecreation
    }

    @Test
    fun `TC-2597ec81-d75c-4258-8866-aa1a00819277 Google로 검색하는 동안 재생성으로 보이는 영역이 바뀌면 다시 검색한다`() {
        val query = randomText(prefix = QUERY_PREFIX)
        val center = Arb.diaryMapCoordinateInFormPrecision().next()
        val recreatedCenter = Arb.diaryMapCoordinateInFormPrecision().next()
        val recreatedBounds = boundsAround(center = recreatedCenter, span = BOUNDS_SPAN)
        lateinit var state: PlaceSearchDialogState
        setRecreatableDialog(initialProvider = DiaryMapProvider.GOOGLE, placeName = randomText(prefix = PLACE_PREFIX)) { value -> state = value }

        composeRule.runOnIdle { state.mapState.reportCamera(center = center, bounds = boundsAround(center = center, span = BOUNDS_SPAN)) }
        composeRule.onNodeWithText(DEFAULT_QUERY_PLACEHOLDER).performTextInput(query)
        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS * 2)
        val requestCountBeforeRecreation = requestList.size

        recreate()
        // 다시 만들어진 화면의 지도는 바뀐 크기로 보이는 영역을 새로 알려 온다.
        composeRule.runOnIdle { state.mapState.reportCamera(center = recreatedCenter, bounds = recreatedBounds) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS * 2)

        requestList.size shouldBe requestCountBeforeRecreation + 1
        requestList.last().query shouldBe query
        requestList.last().bounds shouldBe recreatedBounds.toCoordinateBounds()
    }

    private fun recreate() {
        composeRule.mainClock.autoAdvance = true
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.mainClock.autoAdvance = false
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(SEARCH_DELAY_MILLIS * 2)
        composeRule.waitForIdle()
    }

    private fun setRecreatableDialog(
        initialProvider: DiaryMapProvider,
        placeName: String,
        onState: (PlaceSearchDialogState) -> Unit,
    ) {
        val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
        coEvery { fetchSearchedPlaceUseCase(any()) } answers {
            requestList += firstArg<FetchSearchedPlaceUseCase.Parameter>()
            Result.success(listOf(searchedPlace(name = placeName, address = randomText(prefix = ADDRESS_PREFIX))))
        }
        val viewModel = PlaceSearchViewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

        composeRule.mainClock.autoAdvance = false
        restorationTester.setContent {
            DiaryTheme {
                val state = rememberPlaceSearchDialogState(initialProvider = initialProvider)
                val uiState by viewModel.uiState.collectAsState()
                onState(state)

                PlaceSearchEffect(state = state, onSearch = viewModel::search, onClear = viewModel::clear)
                Column {
                    PlaceSearchResult(
                        state = state,
                        onSelect = {},
                        uiStateProvider = { uiState },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PlaceSearchQueryInput(
                        state = state,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    private companion object {
        private const val QUERY_PREFIX = "query"
        private const val PLACE_PREFIX = "place"
        private const val ADDRESS_PREFIX = "address"
        private const val BOUNDS_SPAN = 0.01
    }
}
