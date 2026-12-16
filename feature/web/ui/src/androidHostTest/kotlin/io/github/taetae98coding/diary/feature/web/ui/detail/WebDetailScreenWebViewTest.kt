package io.github.taetae98coding.diary.feature.web.ui.detail

import android.content.ActivityNotFoundException
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.core.model.web.WebDetail
import io.github.taetae98coding.diary.core.model.web.WebHeader
import io.github.taetae98coding.diary.core.model.web.WebPage
import io.github.taetae98coding.diary.core.testing.web.webPage
import io.github.taetae98coding.diary.core.webcookie.api.WebViewVisitedUrlRegistry
import io.github.taetae98coding.diary.domain.web.usecase.FetchWebPageUseCase
import io.github.taetae98coding.diary.domain.web.usecase.FindWebUseCase
import io.github.taetae98coding.diary.feature.web.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.web.ui.add.detailTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.page.AndroidWebViewContent
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebDetailPageUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebDetailPageViewModel
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.positiveLong
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class WebDetailScreenWebViewTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val visitedUrlRegistry = mockk<WebViewVisitedUrlRegistry>(relaxUnitFun = true)

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-bf42a2a8-5753-490b-8398-15339b3e2d41 URL 방식에서는 저장된 URL만 넘기고 요청 헤더는 넘기지 않는다`() {
        val detail = testWebDetail(headerList = List(HEADER_COUNT) { testWebHeader() })

        setWebDetailScreen(webViewModel = webViewModel(detail = detail))

        val webView = findWebViewList().single()
        shadowOf(webView).lastLoadedUrl shouldBe detail.url
        shadowOf(webView).lastAdditionalHttpHeaders.orEmpty() shouldBe emptyMap()
    }

    @Test
    fun `TC-73bd7b0a-5095-4950-a2da-08208ce8a52d 응답 본문은 응답을 받은 주소를 기준 주소로 넘긴다`() {
        val detail = testWebDetail(headerList = List(HEADER_COUNT) { testWebHeader() })
        val page = Arb.webPage().next()
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase(page = page)),
        )

        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)

        // 상대 경로 해석과 그 리소스 요청은 웹 표시 수단이 하므로, 웹 표시 수단에 넘긴 기준 주소와 헤더로 판정한다.
        val webView = awaitPageWebView(page = page)
        shadowOf(webView).lastLoadDataWithBaseURL?.baseUrl shouldBe page.baseUrl
    }

    @Test
    fun `TC-e58626cc-51a7-46d4-a321-aa44352da423 응답 본문은 스크립트를 실행하는 웹 표시 수단에 넘긴다`() {
        val detail = testWebDetail(headerList = List(HEADER_COUNT) { testWebHeader() })
        val page = Arb.webPage().next()
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase(page = page)),
        )

        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)

        // 스크립트 실행은 웹 표시 수단이 하므로, 웹 표시 수단의 스크립트 실행 설정으로 판정한다.
        val webView = awaitPageWebView(page = page)
        webView.settings.javaScriptEnabled shouldBe true
    }

    @Test
    fun `TC-380d3e51-3d4e-49ac-b30a-f4630976ee49 URL 방식의 웹 표시 수단은 웹 링크 이동을 그 안에서 연다`() {
        setWebDetailScreen(webViewModel = webViewModel(detail = testWebDetail()))

        val webView = findWebViewList().single()
        shadowOf(webView).webViewClient.shouldNotBeNull().shouldOverrideUrlLoading(webView, navigatedRequest()) shouldBe false
    }

    @Test
    fun `TC-380d3e51-3d4e-49ac-b30a-f4630976ee49 응답 본문 방식의 웹 표시 수단은 웹 링크 이동을 그 안에서 연다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase(page = page)),
        )

        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)

        val webView = awaitPageWebView(page = page)
        shadowOf(webView).webViewClient.shouldNotBeNull().shouldOverrideUrlLoading(webView, navigatedRequest()) shouldBe false
    }

    @Test
    fun `TC-dd029d75-2d62-4ae8-bc53-f49b3b4f6d6e URL 방식의 웹 표시 수단은 웹이 아닌 주소를 그 안에서 열지 않고 기기가 주소를 여는 방법으로 넘긴다`() {
        val uriHandler = mockk<UriHandler>(relaxed = true)
        setWebDetailScreen(webViewModel = webViewModel(detail = testWebDetail()), uriHandler = uriHandler)

        assertOtherAppUrlHandedOver(webView = findWebViewList().single(), uriHandler = uriHandler)
    }

    @Test
    fun `TC-dd029d75-2d62-4ae8-bc53-f49b3b4f6d6e 응답 본문 방식의 웹 표시 수단은 웹이 아닌 주소를 그 안에서 열지 않고 기기가 주소를 여는 방법으로 넘긴다`() {
        val uriHandler = mockk<UriHandler>(relaxed = true)
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase(page = page)),
            uriHandler = uriHandler,
        )
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)

        assertOtherAppUrlHandedOver(webView = awaitPageWebView(page = page), uriHandler = uriHandler)
    }

    @Test
    fun `TC-bdd3cd2c-5a43-4787-986f-22967ecaadb7 URL 방식에서 웹이 아닌 주소를 받을 앱이 없으면 웹 페이지를 유지하고 링크를 열지 못했다고 알린다`() {
        val uriHandler = unopenableUriHandler()
        setWebDetailScreen(webViewModel = webViewModel(detail = testWebDetail()), uriHandler = uriHandler)

        assertOtherAppUrlOpenFailed(webView = findWebViewList().single(), uriHandler = uriHandler)
    }

    @Test
    fun `TC-bdd3cd2c-5a43-4787-986f-22967ecaadb7 응답 본문 방식에서 웹이 아닌 주소를 받을 앱이 없으면 웹 페이지를 유지하고 링크를 열지 못했다고 알린다`() {
        val uriHandler = unopenableUriHandler()
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase(page = page)),
            uriHandler = uriHandler,
        )
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)

        assertOtherAppUrlOpenFailed(webView = awaitPageWebView(page = page), uriHandler = uriHandler)
    }

    @Test
    fun `TC-611702e5-253a-44e1-8463-36df5c6e072c URL 방식에서는 저장된 URL과 옮겨 간 페이지의 주소를 세션 쿠키를 확인할 주소로 남긴다`() {
        val detail = testWebDetail()
        setWebDetailScreen(webViewModel = webViewModel(detail = detail))
        val webView = findWebViewList().single()
        val webViewClient = shadowOf(webView).webViewClient.shouldNotBeNull()
        val linkedUrl = testPageUrl()
        val redirectedUrl = testPageUrl()
        val otherAppUrl = "tel:+${Arb.positiveLong().next()}"

        webViewClient.doUpdateVisitedHistory(webView, linkedUrl, false)
        webViewClient.shouldOverrideUrlLoading(webView, redirectRequest(target = redirectedUrl)) shouldBe false
        webViewClient.shouldOverrideUrlLoading(webView, redirectRequest(target = otherAppUrl)) shouldBe true
        composeRule.waitForIdle()

        verify {
            visitedUrlRegistry.record(url = detail.url)
            visitedUrlRegistry.record(url = linkedUrl)
            visitedUrlRegistry.record(url = redirectedUrl)
        }
        verify(exactly = 0) { visitedUrlRegistry.record(url = otherAppUrl) }
    }

    @Test
    fun `TC-611702e5-253a-44e1-8463-36df5c6e072c 응답 본문 방식에서는 응답을 받은 주소와 옮겨 간 페이지의 주소를 세션 쿠키를 확인할 주소로 남긴다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase(page = page)),
        )
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        val webView = awaitPageWebView(page = page)
        val linkedUrl = testPageUrl()

        shadowOf(webView).webViewClient.shouldNotBeNull().doUpdateVisitedHistory(webView, linkedUrl, false)

        verify {
            visitedUrlRegistry.record(url = page.baseUrl)
            visitedUrlRegistry.record(url = linkedUrl)
        }
    }

    @Test
    fun `TC-2ce03775-17d3-41df-b21b-86d3a92eb8eb 웹 페이지 안에서 이동해도 외부로 여는 주소는 저장된 URL이다`() {
        val detail = testWebDetail()
        val uriHandler = mockk<UriHandler>(relaxed = true)
        setWebDetailScreen(webViewModel = webViewModel(detail = detail), uriHandler = uriHandler)
        val webView = findWebViewList().single()

        // 문서 안의 링크를 따라가는 이동은 앱을 거치지 않고 웹 표시 수단 안에서 일어나므로, 웹 표시 수단을 직접 다른 주소로 옮긴다.
        composeRule.runOnUiThread { webView.loadUrl(NAVIGATED_URL) }
        composeRule.waitForIdle()
        shadowOf(webView).lastLoadedUrl shouldBe NAVIGATED_URL

        composeRule.onNodeWithContentDescription(DEFAULT_OPEN_IN_NEW_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { uriHandler.openUri(detail.url) }
        verify(exactly = 0) { uriHandler.openUri(NAVIGATED_URL) }
    }

    @Test
    fun `TC-bfc3e32b-068c-476e-b1db-204c02ba8aac 앱을 다시 실행해 진입하면 URL 방식으로 시작하고 이전에 받은 본문을 복원하지 않는다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        // 앱을 다시 실행하면 화면의 ViewModel도 새로 만들어지므로, 실행마다 새 ViewModel을 넘긴다.
        val launchedWebViewModelList = List(LAUNCH_COUNT) { webViewModel(detail = detail) }
        val launchedPageViewModelList =
            listOf(
                memoScreenPageViewModel(pageUiState = WebDetailPageUiState.Content(page = page)),
                memoScreenPageViewModel(),
            )
        var launchCount by mutableIntStateOf(0)

        // 앱을 다시 실행하면 저장해 둔 화면 상태가 없으므로, 새 키로 저장 상태 없이 화면을 다시 구성한다.
        composeRule.setContent {
            key(launchCount) {
                WebDetailScreenUnderTest(
                    webViewModel = launchedWebViewModelList[launchCount],
                    pageViewModel = launchedPageViewModelList[launchCount],
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        findWebViewList().any { webView -> shadowOf(webView).lastLoadDataWithBaseURL?.data == page.body } shouldBe true

        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_URL_VIEW_MODE_LABEL).assertExists()
        val webView = findWebViewList().single()
        shadowOf(webView).lastLoadedUrl shouldBe detail.url
        shadowOf(webView).lastLoadDataWithBaseURL shouldBe null
        verify(exactly = 0) { launchedPageViewModelList[1].load() }
    }

    @Test
    fun `TC-f25eea61-c106-4e88-abf1-1ffd75cfba49 URL 방식에서 화면이 재생성되면 저장된 URL을 처음부터 다시 연다`() {
        val detail = testWebDetail()
        val fetchWebPageUseCase = fetchWebPageUseCase(page = Arb.webPage().next())
        val webViewModel = webViewModel(detail = detail)
        val pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { WebDetailScreenUnderTest(webViewModel = webViewModel, pageViewModel = pageViewModel) }
        composeRule.waitForIdle()
        val webView = findWebViewList().single()
        moveInsideDocument(webView = webView)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        val redrawnWebView = findWebViewList().single()
        assertRedrawnFromStart(previous = webView, redrawn = redrawnWebView)
        shadowOf(redrawnWebView).lastLoadedUrl shouldBe detail.url
        coVerify(exactly = 0) { fetchWebPageUseCase(parameter = any()) }
    }

    @Test
    fun `TC-a2c71837-5d51-4d47-986b-1aeffc65e620 TC-f25eea61-c106-4e88-abf1-1ffd75cfba49 응답 본문 방식에서 재생성되면 받은 본문을 요청 없이 다시 그린다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        val fetchWebPageUseCase = fetchWebPageUseCase(page = page)
        val webViewModel = webViewModel(detail = detail)
        val pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { WebDetailScreenUnderTest(webViewModel = webViewModel, pageViewModel = pageViewModel) }
        composeRule.waitForIdle()
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        val webView = awaitPageWebView(page = page)
        moveInsideDocument(webView = webView)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        val redrawnWebView = awaitPageWebView(page = page)
        assertRedrawnFromStart(previous = webView, redrawn = redrawnWebView)
        shadowOf(redrawnWebView).lastLoadedUrl shouldBe null
        coVerify(exactly = 1) { fetchWebPageUseCase(parameter = any()) }
    }

    @Test
    fun `TC-14f16d67-3917-4aa8-9f7a-86c3f73f7a17 URL 방식에서 다른 탭에 다녀오면 저장된 URL을 처음부터 다시 연다`() {
        val detail = testWebDetail()
        val fetchWebPageUseCase = fetchWebPageUseCase(page = Arb.webPage().next())
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase),
        )
        val webView = findWebViewList().single()
        moveInsideDocument(webView = webView)

        composeRule.selectFormTab()
        composeRule.selectPageTab()

        val redrawnWebView = findWebViewList().single()
        assertRedrawnFromStart(previous = webView, redrawn = redrawnWebView)
        shadowOf(redrawnWebView).lastLoadedUrl shouldBe detail.url
        coVerify(exactly = 0) { fetchWebPageUseCase(parameter = any()) }
    }

    @Test
    fun `TC-14f16d67-3917-4aa8-9f7a-86c3f73f7a17 응답 본문 방식에서 다른 탭에 다녀오면 이미 받은 응답 본문을 처음부터 다시 그린다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        val fetchWebPageUseCase = fetchWebPageUseCase(page = page)
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase),
        )
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        val webView = awaitPageWebView(page = page)
        moveInsideDocument(webView = webView)

        composeRule.selectFormTab()
        composeRule.selectPageTab()

        val redrawnWebView = awaitPageWebView(page = page)
        assertRedrawnFromStart(previous = webView, redrawn = redrawnWebView)
        shadowOf(redrawnWebView).lastLoadedUrl shouldBe null
        coVerify(exactly = 1) { fetchWebPageUseCase(parameter = any()) }
    }

    @Test
    fun `TC-33f0130f-dc24-45c3-8e9b-2d0e9eb93202 불러오는 도중 URL 방식으로 바꾸면 URL 방식으로 표시하고 응답을 받은 뒤 돌아오면 그 결과를 보여 준다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        val response = CompletableDeferred<Result<WebPage>>()
        val fetchWebPageUseCase = mockk<FetchWebPageUseCase>()
        coEvery { fetchWebPageUseCase(parameter = any()) } coAnswers { response.await() }
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase),
        )

        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        isProgressShown() shouldBe true

        composeRule.selectViewMode(label = DEFAULT_URL_VIEW_MODE_LABEL)
        isProgressShown() shouldBe false
        shadowOf(findWebViewList().single()).lastLoadedUrl shouldBe detail.url

        composeRule.runOnIdle { response.complete(Result.success(page)) }
        composeRule.waitForIdle()
        shadowOf(findWebViewList().single()).lastLoadedUrl shouldBe detail.url

        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)

        awaitPageWebView(page = page)
        isProgressShown() shouldBe false
        coVerify(exactly = 1) { fetchWebPageUseCase(parameter = any()) }
    }

    @Test
    fun `TC-44066812-528e-4f8c-9740-8d9fa9d9eb7d 불러오기에 실패한 뒤 URL 방식에서 응답 본문 방식으로 돌아오면 다시 불러온다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        val fetchWebPageUseCase = mockk<FetchWebPageUseCase>()
        coEvery { fetchWebPageUseCase(parameter = any()) } returnsMany
            listOf(Result.failure(IllegalStateException("fetch failed")), Result.success(page))
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase),
        )

        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        composeRule.onNodeWithText(PAGE_FAILURE_TITLE).assertExists()

        composeRule.selectViewMode(label = DEFAULT_URL_VIEW_MODE_LABEL)
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)

        awaitPageWebView(page = page)
        composeRule.onNodeWithText(PAGE_FAILURE_TITLE).assertDoesNotExist()
        coVerify(exactly = 2) { fetchWebPageUseCase(parameter = any()) }
    }

    @Test
    fun `TC-8b030e9d-b400-494a-b80d-348edf2757f5 백그라운드에 다녀와도 메모 탭과 응답 본문 방식이 남고 다시 불러오지 않는다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        val fetchWebPageUseCase = fetchWebPageUseCase(page = page)
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase),
        )
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        awaitPageWebView(page = page)
        composeRule.selectWebDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        moveToBackgroundAndReturn()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.selectPageTab()
        composeRule.onNodeWithText(DEFAULT_RESPONSE_VIEW_MODE_LABEL).assertExists()
        awaitPageWebView(page = page)
        coVerify(exactly = 1) { fetchWebPageUseCase(parameter = any()) }
    }

    @Test
    fun `TC-e333289f-8521-41ea-94ff-49ed92c2a9d5 앱 밖에서 열고 돌아와도 보던 상태를 그대로 이어서 본다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        val fetchWebPageUseCase = fetchWebPageUseCase(page = page)
        val uriHandler = mockk<UriHandler>(relaxed = true)
        setWebDetailScreen(
            webViewModel = webViewModel(detail = detail),
            pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase),
            uriHandler = uriHandler,
        )
        composeRule.selectFormTab()
        composeRule.titleInput().performTextReplacement(TYPED_TITLE)
        composeRule.selectPageTab()
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        val webView = awaitPageWebView(page = page)

        composeRule.onNodeWithContentDescription(DEFAULT_OPEN_IN_NEW_DESCRIPTION).performClick()
        moveToBackgroundAndReturn()

        verify(exactly = 1) { uriHandler.openUri(detail.url) }
        composeRule.onNodeWithText(DEFAULT_RESPONSE_VIEW_MODE_LABEL).assertExists()
        awaitPageWebView(page = page) shouldBeSameInstanceAs webView
        coVerify(exactly = 1) { fetchWebPageUseCase(parameter = any()) }
        composeRule.selectFormTab()
        composeRule.titleInput().assert(hasText(TYPED_TITLE))
    }

    private fun moveToBackgroundAndReturn() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
    }

    private fun isProgressShown(): Boolean =
        composeRule
            .onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .fetchSemanticsNodes()
            .isNotEmpty()

    @Test
    fun `TC-fb21c40f-c1a9-4078-9f88-e6ff80f9140e URL 방식은 창 너비가 바뀌어도 다시 그리지 않는다`() {
        val detail = testWebDetail()
        val containerSize = setResizableWebDetailScreen(webViewModel = webViewModel(detail = detail))
        val webView = findWebViewList().single()
        moveInsideDocument(webView = webView)

        assertKeptAcrossWidths(webView = webView, containerSize = containerSize)
    }

    @Test
    fun `TC-fb21c40f-c1a9-4078-9f88-e6ff80f9140e 응답 본문 방식은 창 너비가 바뀌어도 다시 그리지 않는다`() {
        val detail = testWebDetail()
        val page = Arb.webPage().next()
        val containerSize =
            setResizableWebDetailScreen(
                webViewModel = webViewModel(detail = detail),
                pageViewModel = pageViewModel(detail = detail, fetchWebPageUseCase = fetchWebPageUseCase(page = page)),
            )
        composeRule.selectViewMode(label = DEFAULT_RESPONSE_VIEW_MODE_LABEL)
        val webView = awaitPageWebView(page = page)
        moveInsideDocument(webView = webView)

        assertKeptAcrossWidths(webView = webView, containerSize = containerSize)
    }

    private fun assertKeptAcrossWidths(
        webView: WebView,
        containerSize: MutableState<IntSize>,
    ) {
        // 응답 본문을 다시 넘기면 새 기록이 남으므로, 바뀌기 전의 기록과 같은지로 다시 그리지 않았는지 판정한다.
        val loadedPage = shadowOf(webView).lastLoadDataWithBaseURL

        listOf(EXPANDED_WINDOW_SIZE, COMPACT_WINDOW_SIZE).forEach { size ->
            composeRule.runOnIdle { containerSize.value = size }
            composeRule.waitForIdle()

            findWebViewList().single() shouldBeSameInstanceAs webView
            webView.scrollY shouldBe SCROLLED_Y
            shadowOf(webView).lastLoadedUrl shouldBe NAVIGATED_URL
            shadowOf(webView).lastLoadDataWithBaseURL shouldBeSameInstanceAs loadedPage
        }
    }

    private fun setResizableWebDetailScreen(
        webViewModel: WebDetailViewModel,
        pageViewModel: WebDetailPageViewModel = memoScreenPageViewModel(),
    ): MutableState<IntSize> {
        val containerSize = mutableStateOf(COMPACT_WINDOW_SIZE)
        val windowInfo = mockk<WindowInfo>()
        every { windowInfo.containerSize } answers { containerSize.value }
        every { windowInfo.isWindowFocused } returns true

        composeRule.setContent {
            CompositionLocalProvider(LocalWindowInfo provides windowInfo) {
                WebDetailScreenUnderTest(webViewModel = webViewModel, pageViewModel = pageViewModel)
            }
        }
        composeRule.waitForIdle()

        return containerSize
    }

    // 문서 안의 링크 이동과 스크롤은 앱을 거치지 않고 웹 표시 수단 안에서 일어나므로, 웹 표시 수단을 직접 다른 주소로 옮기고 스크롤한다.
    private fun moveInsideDocument(webView: WebView) {
        composeRule.runOnUiThread {
            webView.loadUrl(NAVIGATED_URL)
            webView.scrollTo(0, SCROLLED_Y)
        }
        composeRule.waitForIdle()

        shadowOf(webView).lastLoadedUrl shouldBe NAVIGATED_URL
        webView.scrollY shouldBe SCROLLED_Y
    }

    // 웹 표시 수단을 새로 만들어 그려야 스크롤 위치와 문서 안의 이동이 남지 않는다.
    private fun assertRedrawnFromStart(
        previous: WebView,
        redrawn: WebView,
    ) {
        redrawn shouldNotBeSameInstanceAs previous
        redrawn.scrollY shouldBe 0
    }

    private fun awaitPageWebView(page: WebPage): WebView {
        composeRule.waitUntil(timeoutMillis = PAGE_TIMEOUT_MILLIS) { findWebViewList().any { webView -> webView.isShowing(page = page) } }
        return findWebViewList().single { webView -> webView.isShowing(page = page) }
    }

    // Android의 UriHandler는 받을 앱이 없는 주소를 예외로 알린다.
    private fun unopenableUriHandler(): UriHandler = mockk { every { openUri(any()) } throws ActivityNotFoundException() }

    private fun navigatedRequest(): WebResourceRequest = request(target = NAVIGATED_URL)

    private fun request(target: String): WebResourceRequest = mockk(relaxed = true) { every { url } returns Uri.parse(target) }

    private fun redirectRequest(target: String): WebResourceRequest =
        mockk(relaxed = true) {
            every { url } returns Uri.parse(target)
            every { isForMainFrame } returns true
            every { isRedirect } returns true
        }

    private fun testPageUrl(): String = "https://${Arb.kotlinUuid().next().toHexString()}.example.com/page"

    private fun assertOtherAppUrlHandedOver(
        webView: WebView,
        uriHandler: UriHandler,
    ) {
        val number = Arb.positiveLong().next()
        val otherAppUrlList = listOf("tel:+$number", "mailto:user-$number@example.com", "diaryapp$number://open")

        openInPage(webView = webView, urlList = otherAppUrlList)

        otherAppUrlList.forEach { url -> verify(exactly = 1) { uriHandler.openUri(url) } }
        composeRule.onNodeWithText(OPEN_FAILED_MESSAGE).assertDoesNotExist()
    }

    private fun assertOtherAppUrlOpenFailed(
        webView: WebView,
        uriHandler: UriHandler,
    ) {
        val number = Arb.positiveLong().next()

        listOf("tel:+$number", "intent://open/$number#Intent;scheme=diaryapp;end").forEach { url ->
            openInPage(webView = webView, urlList = listOf(url))

            verify(exactly = 1) { uriHandler.openUri(url) }
            composeRule.onNodeWithText(OPEN_FAILED_MESSAGE).assertExists()

            // 다음 주소의 안내가 새로 표시되는지 가리려고, 앞 안내가 사라질 때까지 시간을 보낸다.
            composeRule.mainClock.advanceTimeBy(SNACKBAR_DISMISS_MILLIS)
            composeRule.waitForIdle()
            composeRule.onNodeWithText(OPEN_FAILED_MESSAGE).assertDoesNotExist()
        }
    }

    // 다른 앱으로 넘긴 주소는 웹 페이지 영역에서 열리지 않으므로, 웹뷰가 보던 페이지를 그대로 두는지 함께 본다.
    private fun openInPage(
        webView: WebView,
        urlList: List<String>,
    ) {
        val loadedUrl = shadowOf(webView).lastLoadedUrl
        val loadedPage = shadowOf(webView).lastLoadDataWithBaseURL
        val webViewClient = shadowOf(webView).webViewClient.shouldNotBeNull()

        urlList.forEach { url -> webViewClient.shouldOverrideUrlLoading(webView, request(target = url)) shouldBe true }
        composeRule.waitForIdle()

        findWebViewList().single() shouldBeSameInstanceAs webView
        shadowOf(webView).lastLoadedUrl shouldBe loadedUrl
        shadowOf(webView).lastLoadDataWithBaseURL shouldBe loadedPage
    }

    private fun WebView.isShowing(page: WebPage): Boolean = shadowOf(this).lastLoadDataWithBaseURL?.data == page.body

    private fun setWebDetailScreen(
        webViewModel: WebDetailViewModel,
        pageViewModel: WebDetailPageViewModel = memoScreenPageViewModel(),
        uriHandler: UriHandler = mockk(relaxed = true),
    ) {
        composeRule.setContent {
            WebDetailScreenUnderTest(
                webViewModel = webViewModel,
                pageViewModel = pageViewModel,
                uriHandler = uriHandler,
            )
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun WebDetailScreenUnderTest(
        webViewModel: WebDetailViewModel,
        pageViewModel: WebDetailPageViewModel,
        uriHandler: UriHandler = mockk(relaxed = true),
    ) {
        WebDetailScreenTestTheme {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WebDetailScreen(
                    navigateUp = {},
                    navigateToTagAdd = {},
                    navigateToTagDetail = {},
                    navigateToMemoAdd = {},
                    navigateToMemoDetail = {},
                    navigateToMemoFinishedList = {},
                    id = FIRST_WEB_ID,
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    webViewModel = webViewModel,
                    pageViewModel = pageViewModel,
                    tagViewModel = detailTagScreenTestViewModel(),
                    contentSharerFactory = testContentSharerFactory(),
                    webViewContent = AndroidWebViewContent(visitedUrlRegistry = visitedUrlRegistry),
                )
            }
        }
    }

    private fun findWebViewList(): List<WebView> =
        composeRule.activity.window.decorView
            .webViewList()

    private fun View.webViewList(): List<WebView> =
        when (this) {
            is WebView -> listOf(this)
            is ViewGroup -> (0 until childCount).flatMap { index -> getChildAt(index).webViewList() }
            else -> emptyList()
        }

    private companion object {
        const val HEADER_COUNT = 2
        const val LAUNCH_COUNT = 2
        const val NAVIGATED_URL = "https://kotlinlang.org/"
        const val OPEN_FAILED_MESSAGE = "Couldn't open the link."
        const val SNACKBAR_DISMISS_MILLIS = 10_000L
        val COMPACT_WINDOW_SIZE = IntSize(width = 400, height = 800)
        val EXPANDED_WINDOW_SIZE = IntSize(width = 2_000, height = 800)
        const val SCROLLED_Y = 480
        const val PAGE_TIMEOUT_MILLIS = 5_000L
        const val PAGE_FAILURE_TITLE = "Unable to load the web page"
        const val TYPED_TITLE = "WebDetailWebViewTypedTitle"

        fun webViewModel(detail: WebDetail): WebDetailViewModel = memoScreenWebViewModel(uiState = MutableStateFlow(testContentUiState(detail = detail)))

        fun fetchWebPageUseCase(page: WebPage): FetchWebPageUseCase {
            val useCase = mockk<FetchWebPageUseCase>()
            coEvery { useCase(parameter = any()) } returns Result.success(page)
            return useCase
        }

        // 웹 페이지 요청이 몇 번 일어났는지를 요청 경계에서 세도록, 불러오기 상태는 실제 ViewModel이 들고 요청만 대역으로 둔다.
        fun pageViewModel(
            detail: WebDetail,
            fetchWebPageUseCase: FetchWebPageUseCase,
        ): WebDetailPageViewModel {
            val web =
                Web(
                    id = FIRST_WEB_ID,
                    detail = detail,
                    isDeleted = false,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )
            val findWebUseCase = mockk<FindWebUseCase>()
            every { findWebUseCase(parameter = FIRST_WEB_ID) } returns flowOf<Result<Web?>>(Result.success(web))

            return WebDetailPageViewModel(
                id = FIRST_WEB_ID,
                findWebUseCase = findWebUseCase,
                fetchWebPageUseCase = fetchWebPageUseCase,
            )
        }

        fun testWebHeader(): WebHeader = WebHeader(name = "header-${Arb.string().next()}", value = Arb.string().next())
    }
}
