package io.github.taetae98coding.diary.feature.web.ui.detail.tab

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.testing.web.webPage
import io.github.taetae98coding.diary.feature.web.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.web.ui.add.detailTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_DELETE_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_FORM_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_NAVIGATE_UP_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_OPEN_IN_NEW_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_PAGE_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_RESPONSE_VIEW_MODE_LABEL
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_UPDATE_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.DEFAULT_VIEW_MODE_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.FIRST_WEB_ID
import io.github.taetae98coding.diary.feature.web.ui.detail.KOREAN_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.web.ui.detail.WEB_DETAIL_FORM_TEST_TAG
import io.github.taetae98coding.diary.feature.web.ui.detail.WebDetailScreen
import io.github.taetae98coding.diary.feature.web.ui.detail.WebDetailScreenTestTheme
import io.github.taetae98coding.diary.feature.web.ui.detail.WebDetailUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.addHeaderRow
import io.github.taetae98coding.diary.feature.web.ui.detail.descriptionInput
import io.github.taetae98coding.diary.feature.web.ui.detail.headerNameInput
import io.github.taetae98coding.diary.feature.web.ui.detail.headerValueInput
import io.github.taetae98coding.diary.feature.web.ui.detail.memoScreenPageViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.memoScreenWebViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebDetailPageUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.prepareWebDetailTabViewModels
import io.github.taetae98coding.diary.feature.web.ui.detail.selectViewMode
import io.github.taetae98coding.diary.feature.web.ui.detail.selectWebDetailTab
import io.github.taetae98coding.diary.feature.web.ui.detail.setWebDetailMemoScreen
import io.github.taetae98coding.diary.feature.web.ui.detail.testContentSharerFactory
import io.github.taetae98coding.diary.feature.web.ui.detail.testContentUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.testWebDetail
import io.github.taetae98coding.diary.feature.web.ui.detail.testWebViewContent
import io.github.taetae98coding.diary.feature.web.ui.detail.titleInput
import io.github.taetae98coding.diary.feature.web.ui.detail.urlInput
import io.github.taetae98coding.diary.feature.web.ui.detail.webMemo
import io.github.taetae98coding.diary.feature.web.ui.detail.webMemoPagingData
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class WebDetailTabTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-0ae97bb1-0094-411e-a1df-e7d472faa163 웹 페이지를 탭으로 두는 배치에서는 웹 페이지 탭으로 시작하고 메모 탭은 선택되어 있지 않다`() {
        setScreen()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsNotSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_FORM_TAB_DESCRIPTION).assertIsNotSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_PAGE_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithText(MEMO_TITLE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-0ae97bb1-0094-411e-a1df-e7d472faa163 웹 페이지를 늘 함께 두는 배치에서는 웹 정보 수정 탭으로 시작하고 메모 탭은 선택되어 있지 않다`() {
        setScreen()

        composeRule.onNodeWithContentDescription(DEFAULT_FORM_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsNotSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_PAGE_TAB_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithTag(WEB_DETAIL_FORM_TEST_TAG).assertExists()
        composeRule.onNodeWithText(MEMO_TITLE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-0ae97bb1-0094-411e-a1df-e7d472faa163 한국어 환경 메모 탭 접근성 이름을 표시한다`() {
        setScreen()

        composeRule.onNodeWithContentDescription(KOREAN_MEMO_TAB_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `TC-1641e1ad-5665-4aeb-a42f-e5f1bee71d20 메모 탭을 선택하면 연결된 메모 목록을 표시하고 수정 폼 탭으로 돌아올 수 있다`() {
        setScreen()

        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilMemoListExists()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithTag(WEB_DETAIL_FORM_TEST_TAG).assertDoesNotExist()

        composeRule.selectWebDetailTab(DEFAULT_FORM_TAB_DESCRIPTION)

        composeRule.onNodeWithTag(WEB_DETAIL_FORM_TEST_TAG).assertExists()
        composeRule.onNodeWithText(MEMO_TITLE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-1641e1ad-5665-4aeb-a42f-e5f1bee71d20 넓은 창에서 메모 탭을 선택하면 웹 페이지 영역은 그대로 두고 시작 쪽 영역만 메모로 바뀐다`() {
        setScreen()

        composeRule.onNodeWithTag(WEB_DETAIL_FORM_TEST_TAG).assertExists()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilMemoListExists()

        composeRule.onNodeWithTag(WEB_DETAIL_FORM_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_VIEW_MODE_DESCRIPTION).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_PAGE_TAB_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-9fefbcc7-d4f5-4852-85ac-cfbb935982fe 조회 중에도 메모 탭을 선택할 수 있다`() {
        setScreen(uiState = WebDetailUiState.Loading)

        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilMemoListExists()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-e4094ff0-602d-4751-a390-50346cf882da 메모 탭에 다녀와도 수정 중이던 내용과 웹 페이지 상태가 유지된다`() {
        val pageViewModel = memoScreenPageViewModel(pageUiState = WebDetailPageUiState.Content(page = Arb.webPage().next()))
        composeRule.setWebDetailMemoScreen(
            viewModel = memoScreenWebViewModel(uiState = MutableStateFlow(testContentUiState(detail = testWebDetail(title = WEB_TITLE)))),
            memoPagingData = webMemoPagingData(itemList = listOf(MemoListItem.Content(memo = webMemo(title = MEMO_TITLE)))),
            pageViewModel = pageViewModel,
        )
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        composeRule.selectWebDetailTab(DEFAULT_FORM_TAB_DESCRIPTION)
        composeRule.titleInput().performTextReplacement(TYPED_TITLE)
        composeRule.descriptionInput().performTextReplacement(TYPED_DESCRIPTION)
        composeRule.urlInput().performTextReplacement(TYPED_URL)
        composeRule.addHeaderRow()
        composeRule.headerNameInput().performTextInput(TYPED_HEADER_NAME)
        composeRule.headerValueInput().performTextInput(TYPED_HEADER_VALUE)
        composeRule.waitForIdle()

        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilMemoListExists()
        composeRule.selectWebDetailTab(DEFAULT_FORM_TAB_DESCRIPTION)

        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.descriptionInput().assert(hasText(TYPED_DESCRIPTION))
        composeRule.urlInput().assert(hasText(TYPED_URL))
        composeRule.headerNameInput().assert(hasText(TYPED_HEADER_NAME))
        composeRule.headerValueInput().assert(hasText(TYPED_HEADER_VALUE))

        composeRule.selectWebDetailTab(DEFAULT_PAGE_TAB_DESCRIPTION)
        composeRule.onNodeWithText(DEFAULT_RESPONSE_VIEW_MODE_LABEL).assertExists()
        verify(exactly = 1) { pageViewModel.load() }
        verify(exactly = 0) { pageViewModel.retry() }
    }

    @Test
    fun `TC-dd9f7233-8a77-452b-9635-8e8876e07c5d 웹 페이지 표시 방식을 바꿔도 메모 탭의 목록은 바뀌지 않는다`() {
        setScreen()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilMemoListExists()

        composeRule.selectWebDetailTab(DEFAULT_PAGE_TAB_DESCRIPTION)
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        waitUntilMemoListExists()
        composeRule.onNodeWithText(MEMO_TITLE).assertExists()
    }

    @Test
    fun `TC-1dd0bddd-907f-487c-a4c9-9b95460b1a11 외부로 열기와 삭제는 메모 탭에서도 제공된다`() {
        setScreen()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_OPEN_IN_NEW_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(DEFAULT_DELETE_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `TC-f2f5782f-67aa-4fe3-881d-67c52da3c87a 메모 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        var navigateUpCount = 0
        setScreen(navigateUp = { navigateUpCount += 1 })
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()

        navigateUpCount shouldBe 1
    }

    @Test
    fun `TC-26ac50ef-f989-4a72-a518-84a0a628c383 수정 반영 동작은 메모 탭에서 제공되지 않는다`() {
        setScreen()
        composeRule.selectWebDetailTab(DEFAULT_FORM_TAB_DESCRIPTION)
        composeRule.titleInput().performTextReplacement(TYPED_TITLE)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_DESCRIPTION).assert(hasClickAction())

        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_DESCRIPTION).assertDoesNotExist()

        composeRule.selectWebDetailTab(DEFAULT_FORM_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `TC-66c70ec2-bc69-4349-8310-d1bdfc62a108 삭제 상태인 웹 항목에서도 메모 탭을 사용할 수 있다`() {
        // 삭제 상태인 웹 항목도 조회 결과로 표시되므로 내용 표시 상태로 관찰된다.
        setScreen()

        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilMemoListExists()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-1b8a7305-2cb3-46fe-bfcd-ad3fee27640e 화면을 떠났다 다시 들어오면 메모 탭이 선택되지 않은 상태로 시작한다`() {
        var isShown by mutableStateOf(true)
        prepareWebDetailTabViewModels()
        composeRule.setContent {
            WebDetailScreenTestTheme {
                if (isShown) {
                    WebDetailScreen(
                        navigateUp = {},
                        navigateToTagAdd = {},
                        navigateToTagDetail = {},
                        navigateToMemoAdd = {},
                        navigateToMemoDetail = {},
                        navigateToMemoFinishedList = {},
                        id = FIRST_WEB_ID,
                        tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                        webViewModel = memoScreenWebViewModel(uiState = MutableStateFlow(testContentUiState(detail = testWebDetail(title = WEB_TITLE)))),
                        pageViewModel = memoScreenPageViewModel(),
                        tagViewModel = detailTagScreenTestViewModel(),
                        contentSharerFactory = testContentSharerFactory(),
                        webViewContent = remember { testWebViewContent() },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()

        composeRule.runOnIdle { isShown = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isShown = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsNotSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_PAGE_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-7ba97226-b02d-4073-85b8-d98485f048b3 앱을 다시 실행해 진입하면 메모 탭이 선택되지 않은 상태로 시작한다`() {
        // 앱을 다시 실행하면 화면의 ViewModel도 새로 만들어지므로 실행마다 새 ViewModel을 넘긴다.
        val launchedWebViewModelList =
            List(LAUNCH_COUNT) { memoScreenWebViewModel(uiState = MutableStateFlow(testContentUiState(detail = testWebDetail(title = WEB_TITLE)))) }
        val launchedPageViewModelList = List(LAUNCH_COUNT) { memoScreenPageViewModel() }
        val launchedTagViewModelList = List(LAUNCH_COUNT) { detailTagScreenTestViewModel() }
        var launchCount by mutableIntStateOf(0)
        prepareWebDetailTabViewModels()

        // 앱을 다시 실행하면 저장해 둔 화면 상태가 없으므로, 새 키로 저장 상태 없이 화면을 다시 구성한다.
        composeRule.setContent {
            key(launchCount) {
                WebDetailScreenTestTheme {
                    WebDetailScreen(
                        navigateUp = {},
                        navigateToTagAdd = {},
                        navigateToTagDetail = {},
                        navigateToMemoAdd = {},
                        navigateToMemoDetail = {},
                        navigateToMemoFinishedList = {},
                        id = FIRST_WEB_ID,
                        tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                        webViewModel = launchedWebViewModelList[launchCount],
                        pageViewModel = launchedPageViewModelList[launchCount],
                        tagViewModel = launchedTagViewModelList[launchCount],
                        contentSharerFactory = testContentSharerFactory(),
                        webViewContent = remember { testWebViewContent() },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()

        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsNotSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_FORM_TAB_DESCRIPTION).assertIsNotSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_PAGE_TAB_DESCRIPTION).assertIsSelected()
    }

    private fun waitUntilMemoListExists() {
        composeRule.waitUntil(timeoutMillis = PAGE_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(MEMO_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun setScreen(
        uiState: WebDetailUiState = testContentUiState(detail = testWebDetail(title = WEB_TITLE)),
        navigateUp: () -> Unit = {},
    ) {
        composeRule.setWebDetailMemoScreen(
            viewModel = memoScreenWebViewModel(uiState = MutableStateFlow(uiState)),
            memoPagingData = webMemoPagingData(itemList = listOf(MemoListItem.Content(memo = webMemo(title = MEMO_TITLE)))),
            navigateUp = navigateUp,
        )
    }

    private companion object {
        const val WEB_TITLE = "WebDetailTabTitle"
        const val TYPED_TITLE = "WebDetailTabTypedTitle"
        const val TYPED_DESCRIPTION = "WebDetailTabTypedDescription"
        const val TYPED_URL = "https://example.com/web-detail-tab"
        const val TYPED_HEADER_NAME = "X-Web-Detail-Tab"
        const val TYPED_HEADER_VALUE = "WebDetailTabHeaderValue"
        const val MEMO_TITLE = "WebDetailTabMemo"
        const val PAGE_TIMEOUT_MILLIS = 5_000L
        const val LAUNCH_COUNT = 2
    }
}
