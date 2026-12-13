package io.github.taetae98coding.diary.feature.tag.ui.link

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
class TagLinkInputTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-1e143771-155c-4678-9d7e-5fc04dcd3463 연결한 태그를 이모지와 제목으로 표시한다`() {
        val emojiTag = testTag(title = WORK_TAG_TITLE, emoji = EMOJI)
        val noEmojiTag = testTag(title = EXERCISE_TAG_TITLE)

        composeRule.setTagLinkInput(uiState = TagLinkInputUiState(linkedTagList = listOf(emojiTag, noEmojiTag)))

        composeRule.onNodeWithText("$EMOJI $WORK_TAG_TITLE").assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
    }

    @Test
    fun `TC-1024ec42-adaf-4d95-8b0e-f69b874b0cb4 연결한 태그의 이모지나 제목이 바뀌면 칩에 반영된다`() {
        val tag = testTag(title = WORK_TAG_TITLE)
        val linkTagList = composeRule.setTagLinkInputWithLink()
        linkTagList(listOf(tag))

        linkTagList(listOf(tag.copy(detail = tag.detail.copy(title = RENAMED_TAG_TITLE))))

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(RENAMED_TAG_TITLE).assertExists()

        linkTagList(listOf(tag.copy(detail = tag.detail.copy(emoji = EMOJI, title = RENAMED_TAG_TITLE, color = tag.detail.color.inv()))))

        composeRule.onNodeWithText(RENAMED_TAG_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText("$EMOJI $RENAMED_TAG_TITLE").assertExists()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [36])
    fun `연결한 태그의 컬러가 바뀌면 칩의 컬러 표시에 반영된다`() {
        val tag = testTag(title = WORK_TAG_TITLE).let { workTag -> workTag.copy(detail = workTag.detail.copy(color = ORIGINAL_TAG_COLOR)) }
        val originalColor = Color(ORIGINAL_TAG_COLOR)
        val changedColor = Color(CHANGED_TAG_COLOR)
        val setTagList = composeRule.setTagLinkInputWithLink()
        setTagList(listOf(tag))
        composeRule.chipContainsColor(text = WORK_TAG_TITLE, color = originalColor) shouldBe true

        setTagList(listOf(tag.copy(detail = tag.detail.copy(color = CHANGED_TAG_COLOR))))

        composeRule.chipContainsColor(text = WORK_TAG_TITLE, color = changedColor) shouldBe true
        composeRule.chipContainsColor(text = WORK_TAG_TITLE, color = originalColor) shouldBe false
    }

    @Test
    fun `TC-e473a1d9-994f-423b-a775-da9d6d541f0b 연결한 태그가 없어도 태그 연결 칩을 표시한다`() {
        composeRule.setTagLinkInput()

        composeRule.onNodeWithText(DEFAULT_TAG_LINK_LABEL).assertExists()
    }

    @Test
    fun `TC-e473a1d9-994f-423b-a775-da9d6d541f0b 연결한 태그가 여러 개여도 태그 연결 칩을 표시한다`() {
        val tagList = listOf(testTag(title = WORK_TAG_TITLE), testTag(title = EXERCISE_TAG_TITLE))

        composeRule.setTagLinkInput(uiState = TagLinkInputUiState(linkedTagList = tagList))

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_TAG_LINK_LABEL).assertExists()
    }

    @Test
    fun `TC-495d3d3e-6c64-4c35-b241-a5580fa83fd6 태그 칩을 누르면 그 태그의 상세 이동을 요청한다`() {
        val tag = testTag(title = WORK_TAG_TITLE)
        val clickedIdList = mutableListOf<Uuid>()
        composeRule.setTagLinkInput(
            uiState = TagLinkInputUiState(linkedTagList = listOf(tag)),
            onTagClick = clickedIdList::add,
        )

        composeRule.onNodeWithText(WORK_TAG_TITLE).performClick()

        clickedIdList shouldBe listOf(tag.id)
    }

    @Test
    fun `TC-6e7ecffb-f8e3-42bd-be84-90cc4b4ed552 태그 칩을 눌러도 태그 연결 칩의 동작이 실행되지 않는다`() {
        val tag = testTag(title = WORK_TAG_TITLE)
        var linkClickCount = 0
        composeRule.setTagLinkInput(
            uiState = TagLinkInputUiState(linkedTagList = listOf(tag)),
            onLinkClick = { linkClickCount += 1 },
        )

        composeRule.onNodeWithText(WORK_TAG_TITLE).performClick()

        linkClickCount shouldBe 0
        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
    }

    @Test
    fun `태그 연결 칩을 누르면 연결 목록 열기를 요청한다`() {
        var linkClickCount = 0
        composeRule.setTagLinkInput(onLinkClick = { linkClickCount += 1 })

        composeRule.onNodeWithText(DEFAULT_TAG_LINK_LABEL).performClick()

        linkClickCount shouldBe 1
    }

    @Test
    fun `칩이 칩 영역보다 많으면 연결 입력이 그만큼 높아진다`() {
        val tagList = List(size = SCROLL_TAG_COUNT) { index -> testTag(title = "$SCROLL_TAG_TITLE_PREFIX$index") }
        val linkTagList = composeRule.setTagLinkInputWithLink()
        val emptyHeight = composeRule.tagLinkInputHeight()

        linkTagList(tagList)

        composeRule.onNodeWithText(tagList.last().detail.title).assertExists()
        composeRule.tagLinkInputHeight() shouldBeGreaterThan emptyHeight
    }

    @Test
    fun `칩이 많아도 칩 영역은 세로 스크롤을 가져가지 않는다`() {
        val tagList = List(size = SCROLL_TAG_COUNT) { index -> testTag(title = "$SCROLL_TAG_TITLE_PREFIX$index") }

        composeRule.setTagLinkInput(uiState = TagLinkInputUiState(linkedTagList = tagList))

        composeRule.onNode(hasScrollAction()).assertDoesNotExist()
    }

    @Test
    fun `태그를 연결해 칩이 칩 영역 안에 들어가면 연결 입력의 높이가 바뀌지 않는다`() {
        val tagList = listOf(testTag(title = WORK_TAG_TITLE), testTag(title = EXERCISE_TAG_TITLE))
        val linkTagList = composeRule.setTagLinkInputWithLink()
        val emptyHeight = composeRule.tagLinkInputHeight()

        linkTagList(tagList)

        composeRule.onNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.tagLinkInputHeight() shouldBe emptyHeight
    }

    public companion object {
        private const val EMOJI: String = "💼"
        private const val SCROLL_TAG_COUNT: Int = 20
        private const val SCROLL_TAG_TITLE_PREFIX: String = "TagLinkScroll"
    }
}

// 화면 캡처의 픽셀과 그대로 비교하려면 불투명한 컬러여야 한다.
private const val ORIGINAL_TAG_COLOR: Long = 0xFF3A7BD5
private const val CHANGED_TAG_COLOR: Long = 0xFFE53935

private fun ComposeContentTestRule.chipContainsColor(
    text: String,
    color: Color,
): Boolean {
    val bounds = onNodeWithText(text).fetchSemanticsNode().boundsInRoot
    val pixelMap = onRoot().captureToImage().toPixelMap()

    return (bounds.left.roundToInt() until bounds.right.roundToInt()).any { x ->
        (bounds.top.roundToInt() until bounds.bottom.roundToInt()).any { y -> pixelMap[x, y] == color }
    }
}
