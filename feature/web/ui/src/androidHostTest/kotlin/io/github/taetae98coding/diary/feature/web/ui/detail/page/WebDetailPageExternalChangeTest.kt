package io.github.taetae98coding.diary.feature.web.ui.detail.page

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.web.WebHeader
import io.github.taetae98coding.diary.feature.core.memo.EntityDetailMemoTab
import io.github.taetae98coding.diary.feature.web.ui.Res
import io.github.taetae98coding.diary.feature.web.ui.detail.WebDetailScaffold
import io.github.taetae98coding.diary.feature.web.ui.detail.WebDetailUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.rememberWebDetailScaffoldState
import io.github.taetae98coding.diary.feature.web.ui.detail.tab.WebDetailTab
import io.github.taetae98coding.diary.feature.web.ui.detail.testContentUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.testWebDetail
import io.github.taetae98coding.diary.feature.web.ui.detail.testWebViewContent
import io.github.taetae98coding.diary.feature.web.ui.detail.viewmode.WebDetailViewMode
import io.github.taetae98coding.diary.feature.web.ui.form.rememberWebDetailFormState
import io.github.taetae98coding.diary.feature.web.ui.web_detail_memo_empty_description
import io.github.taetae98coding.diary.feature.web.ui.web_detail_memo_empty_title
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import org.jetbrains.compose.resources.stringResource
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class WebDetailPageExternalChangeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `TC-7c727b40-2b54-4988-9a89-0629343f8fce URL 방식에서 다른 경로에서 URL과 요청 헤더가 바뀌면 웹 표시 수단이 새 URL을 연다`() {
        val initial = testContentUiState(detail = testWebDetail(url = INITIAL_URL))
        var uiState: WebDetailUiState by mutableStateOf(initial)
        composeRule.setContent {
            DiaryTheme {
                val state = rememberWebDetailScaffoldState(initialTab = WebDetailTab.PAGE, initialViewMode = WebDetailViewMode.URL)

                WebDetailScaffold(
                    onEvent = {},
                    state = state,
                    formState = rememberWebDetailFormState(initialDetail = initial.detail),
                    uiStateProvider = { uiState },
                    pageUiStateProvider = { WebDetailPageUiState.Loading },
                    onFormEvent = {},
                    onTagPickerEvent = {},
                    webViewContent = remember { testWebViewContent() },
                ) {
                    EntityDetailMemoTab(emptyTitle = stringResource(Res.string.web_detail_memo_empty_title), emptyDescription = stringResource(Res.string.web_detail_memo_empty_description), onEvent = {}, onMemoListEvent = {}, modifier = Modifier.fillMaxSize())
                }
            }
        }
        composeRule.waitForIdle()
        shadowOf(findWebView()).lastLoadedUrl shouldBe INITIAL_URL

        composeRule.runOnIdle {
            uiState = initial.copy(detail = initial.detail.copy(url = CHANGED_URL, headerList = initial.detail.headerList + WebHeader(name = "header-${Arb.string().next()}", value = Arb.string().next())))
        }
        composeRule.waitForIdle()

        shadowOf(findWebView()).lastLoadedUrl shouldBe CHANGED_URL
    }

    @Test
    fun `TC-65d715a6-48b8-4cb9-992e-0d7bb6b42725 수정으로 URL이 바뀌면 진행 상태 없이 새 주소를 연다`() {
        val initial = testContentUiState(detail = testWebDetail(url = INITIAL_URL))
        var uiState: WebDetailUiState by mutableStateOf(initial)
        composeRule.setContent {
            DiaryTheme {
                val state = rememberWebDetailScaffoldState(initialTab = WebDetailTab.PAGE, initialViewMode = WebDetailViewMode.URL)

                WebDetailScaffold(
                    onEvent = {},
                    state = state,
                    formState = rememberWebDetailFormState(initialDetail = initial.detail),
                    uiStateProvider = { uiState },
                    pageUiStateProvider = { WebDetailPageUiState.Loading },
                    onFormEvent = {},
                    onTagPickerEvent = {},
                    webViewContent = remember { testWebViewContent() },
                ) {
                    EntityDetailMemoTab(emptyTitle = stringResource(Res.string.web_detail_memo_empty_title), emptyDescription = stringResource(Res.string.web_detail_memo_empty_description), onEvent = {}, onMemoListEvent = {}, modifier = Modifier.fillMaxSize())
                }
            }
        }
        composeRule.waitForIdle()
        shadowOf(findWebView()).lastLoadedUrl shouldBe INITIAL_URL

        composeRule.runOnIdle { uiState = initial.copy(detail = initial.detail.copy(url = CHANGED_URL)) }
        composeRule.waitForIdle()

        shadowOf(findWebView()).lastLoadedUrl shouldBe CHANGED_URL
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }

    @Test
    fun `TC-8e6cfe9b-b844-467e-8d6b-5706ed948407 URL 방식에서 저장된 요청 헤더만 바뀌면 웹 표시 수단은 문서 안에서 이동한 주소를 유지한다`() {
        val initial = testContentUiState(detail = testWebDetail(url = INITIAL_URL))
        var uiState: WebDetailUiState by mutableStateOf(initial)
        composeRule.setContent {
            DiaryTheme {
                val state = rememberWebDetailScaffoldState(initialTab = WebDetailTab.PAGE, initialViewMode = WebDetailViewMode.URL)

                WebDetailScaffold(
                    onEvent = {},
                    state = state,
                    formState = rememberWebDetailFormState(initialDetail = initial.detail),
                    uiStateProvider = { uiState },
                    pageUiStateProvider = { WebDetailPageUiState.Loading },
                    onFormEvent = {},
                    onTagPickerEvent = {},
                    webViewContent = remember { testWebViewContent() },
                ) {
                    EntityDetailMemoTab(emptyTitle = stringResource(Res.string.web_detail_memo_empty_title), emptyDescription = stringResource(Res.string.web_detail_memo_empty_description), onEvent = {}, onMemoListEvent = {}, modifier = Modifier.fillMaxSize())
                }
            }
        }
        composeRule.waitForIdle()
        val webView = findWebView()
        // 문서 안의 링크 이동은 앱을 거치지 않고 웹 표시 수단 안에서 일어나므로, 웹 표시 수단을 직접 다른 주소로 옮긴다.
        composeRule.runOnUiThread { webView.loadUrl(NAVIGATED_URL) }
        composeRule.waitForIdle()
        shadowOf(webView).lastLoadedUrl shouldBe NAVIGATED_URL

        composeRule.runOnIdle {
            uiState = initial.copy(detail = initial.detail.copy(headerList = initial.detail.headerList + WebHeader(name = "header-${Arb.string().next()}", value = Arb.string().next())))
        }
        composeRule.waitForIdle()

        findWebView() shouldBeSameInstanceAs webView
        shadowOf(findWebView()).lastLoadedUrl shouldBe NAVIGATED_URL
    }

    private fun findWebView(): WebView =
        composeRule.activity.window.decorView
            .findWebView()
            .shouldNotBeNull()

    private fun View.findWebView(): WebView? =
        when (this) {
            is WebView -> this
            is ViewGroup -> (0 until childCount).firstNotNullOfOrNull { index -> getChildAt(index).findWebView() }
            else -> null
        }

    private companion object {
        const val INITIAL_URL = "https://developer.android.com/"
        const val CHANGED_URL = "https://kotlinlang.org/"
        const val NAVIGATED_URL = "https://github.com/"
    }
}
