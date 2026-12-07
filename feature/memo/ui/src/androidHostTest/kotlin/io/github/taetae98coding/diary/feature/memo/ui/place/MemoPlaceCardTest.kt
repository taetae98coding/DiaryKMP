package io.github.taetae98coding.diary.feature.memo.ui.place

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.taetae98coding.diary.core.model.map.MapProvider
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MemoPlaceCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 환경에서 장소 카드의 문구를 표시한다`() {
        val place = testPlace(title = HOME_PLACE_TITLE)
        composeRule.setMemoPlaceCard(uiStateProvider = { placeCardUiState(selectedPlaceList = listOf(place)) })

        composeRule.onNodeWithContentDescription(KOREAN_MAP_DESCRIPTION).assertExists()
        composeRule.onNodeWithText(HOME_PLACE_TITLE).assert(hasClickLabel(KOREAN_SHOW_ON_MAP_ACTION))
        composeRule.onNodeWithText(KOREAN_PLACE_SELECT_LABEL).assert(hasClickLabel(KOREAN_PLACE_SELECT_LABEL))
    }

    @Test
    fun `기본 환경에서 장소 카드의 문구를 표시한다`() {
        val place = testPlace(title = HOME_PLACE_TITLE)
        composeRule.setMemoPlaceCard(uiStateProvider = { placeCardUiState(selectedPlaceList = listOf(place)) })

        composeRule.onNodeWithContentDescription(DEFAULT_MAP_DESCRIPTION).assertExists()
        composeRule.onNodeWithText(HOME_PLACE_TITLE).assert(hasClickLabel(DEFAULT_SHOW_ON_MAP_ACTION))
        composeRule.onNodeWithText(DEFAULT_PLACE_SELECT_LABEL).assert(hasClickLabel(DEFAULT_PLACE_SELECT_LABEL))
    }

    @Test
    fun `TC-a2329351-5d96-4a5d-b6c2-465d26366250 기본 지도를 확인하지 못하면 지도를 표시하지 않고 카드와 장소 목록은 유지한다`() {
        val place = testPlace(title = HOME_PLACE_TITLE)

        composeRule.setMemoPlaceCard(uiStateProvider = { placeCardUiState(selectedPlaceList = listOf(place)) })

        // 지도가 표시되면 지도 위에 제공자 전환 컨트롤이 함께 나타난다.
        composeRule.onNodeWithText(NAVER_PROVIDER_NAME).assertDoesNotExist()
        composeRule.onNodeWithText(GOOGLE_PROVIDER_NAME).assertDoesNotExist()
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_MAP_DESCRIPTION).assertExists()
        composeRule.onNodeWithText(HOME_PLACE_TITLE).assertExists()
    }

    @Test
    fun `TC-40088a6c-af25-478e-a361-f4d4f1091e59 연결된 장소가 제목으로 모두 표시된다`() {
        var uiState by mutableStateOf(MemoPlaceCardUiState())
        composeRule.setMemoPlaceCard(uiStateProvider = { uiState })

        listOf(
            listOf(testPlace(title = HOME_PLACE_TITLE)),
            listOf(testPlace(title = HOME_PLACE_TITLE), testPlace(title = OFFICE_PLACE_TITLE)),
        ).forEach { placeList ->
            uiState = placeCardUiState(selectedPlaceList = placeList)

            placeList.forEach { place ->
                composeRule.onNodeWithText(place.detail.title).assertExists()
            }
        }
    }

    @Test
    fun `TC-c7757569-a5c6-4c3b-9870-3c3fbdafec46 선택한 장소의 제목이 바뀌면 카드의 장소 목록에 반영된다`() {
        val place = testPlace(title = HOME_PLACE_TITLE)
        var uiState by mutableStateOf(placeCardUiState(selectedPlaceList = listOf(place)))
        composeRule.setMemoPlaceCard(uiStateProvider = { uiState })
        composeRule.onNodeWithText(HOME_PLACE_TITLE).assertExists()

        uiState = placeCardUiState(selectedPlaceList = listOf(place.copy(detail = place.detail.copy(title = OFFICE_PLACE_TITLE))))
        composeRule.waitForIdle()

        composeRule.onNodeWithText(HOME_PLACE_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(OFFICE_PLACE_TITLE).assertExists()
    }

    @Test
    fun `TC-16def837-7242-4e9f-ac6e-b05b1748d3a7 지도가 표시되지 않는 동안 장소를 선택해도 지도 이동이 일어나지 않는다`() {
        val place = testPlace(title = HOME_PLACE_TITLE)

        composeRule.setMemoPlaceCard(uiStateProvider = { placeCardUiState(selectedPlaceList = listOf(place)) })
        composeRule.onNodeWithText(HOME_PLACE_TITLE).performClick()

        composeRule.onNodeWithText(NAVER_PROVIDER_NAME).assertDoesNotExist()
        composeRule.onNodeWithText(GOOGLE_PROVIDER_NAME).assertDoesNotExist()
        composeRule.onNodeWithText(HOME_PLACE_TITLE).assertExists()
    }

    @Test
    fun `TC-900c168f-4d21-46d2-bc65-fe3e44cd6992 목록의 장소를 눌러도 장소 상세로 이동하지 않고 선택이 바뀌지 않는다`() {
        val placeList = listOf(testPlace(title = HOME_PLACE_TITLE), testPlace(title = OFFICE_PLACE_TITLE))
        var placeClickCount = 0
        var addClickCount = 0

        composeRule.setMemoPlaceCard(
            uiStateProvider = { placeCardUiState(selectedPlaceList = placeList) },
            onPlaceClick = { placeClickCount += 1 },
            onAddClick = { addClickCount += 1 },
        )
        composeRule.onNodeWithText(HOME_PLACE_TITLE).performClick()

        placeClickCount shouldBe 0
        addClickCount shouldBe 0
        composeRule.onNodeWithText(HOME_PLACE_TITLE).assertExists()
        composeRule.onNodeWithText(OFFICE_PLACE_TITLE).assertExists()
    }

    @Test
    fun `TC-56f0908d-0893-494f-acc6-f6309ffb8bb9 노출하는 장소가 없거나 여러 개여도 장소 추가 항목이 표시된다`() {
        var uiState by mutableStateOf(placeCardUiState())
        composeRule.setMemoPlaceCard(uiStateProvider = { uiState })

        listOf(
            emptyList(),
            listOf(testPlace(title = HOME_PLACE_TITLE), testPlace(title = OFFICE_PLACE_TITLE)),
        ).forEach { placeList ->
            uiState = placeCardUiState(selectedPlaceList = placeList)

            composeRule.onNodeWithText(DEFAULT_PLACE_SELECT_LABEL).assertExists()
        }
    }

    /**
     * 노출하는 장소 확인이 끝나면 지도가 표시되는 나머지 절반은 지도 표시 요소를 대신하는 테스트 지도가 필요해
     * [MemoPlaceCardMapTest]가 확인한다. (실제 지도 SDK 뷰는 Robolectric에서 생성할 수 없다)
     */
    @Test
    fun `TC-a7e0269c-f3f0-49d9-b62d-af38505b8a0c 기본 지도가 확인되어도 노출하는 장소를 확인하기 전에는 지도를 표시하지 않는다`() {
        val uiState =
            MemoPlaceCardUiState(
                mapUiState =
                    MemoPlaceMapUiState.Content(
                        provider = MapProvider.NAVER,
                        isCurrentLocationFetched = true,
                        currentCoordinate = null,
                    ),
                placeUiState = MemoPlaceInputUiState(),
            )
        composeRule.setMemoPlaceCard(uiStateProvider = { uiState })

        // 지도가 표시되면 지도 위에 제공자 전환 컨트롤이 함께 나타난다.
        composeRule.onNodeWithText(NAVER_PROVIDER_NAME).assertDoesNotExist()
        composeRule.onNodeWithText(GOOGLE_PROVIDER_NAME).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_MAP_DESCRIPTION).assertExists()
    }

    @Test
    fun `장소가 생겨 칩이 칩 영역 안에 들어가면 장소 카드의 높이가 바뀌지 않는다`() {
        var uiState by mutableStateOf(placeCardUiState())
        composeRule.setMemoPlaceCard(uiStateProvider = { uiState })
        val emptyHeight = composeRule.memoPlaceCardHeight()

        val place = testPlace(title = HOME_PLACE_TITLE)
        uiState = placeCardUiState(selectedPlaceList = listOf(place))

        composeRule.onNodeWithText(HOME_PLACE_TITLE).assertExists()
        composeRule.memoPlaceCardHeight() shouldBe emptyHeight
    }

    @Test
    fun `장소 칩이 칩 영역보다 많으면 장소 카드가 그만큼 높아진다`() {
        var uiState by mutableStateOf(placeCardUiState())
        composeRule.setMemoPlaceCard(uiStateProvider = { uiState })
        val emptyHeight = composeRule.memoPlaceCardHeight()
        val placeList = scrollTestPlaceList()

        uiState = placeCardUiState(selectedPlaceList = placeList)

        composeRule.onNodeWithText(placeList.last().detail.title).assertExists()
        composeRule.memoPlaceCardHeight() shouldBeGreaterThan emptyHeight
    }

    @Test
    fun `카드 높이가 정해지지 않으면 칩이 많아도 칩 영역은 세로 스크롤을 가져가지 않는다`() {
        val placeList = scrollTestPlaceList()

        composeRule.setMemoPlaceCard(uiStateProvider = { placeCardUiState(selectedPlaceList = placeList) })

        composeRule.onNode(hasScrollAction()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `높이를 지정받은 장소 카드는 칩이 많아도 카드 높이를 지키고 칩 영역 안에서 스크롤한다`() {
        val placeList = scrollTestPlaceList()
        composeRule.setFillHeightMemoPlaceCard(height = FILL_HEIGHT_CARD_HEIGHT) { placeCardUiState(selectedPlaceList = placeList) }
        val lastPlaceTitle = placeList.last().detail.title

        composeRule.memoPlaceCardHeight() shouldBe FILL_HEIGHT_CARD_HEIGHT
        composeRule.onNodeWithText(lastPlaceTitle).assertIsNotDisplayed()
        composeRule.onNodeWithText(lastPlaceTitle).performScrollTo()

        composeRule.onNodeWithText(lastPlaceTitle).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `높이를 지정받은 장소 카드는 칩이 한 줄이면 줄을 떠 있는 버튼이 덮는 높이보다 위에 둔다`() {
        composeRule.setFillHeightMemoPlaceCard(height = FILL_HEIGHT_CARD_HEIGHT) { placeCardUiState() }

        chipBottom(text = DEFAULT_PLACE_SELECT_LABEL) shouldBeLessThanOrEqualTo FLOATING_BUTTON_TOP
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `높이를 지정받은 장소 카드는 칩이 한 줄이면 줄을 떠 있는 버튼 여백을 뺀 자리의 세로 가운데에 둔다`() {
        composeRule.setFillHeightMemoPlaceCard(height = FILL_HEIGHT_CARD_HEIGHT) { placeCardUiState() }

        val topSpace = chipTop(text = DEFAULT_PLACE_SELECT_LABEL) - (CHIP_AREA_TOP + SCREEN_VERTICAL_PADDING)
        val bottomSpace = FILL_HEIGHT_CARD_HEIGHT - FLOATING_BUTTON_CLEARANCE - chipBottom(text = DEFAULT_PLACE_SELECT_LABEL)

        topSpace shouldBe bottomSpace
        topSpace shouldBeGreaterThan 0.dp
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `높이를 지정받은 장소 카드는 칩이 두 줄이면 끝까지 스크롤했을 때 마지막 줄을 떠 있는 버튼보다 항목 간격만큼 위에 둔다`() {
        val placeList = List(size = TWO_LINE_PLACE_COUNT) { index -> testPlace(title = "$TWO_LINE_PLACE_TITLE_PREFIX$index") }
        composeRule.setFillHeightMemoPlaceCard(height = FILL_HEIGHT_CARD_HEIGHT) { placeCardUiState(selectedPlaceList = placeList) }
        val firstPlaceTitle = placeList.first().detail.title

        chipTop(text = firstPlaceTitle) shouldBe CHIP_AREA_TOP + SCREEN_VERTICAL_PADDING
        chipBottom(text = DEFAULT_PLACE_SELECT_LABEL) - chipTop(text = firstPlaceTitle) shouldBe CHIP_HEIGHT * 2 + ITEM_SPACING

        scrollChipAreaToEnd()

        chipBottom(text = DEFAULT_PLACE_SELECT_LABEL) shouldBe FLOATING_BUTTON_TOP - ITEM_SPACING
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `높이를 지정받은 장소 카드는 칩이 칩 영역보다 많아도 끝까지 스크롤하면 마지막 줄을 떠 있는 버튼보다 항목 간격만큼 위에 둔다`() {
        composeRule.setFillHeightMemoPlaceCard(height = FILL_HEIGHT_CARD_HEIGHT) { placeCardUiState(selectedPlaceList = scrollTestPlaceList()) }

        scrollChipAreaToEnd()

        chipBottom(text = DEFAULT_PLACE_SELECT_LABEL) shouldBe FLOATING_BUTTON_TOP - ITEM_SPACING
    }

    @Test
    fun `카드 높이가 정해지지 않으면 칩이 한 줄일 때 줄을 칩 영역의 세로 가운데에 둔다`() {
        composeRule.setMemoPlaceCard(uiStateProvider = { placeCardUiState() })
        val cardBottom = composeRule.memoPlaceCardHeight()

        val topSpace = chipTop(text = DEFAULT_PLACE_SELECT_LABEL) - (cardBottom - CHIP_AREA_HEIGHT)
        val bottomSpace = cardBottom - chipBottom(text = DEFAULT_PLACE_SELECT_LABEL)

        topSpace shouldBe bottomSpace
    }

    private fun chipTop(text: String): Dp = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun chipBottom(text: String): Dp = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().bottom

    private fun scrollChipAreaToEnd() {
        composeRule.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { val _ = it(0F, SCROLL_TO_END) }
        composeRule.waitForIdle()
    }

    private companion object {
        // 지도 영역과 칩 영역이 함께 들어가는 높이다.
        private val FILL_HEIGHT_CARD_HEIGHT = 400.dp

        private val CHIP_AREA_HEIGHT = 150.dp
        private val CHIP_AREA_TOP = FILL_HEIGHT_CARD_HEIGHT - CHIP_AREA_HEIGHT
        private val SCREEN_VERTICAL_PADDING = 16.dp
        private val ITEM_SPACING = 8.dp
        private val CHIP_HEIGHT = 36.dp
        private val FLOATING_BUTTON_CLEARANCE = 64.dp

        // 떠 있는 버튼은 높이 56dp로 카드 아래 가장자리에 맞닿아 놓인다.
        private val FLOATING_BUTTON_TOP = FILL_HEIGHT_CARD_HEIGHT - 56.dp

        // 너비 400dp에서 장소 추가 칩까지 두 줄이 되는 개수다.
        private const val TWO_LINE_PLACE_COUNT = 5
        private const val TWO_LINE_PLACE_TITLE_PREFIX = "MemoPlaceTwoLine"

        // 스크롤 끝까지 이동하기 위해 칩 영역보다 충분히 큰 값이다.
        private const val SCROLL_TO_END = 10_000F
    }
}
