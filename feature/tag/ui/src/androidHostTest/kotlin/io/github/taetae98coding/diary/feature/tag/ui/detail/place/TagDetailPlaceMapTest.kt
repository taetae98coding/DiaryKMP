package io.github.taetae98coding.diary.feature.tag.ui.detail.place

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.taetae98coding.diary.compose.place.PLACE_CARD_TEST_TAG
import io.github.taetae98coding.diary.compose.place.toDiaryMapProvider
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.model.map.MapProvider
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.testing.place.coordinateInFormPrecision
import io.github.taetae98coding.diary.feature.tag.ui.TEST_DIARY_MAP_TAG
import io.github.taetae98coding.diary.feature.tag.ui.TestDiaryMap
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_PLACE_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.TAG_TITLE
import io.github.taetae98coding.diary.feature.tag.ui.detail.placeListUiStateFlow
import io.github.taetae98coding.diary.feature.tag.ui.detail.placeMapUiStateFlow
import io.github.taetae98coding.diary.feature.tag.ui.detail.screenTestViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.selectTagDetailTab
import io.github.taetae98coding.diary.feature.tag.ui.detail.setTagDetailScreen
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetail
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetailUiState
import io.github.taetae98coding.diary.feature.tag.ui.tagEntityPagingData
import io.github.taetae98coding.diary.feature.tag.ui.tagPlace
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.next
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class TagDetailPlaceMapTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-0a29bfa1-b291-448e-bdf8-ce3d44367bfd 보기 모드를 바꾸면 기본 지도 제공자의 지도가 장소 목록과 함께 표시된다`() {
        val map = TestDiaryMap()
        val place = tagPlace(title = PLACE_TITLE)
        val defaultProvider = Arb.enum<MapProvider>().next()
        setScreenOnPlaceTab(map = map, placeList = listOf(place), defaultProvider = defaultProvider)
        composeRule.onNodeWithTag(TEST_DIARY_MAP_TAG).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(DEFAULT_SHOW_MAP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TEST_DIARY_MAP_TAG).assertIsDisplayed()
        composeRule.onNode(hasTestTag(PLACE_CARD_TEST_TAG) and hasText(PLACE_TITLE)).assertIsDisplayed()
        map.firstScope().state.provider shouldBe defaultProvider.toDiaryMapProvider()
    }

    @Test
    fun `TC-02d14147-dc98-4705-8fb9-40bd472bf350 지도 핀을 누르면 그 장소의 상세 이동을 한 번 요청하고 지도 위치와 제공자는 그대로다`() {
        val map = TestDiaryMap()
        val selected = tagPlace(title = PLACE_TITLE)
        val other = tagPlace(title = OTHER_PLACE_TITLE)
        val detailRequests = mutableListOf<Uuid>()
        setScreenOnPlaceTab(map = map, placeList = listOf(selected, other), navigateToPlaceDetail = detailRequests::add)
        composeRule.onNodeWithContentDescription(DEFAULT_SHOW_MAP_DESCRIPTION).performClick()
        awaitPins(map = map, placeList = listOf(selected, other))
        val state = map.firstScope().state
        val provider = state.provider
        val coordinate = state.coordinate

        composeRule.runOnIdle { checkNotNull(map.firstScope().onPinClick).invoke(selected.id) }
        composeRule.waitForIdle()

        detailRequests shouldBe listOf(selected.id)
        map.firstScope().state.provider shouldBe provider
        map.firstScope().state.coordinate shouldBe coordinate
    }

    private fun setScreenOnPlaceTab(
        map: TestDiaryMap,
        placeList: List<Place>,
        defaultProvider: MapProvider = Arb.enum<MapProvider>().next(),
        navigateToPlaceDetail: (Uuid) -> Unit = {},
    ) {
        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
            placePagingData = tagEntityPagingData(itemList = placeList),
            navigateToPlaceDetail = navigateToPlaceDetail,
            mapContentOverride = map,
        )
        composeRule.runOnIdle {
            placeMapUiStateFlow.value = TagDetailPlaceUiState.Content(defaultProvider = defaultProvider, initialCoordinate = Arb.coordinateInFormPrecision().next())
            placeListUiStateFlow.value = TagDetailPlaceListUiState(isLoaded = true, placeList = placeList)
        }
        composeRule.selectTagDetailTab(DEFAULT_PLACE_TAB_DESCRIPTION)
    }

    private fun awaitPins(
        map: TestDiaryMap,
        placeList: List<Place>,
    ) {
        val expected = placeList.map { place -> place.id }

        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            map.isShown &&
                map
                    .firstScope()
                    .state.pins
                    .map { pin -> pin.id }
                    .toSet() == expected.toSet()
        }
        map
            .firstScope()
            .state.pins
            .map { pin -> pin.id } shouldContainExactlyInAnyOrder expected
    }

    private companion object {
        const val PLACE_TITLE = "TagDetailMapPlace"
        const val OTHER_PLACE_TITLE = "TagDetailMapOtherPlace"
        const val TIMEOUT_MILLIS = 5_000L
    }
}
