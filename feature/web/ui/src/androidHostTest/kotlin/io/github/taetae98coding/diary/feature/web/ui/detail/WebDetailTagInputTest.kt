package io.github.taetae98coding.diary.feature.web.ui.detail

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation3.runtime.result.ResultEventBus
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.web.webPage
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.web.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.web.ui.add.detailTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.web.ui.add.webTestTag
import io.github.taetae98coding.diary.feature.web.ui.detail.page.AndroidWebViewContent
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebDetailPageUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebDetailPageViewModel
import io.github.taetae98coding.diary.feature.web.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.feature.web.ui.sendTagAddedResult
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class WebDetailTagInputTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-992adeb8-0708-44cf-a7bc-968992df0347 조회 중에는 태그 입력을 표시하지 않는다`() {
        setWebDetailScreen(uiState = WebDetailUiState.Loading, selectFormTab = false)

        composeRule.onNodeWithText(DEFAULT_ENTITY_TAG_LABEL).assertDoesNotExist()
    }

    @Test
    fun `TC-992adeb8-0708-44cf-a7bc-968992df0347 조회가 끝나면 태그 입력을 표시한다`() {
        setWebDetailScreen()

        composeRule.onNodeWithText(DEFAULT_ENTITY_TAG_LABEL).assertExists()
    }

    @Test
    fun `TC-d525909f-0c24-4462-968d-7ee148f6b37b 태그를 연결해도 수정 동작의 제공 여부는 바뀌지 않는다`() {
        val selectableTag = webTestTag(title = SELECTABLE_TAG_TITLE)
        setWebDetailScreen(selectableTagList = listOf(selectableTag))
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_DESCRIPTION).assertDoesNotExist()

        linkTag(title = SELECTABLE_TAG_TITLE)

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-d525909f-0c24-4462-968d-7ee148f6b37b 태그를 해제해도 수정 동작의 제공 여부는 바뀌지 않는다`() {
        val linkedTag = webTestTag(title = LINKED_TAG_TITLE)
        val tagViewModel = detailTagScreenTestViewModel(tagList = listOf(linkedTag), selectableTagList = listOf(linkedTag))
        setWebDetailScreen(tagViewModel = tagViewModel)
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_DESCRIPTION).assertDoesNotExist()

        unlinkTag(title = LINKED_TAG_TITLE)

        verify(exactly = 1) { tagViewModel.remove(tagId = linkedTag.id) }
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-022191e8-945d-40bd-842b-8544e389db9b 태그를 연결해도 웹 페이지를 다시 불러오지 않는다`() {
        val pageViewModel = pageViewModel(pageUiState = WebDetailPageUiState.Content(page = Arb.webPage().next()))
        setWebDetailScreen(
            pageViewModel = pageViewModel,
            selectableTagList = listOf(webTestTag(title = SELECTABLE_TAG_TITLE)),
            selectFormTab = false,
        )
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        composeRule.selectFormTab()
        verify(exactly = 1) { pageViewModel.load() }

        linkTag(title = SELECTABLE_TAG_TITLE)

        verify(exactly = 1) { pageViewModel.load() }
        verify(exactly = 0) { pageViewModel.retry() }
    }

    @Test
    fun `TC-022191e8-945d-40bd-842b-8544e389db9b 태그를 해제해도 웹 페이지를 다시 불러오지 않는다`() {
        val linkedTag = webTestTag(title = LINKED_TAG_TITLE)
        val pageViewModel = pageViewModel(pageUiState = WebDetailPageUiState.Content(page = Arb.webPage().next()))
        val tagViewModel = detailTagScreenTestViewModel(tagList = listOf(linkedTag), selectableTagList = listOf(linkedTag))
        setWebDetailScreen(pageViewModel = pageViewModel, tagViewModel = tagViewModel, selectFormTab = false)
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        composeRule.selectFormTab()
        verify(exactly = 1) { pageViewModel.load() }

        unlinkTag(title = LINKED_TAG_TITLE)

        verify(exactly = 1) { tagViewModel.remove(tagId = linkedTag.id) }
        verify(exactly = 1) { pageViewModel.load() }
        verify(exactly = 0) { pageViewModel.retry() }
    }

    @Test
    fun `TC-be36a7a4-1f17-455f-b5bf-edbbb2ccb0ba 수정과 삭제를 처리하는 중에도 태그 연결과 해제를 모두 요청한다`() {
        val linkedTag = webTestTag(title = LINKED_TAG_TITLE)
        val selectableTag = webTestTag(title = SELECTABLE_TAG_TITLE)
        val tagViewModel = detailTagScreenTestViewModel(tagList = listOf(linkedTag), selectableTagList = listOf(linkedTag, selectableTag))
        setWebDetailScreen(
            uiState = testContentUiState().copy(isUpdateInProgress = true, isDeleteInProgress = true),
            tagViewModel = tagViewModel,
        )

        composeRule.onNodeWithText(DEFAULT_ENTITY_TAG_LABEL).performClick()
        composeRule.waitForIdle()
        awaitPickerRow(title = SELECTABLE_TAG_TITLE)
        composeRule.onNodeWithText(SELECTABLE_TAG_TITLE).performClick()
        composeRule.waitForIdle()
        // 연결된 태그는 연결 대상 표시와 선택 목록에 모두 나타나므로, 선택 목록의 마지막 노드를 눌러 해제한다.
        composeRule.onAllNodesWithText(LINKED_TAG_TITLE).onLast().performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { tagViewModel.add(tagId = selectableTag.id) }
        verify(exactly = 1) { tagViewModel.remove(tagId = linkedTag.id) }
    }

    @Test
    fun `TC-2220edc3-28ff-4d31-bc61-15f7e4ae6242 연결한 태그를 누르면 그 태그의 상세 이동을 한 번 요청한다`() {
        val linkedTag = webTestTag(title = LINKED_TAG_TITLE)
        val navigatedIdList = mutableListOf<Uuid>()
        setWebDetailScreen(
            tagList = listOf(linkedTag),
            navigateToTagDetail = navigatedIdList::add,
        )

        composeRule.onNodeWithText(LINKED_TAG_TITLE).performClick()
        composeRule.waitForIdle()

        navigatedIdList shouldBe listOf(linkedTag.id)
    }

    @Test
    fun `TC-47eeb79e-35f7-48f5-9b08-a33ecc63b013 태그를 연결해도 입력 중인 내용은 바뀌지 않는다`() {
        setWebDetailScreen(selectableTagList = listOf(webTestTag(title = SELECTABLE_TAG_TITLE)))
        composeRule.titleInput().performTextReplacement(TYPED_TITLE)
        composeRule.urlInput().performTextReplacement(TYPED_URL)
        composeRule.waitForIdle()

        linkTag(title = SELECTABLE_TAG_TITLE)

        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.urlInput().assert(hasText(TYPED_URL))
    }

    @Test
    fun `TC-47eeb79e-35f7-48f5-9b08-a33ecc63b013 태그를 해제해도 입력 중인 내용은 바뀌지 않는다`() {
        val linkedTag = webTestTag(title = LINKED_TAG_TITLE)
        val tagViewModel = detailTagScreenTestViewModel(tagList = listOf(linkedTag), selectableTagList = listOf(linkedTag))
        setWebDetailScreen(tagViewModel = tagViewModel)
        composeRule.titleInput().performTextReplacement(TYPED_TITLE)
        composeRule.urlInput().performTextReplacement(TYPED_URL)
        composeRule.waitForIdle()

        unlinkTag(title = LINKED_TAG_TITLE)

        verify(exactly = 1) { tagViewModel.remove(tagId = linkedTag.id) }
        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.urlInput().assert(hasText(TYPED_URL))
    }

    @Test
    fun `TC-6c2518cc-0002-4ec6-bbd2-c42b55754d35 나타낼 태그가 없으면 태그 추가 항목이 TagAdd 이동을 요청한다`() {
        var tagAddCount = 0
        setWebDetailScreen(navigateToTagAdd = { tagAddCount += 1 })

        composeRule.onNodeWithText(DEFAULT_ENTITY_TAG_LABEL).performClick()
        composeRule.waitForIdle()

        tagAddCount shouldBe 1
        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-fabf498e-c08a-4be2-bebc-687386bce4cd 연결할 수 있는 태그가 없어도 목록 대상이 있으면 목록이 열린다`() {
        val finishedTag = webTestTag(title = LINKED_TAG_TITLE).copy(isFinished = true)
        var tagAddCount = 0
        setWebDetailScreen(
            tagList = listOf(finishedTag),
            selectableTagList = listOf(finishedTag),
            navigateToTagAdd = { tagAddCount += 1 },
        )

        composeRule.onNodeWithText(DEFAULT_ENTITY_TAG_LABEL).performClick()
        composeRule.waitForIdle()

        tagAddCount shouldBe 0
        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertExists()
    }

    @Test
    fun `TC-6397d89f-db81-4ca1-bbe0-13d8857d9eed 목록의 태그 추가 항목을 누르면 목록이 닫히고 TagAdd 이동을 요청한다`() {
        var tagAddCount = 0
        setWebDetailScreen(
            selectableTagList = listOf(webTestTag(title = SELECTABLE_TAG_TITLE)),
            navigateToTagAdd = { tagAddCount += 1 },
        )
        composeRule.onNodeWithText(DEFAULT_ENTITY_TAG_LABEL).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_PICKER_TAG_ADD).performClick()
        composeRule.waitForIdle()

        tagAddCount shouldBe 1
        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-4efa8874-4b68-4a4f-a21d-6799efec18a2 TagAdd 화면에서 추가한 태그가 돌아왔을 때 상세 대상 웹 항목에 연결된다`() {
        val addedTag = webTestTag(title = SELECTABLE_TAG_TITLE)
        val tagViewModel = detailTagScreenTestViewModel()
        val resultEventBus = ResultEventBus()
        setWebDetailScreen(resultEventBus = resultEventBus, tagViewModel = tagViewModel)

        resultEventBus.sendTagAddedResult(id = addedTag.id)
        composeRule.waitForIdle()

        verify(exactly = 1) { tagViewModel.add(tagId = addedTag.id) }
    }

    private fun linkTag(title: String) {
        composeRule.onNodeWithText(DEFAULT_ENTITY_TAG_LABEL).performClick()
        composeRule.waitForIdle()
        awaitPickerRow(title = title)
        composeRule.onNodeWithText(title).performClick()
        composeRule.waitForIdle()
    }

    // 연결된 태그는 연결 대상 표시와 선택 목록에 모두 나타나므로, 선택 목록의 마지막 노드를 눌러 해제한다.
    private fun unlinkTag(title: String) {
        composeRule.onNodeWithText(DEFAULT_ENTITY_TAG_LABEL).performClick()
        composeRule.waitForIdle()
        awaitPickerRow(title = title, count = 2)
        composeRule.onAllNodesWithText(title).onLast().performClick()
        composeRule.waitForIdle()
    }

    // 선택 목록은 페이지 단위로 준비되므로 항목이 나타날 때까지 프레임과 실제 시간을 함께 진행시킨다.
    private fun awaitPickerRow(
        title: String,
        count: Int = 1,
    ) {
        repeat(PICKER_WAIT_ATTEMPT_COUNT) {
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithText(title).fetchSemanticsNodes().size >= count) return
            composeRule.mainClock.advanceTimeByFrame()
            @Suppress("ForbiddenMethodCall")
            Thread.sleep(PICKER_WAIT_INTERVAL_MILLIS)
        }

        error("태그 선택 목록에 $title 이 나타나지 않았다")
    }

    private fun setWebDetailScreen(
        uiState: WebDetailUiState = testContentUiState(),
        pageViewModel: WebDetailPageViewModel = pageViewModel(),
        tagList: List<Tag> = emptyList(),
        selectableTagList: List<Tag> = emptyList(),
        navigateToTagDetail: (Uuid) -> Unit = {},
        navigateToTagAdd: () -> Unit = {},
        selectFormTab: Boolean = true,
        resultEventBus: ResultEventBus = ResultEventBus(),
        tagViewModel: EntityDetailTagViewModel =
            detailTagScreenTestViewModel(
                tagList = tagList,
                selectableTagList = selectableTagList,
            ),
    ) {
        composeRule.setContent {
            WebDetailScreenTestTheme(resultEventBus = resultEventBus) {
                WebDetailScreen(
                    navigateToMemoAdd = {},
                    navigateToMemoDetail = {},
                    navigateToMemoFinishedList = {},
                    id = FIRST_WEB_ID,
                    navigateToTagAdd = navigateToTagAdd,
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    webViewModel = webViewModel(uiState = uiState),
                    pageViewModel = pageViewModel,
                    navigateToTagDetail = navigateToTagDetail,
                    tagViewModel = tagViewModel,
                    contentSharerFactory = testContentSharerFactory(),
                    webViewContent = AndroidWebViewContent(),
                )
            }
        }
        composeRule.waitForIdle()

        if (selectFormTab) {
            composeRule.selectFormTab()
        }
    }

    private companion object {
        const val PICKER_WAIT_ATTEMPT_COUNT = 500
        const val PICKER_WAIT_INTERVAL_MILLIS = 10L
        const val DEFAULT_ENTITY_TAG_LABEL = "Select tag"
        const val DEFAULT_PICKER_TITLE = "Select Tag"
        const val DEFAULT_PICKER_TAG_ADD = "Add tag"
        const val LINKED_TAG_TITLE = "WebDetailLinkedTag"
        const val SELECTABLE_TAG_TITLE = "WebDetailSelectableTag"
        const val TYPED_TITLE = "WebDetailTagTypedTitle"
        const val TYPED_URL = "https://tag.example.com"

        fun webViewModel(uiState: WebDetailUiState): WebDetailViewModel {
            val viewModel = mockk<WebDetailViewModel>()
            every { viewModel.uiState } returns MutableStateFlow(uiState)
            every { viewModel.effect } returns emptyFlow()
            justRun { viewModel.update(any()) }
            justRun { viewModel.delete() }

            return viewModel
        }

        fun pageViewModel(pageUiState: WebDetailPageUiState = WebDetailPageUiState.Loading): WebDetailPageViewModel {
            val viewModel = mockk<WebDetailPageViewModel>()
            every { viewModel.uiState } returns MutableStateFlow(pageUiState)
            justRun { viewModel.load() }
            justRun { viewModel.retry() }
            justRun { viewModel.reloadIfFailed() }

            return viewModel
        }
    }
}
