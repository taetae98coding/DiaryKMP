package io.github.taetae98coding.diary.compose.core.layout

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class DiaryChipFlexBoxTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `칩이 한 줄이어도 칩 영역 높이를 유지한다`() {
        setContent(itemCount = 1)

        height(tag = CHIP_FLEX_BOX_TAG) shouldBe CHIP_AREA_HEIGHT
    }

    @Test
    fun `칩이 한 줄이면 줄을 칩 영역의 세로 가운데에 둔다`() {
        setContent(itemCount = 1)

        topSpace(firstIndex = 0) shouldBe (CHIP_AREA_HEIGHT - ITEM_HEIGHT) / 2
        bottomSpace(lastIndex = 0) shouldBe topSpace(firstIndex = 0)
    }

    @Test
    fun `칩이 한 줄이면 줄을 칩 영역의 가로 가운데에 둔다`() {
        setContent(itemCount = 1)

        left(tag = itemTag(index = 0)) - left(tag = CHIP_FLEX_BOX_TAG) shouldBe (BOX_WIDTH - ITEM_WIDTH) / 2
    }

    @Test
    fun `칩이 여러 줄이어도 칩 영역보다 낮으면 줄 묶음을 칩 영역의 세로 가운데에 둔다`() {
        setContent(itemCount = FEW_LINE_ITEM_COUNT)

        topSpace(firstIndex = 0) shouldBe (CHIP_AREA_HEIGHT - FEW_LINE_HEIGHT) / 2
        bottomSpace(lastIndex = FEW_LINE_ITEM_COUNT - 1) shouldBe topSpace(firstIndex = 0)
        height(tag = CHIP_FLEX_BOX_TAG) shouldBe CHIP_AREA_HEIGHT
    }

    @Test
    fun `칩이 영역보다 많으면 칩 전체 높이와 위아래 여백만큼 높아진다`() {
        setContent(itemCount = MANY_ITEM_COUNT)

        val chipHeight = bottom(tag = itemTag(index = MANY_ITEM_COUNT - 1)) - top(tag = itemTag(index = 0))

        height(tag = CHIP_FLEX_BOX_TAG) shouldBe chipHeight + SCREEN_VERTICAL_PADDING * 2
        height(tag = CHIP_FLEX_BOX_TAG) shouldBeGreaterThan CHIP_AREA_HEIGHT
    }

    @Test
    fun `칩이 영역보다 많아도 첫 칩 위에 화면 세로 여백이 남는다`() {
        setContent(itemCount = MANY_ITEM_COUNT)

        top(tag = itemTag(index = 0)) - top(tag = CHIP_FLEX_BOX_TAG) shouldBe SCREEN_VERTICAL_PADDING
    }

    @Test
    fun `칩이 영역보다 많아도 마지막 칩 아래에 화면 세로 여백이 남는다`() {
        setContent(itemCount = MANY_ITEM_COUNT)

        bottom(tag = CHIP_FLEX_BOX_TAG) - bottom(tag = itemTag(index = MANY_ITEM_COUNT - 1)) shouldBe SCREEN_VERTICAL_PADDING
    }

    @Test
    fun `칩이 영역보다 많아도 칩 영역은 세로 스크롤을 가져가지 않는다`() {
        setContent(itemCount = MANY_ITEM_COUNT)

        composeRule.onNode(hasScrollAction()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `세로로 스크롤하는 부모 안에서는 칩 영역을 밀어도 다른 자리와 같은 만큼 스크롤한다`() {
        val scrollState = setScrollableParentContent()

        val plainScroll = dragUp(state = scrollState, tag = PLAIN_TAG)
        val chipScroll = dragUp(state = scrollState, tag = CHIP_FLEX_BOX_TAG)

        plainScroll shouldBeGreaterThan 0
        chipScroll shouldBe plainScroll
    }

    @Test
    fun `스크롤하는 칩 영역은 칩이 영역보다 많아도 칩 영역 높이를 유지한다`() {
        setScrollableContent(itemCount = MANY_ITEM_COUNT)

        height(tag = CHIP_FLEX_BOX_TAG) shouldBe CHIP_AREA_HEIGHT
    }

    @Test
    fun `스크롤하는 칩 영역은 칩이 한 줄이면 줄을 칩 영역의 세로 가운데에 둔다`() {
        setScrollableContent(itemCount = 1)

        topSpace(firstIndex = 0) shouldBe (CHIP_AREA_HEIGHT - ITEM_HEIGHT) / 2
        bottomSpace(lastIndex = 0) shouldBe topSpace(firstIndex = 0)
    }

    @Test
    fun `스크롤하는 칩 영역은 칩이 여러 줄이어도 칩 영역보다 낮으면 줄 묶음을 세로 가운데에 둔다`() {
        setScrollableContent(itemCount = FEW_LINE_ITEM_COUNT)

        topSpace(firstIndex = 0) shouldBe (CHIP_AREA_HEIGHT - FEW_LINE_HEIGHT) / 2
        bottomSpace(lastIndex = FEW_LINE_ITEM_COUNT - 1) shouldBe topSpace(firstIndex = 0)
    }

    @Test
    fun `스크롤하는 칩 영역은 스크롤하지 않은 상태에서 첫 칩 위에 화면 세로 여백이 남는다`() {
        setScrollableContent(itemCount = MANY_ITEM_COUNT)

        top(tag = itemTag(index = 0)) - top(tag = CHIP_FLEX_BOX_TAG) shouldBe SCREEN_VERTICAL_PADDING
    }

    @Test
    fun `스크롤하는 칩 영역은 끝까지 스크롤하면 마지막 칩 아래에 화면 세로 여백이 남는다`() {
        setScrollableContent(itemCount = MANY_ITEM_COUNT)

        composeRule.onNodeWithTag(CHIP_FLEX_BOX_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { val _ = it(0F, SCROLL_TO_END) }

        bottom(tag = CHIP_FLEX_BOX_TAG) - bottom(tag = itemTag(index = MANY_ITEM_COUNT - 1)) shouldBe SCREEN_VERTICAL_PADDING
    }

    @Test
    fun `스크롤하는 칩 영역은 아래쪽 여백을 따로 받으면 줄 묶음을 그 여백을 뺀 자리의 세로 가운데에 둔다`() {
        setScrollableContent(itemCount = 1, bottomPadding = LARGE_BOTTOM_PADDING)

        topSpace(firstIndex = 0) - SCREEN_VERTICAL_PADDING shouldBe bottomSpace(lastIndex = 0) - LARGE_BOTTOM_PADDING
    }

    @Test
    fun `스크롤하는 칩 영역은 아래쪽 여백을 따로 받으면 끝까지 스크롤했을 때 마지막 칩 아래에 그 여백이 남는다`() {
        setScrollableContent(itemCount = MANY_ITEM_COUNT, bottomPadding = LARGE_BOTTOM_PADDING)

        composeRule.onNodeWithTag(CHIP_FLEX_BOX_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { val _ = it(0F, SCROLL_TO_END) }

        bottomSpace(lastIndex = MANY_ITEM_COUNT - 1) shouldBe LARGE_BOTTOM_PADDING
    }

    private fun setContent(itemCount: Int) {
        composeRule.setContent {
            DiaryTheme {
                Box(modifier = Modifier.width(BOX_WIDTH)) {
                    Items(itemCount = itemCount, modifier = Modifier.testTag(CHIP_FLEX_BOX_TAG))
                }
            }
        }
    }

    private fun setScrollableContent(
        itemCount: Int,
        bottomPadding: Dp = SCREEN_VERTICAL_PADDING,
    ) {
        composeRule.setContent {
            DiaryTheme {
                Box(modifier = Modifier.width(BOX_WIDTH)) {
                    ScrollableItems(itemCount = itemCount, bottomPadding = bottomPadding, modifier = Modifier.testTag(CHIP_FLEX_BOX_TAG))
                }
            }
        }
    }

    private fun setScrollableParentContent(): ScrollState {
        lateinit var scrollState: ScrollState

        composeRule.setContent {
            DiaryTheme {
                scrollState = rememberScrollState()

                Column(
                    modifier =
                        Modifier
                            .width(BOX_WIDTH)
                            .height(PARENT_HEIGHT)
                            .verticalScroll(scrollState),
                ) {
                    Items(itemCount = MANY_ITEM_COUNT, modifier = Modifier.testTag(CHIP_FLEX_BOX_TAG))
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(CHIP_AREA_HEIGHT)
                                .testTag(PLAIN_TAG),
                    )
                    Box(modifier = Modifier.height(PARENT_HEIGHT))
                }
            }
        }

        return scrollState
    }

    /**
     * [tag]가 가리키는 자리를 위로 끌어 부모가 스크롤한 값을 돌려준다. 끌기마다 같은 조건에서 비교하도록 스크롤을 처음으로 되돌린 뒤 끈다.
     */
    private fun dragUp(
        state: ScrollState,
        tag: String,
    ): Int {
        composeRule.runOnIdle { state.dispatchRawDelta(-state.value.toFloat()) }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(tag).performTouchInput {
            down(Offset(x = centerX, y = height - 1F))
            moveBy(Offset(x = 0F, y = -DRAG_DISTANCE))
            up()
        }
        composeRule.waitForIdle()

        return state.value
    }

    @Composable
    private fun Items(
        itemCount: Int,
        modifier: Modifier = Modifier,
    ) {
        DiaryChipFlexBox(modifier = modifier) {
            Chips(itemCount = itemCount)
        }
    }

    @Composable
    private fun ScrollableItems(
        itemCount: Int,
        bottomPadding: Dp,
        modifier: Modifier = Modifier,
    ) {
        DiaryScrollableChipFlexBox(
            modifier = modifier,
            contentPadding = PaddingValues(start = SCREEN_HORIZONTAL_PADDING, top = SCREEN_VERTICAL_PADDING, end = SCREEN_HORIZONTAL_PADDING, bottom = bottomPadding),
        ) {
            Chips(itemCount = itemCount)
        }
    }

    @Composable
    private fun Chips(itemCount: Int) {
        repeat(itemCount) { index ->
            Box(modifier = Modifier.size(width = ITEM_WIDTH, height = ITEM_HEIGHT).testTag(itemTag(index = index)))
        }
    }

    private fun height(tag: String): Dp = bottom(tag = tag) - top(tag = tag)

    private fun topSpace(firstIndex: Int): Dp = top(tag = itemTag(index = firstIndex)) - top(tag = CHIP_FLEX_BOX_TAG)

    private fun bottomSpace(lastIndex: Int): Dp = bottom(tag = CHIP_FLEX_BOX_TAG) - bottom(tag = itemTag(index = lastIndex))

    private fun left(tag: String): Dp = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().left

    private fun top(tag: String): Dp = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().top

    private fun bottom(tag: String): Dp = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().bottom

    private companion object {
        // 여러 줄로 넘어가 칩 전체 높이가 칩 영역 높이보다 커지는 개수다.
        const val MANY_ITEM_COUNT = 12

        // 두 줄로 넘어가지만 칩 전체 높이가 칩 영역 높이보다 낮은 개수다.
        const val FEW_LINE_ITEM_COUNT = 3

        // 스크롤 끝까지 이동하기 위해 칩 영역보다 충분히 큰 값이다.
        const val SCROLL_TO_END = 10_000F

        // 터치 슬롭을 넘겨 부모가 실제로 스크롤하는 거리다.
        const val DRAG_DISTANCE = 100F

        val CHIP_AREA_HEIGHT = 150.dp
        val SCREEN_VERTICAL_PADDING = 16.dp
        val SCREEN_HORIZONTAL_PADDING = 16.dp

        // 화면 세로 여백보다 큰 아래쪽 여백이다.
        val LARGE_BOTTOM_PADDING = 64.dp

        val BOX_WIDTH = 200.dp
        val ITEM_WIDTH = 60.dp
        val ITEM_HEIGHT = 40.dp
        val ITEM_SPACING = 8.dp

        // 칩 두 줄과 그 사이 줄 간격을 더한 높이다.
        val FEW_LINE_HEIGHT = ITEM_HEIGHT * 2 + ITEM_SPACING

        // 칩 영역과 비교할 자리를 함께 보여 주면서 스크롤이 남는 높이다.
        val PARENT_HEIGHT = 600.dp

        const val CHIP_FLEX_BOX_TAG = "chipFlexBox"
        const val PLAIN_TAG = "plain"

        fun itemTag(index: Int): String = "item$index"
    }
}
