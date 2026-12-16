package io.github.taetae98coding.diary.feature.web.ui.detail.page

import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.core.model.web.WebPage
import io.github.taetae98coding.diary.core.webcookie.api.WebViewVisitedUrlRegistry

private const val MIME_TYPE = "text/html"
private const val ENCODING = "UTF-8"

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<WebViewContent>())
internal class AndroidWebViewContent(
    private val visitedUrlRegistry: WebViewVisitedUrlRegistry,
) : WebViewContent {
    @Composable
    override fun UrlContent(
        url: String,
        onOtherAppUrl: (String) -> Unit,
        modifier: Modifier,
    ) {
        UrlWebView(
            url = url,
            onOtherAppUrl = onOtherAppUrl,
            visitedUrlRegistry = visitedUrlRegistry,
            modifier = modifier,
        )
    }

    @Composable
    override fun PageContent(
        page: WebPage,
        onOtherAppUrl: (String) -> Unit,
        modifier: Modifier,
    ) {
        PageWebView(
            page = page,
            onOtherAppUrl = onOtherAppUrl,
            visitedUrlRegistry = visitedUrlRegistry,
            modifier = modifier,
        )
    }
}

@Composable
private fun UrlWebView(
    url: String,
    onOtherAppUrl: (String) -> Unit,
    visitedUrlRegistry: WebViewVisitedUrlRegistry,
    modifier: Modifier,
) {
    val latestOnOtherAppUrl by rememberUpdatedState(onOtherAppUrl)

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient =
                    WebDetailWebViewClient(
                        onOtherAppUrl = { otherAppUrl -> latestOnOtherAppUrl(otherAppUrl) },
                        visitedUrlRegistry = visitedUrlRegistry,
                    )
            }
        },
        modifier = modifier.testTag(WEB_VIEW_TEST_TAG),
        update = { webView ->
            visitedUrlRegistry.record(url = url)
            webView.loadUrl(url)
        },
    )
}

@Composable
private fun PageWebView(
    page: WebPage,
    onOtherAppUrl: (String) -> Unit,
    visitedUrlRegistry: WebViewVisitedUrlRegistry,
    modifier: Modifier,
) {
    val latestOnOtherAppUrl by rememberUpdatedState(onOtherAppUrl)

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient =
                    WebDetailWebViewClient(
                        onOtherAppUrl = { otherAppUrl -> latestOnOtherAppUrl(otherAppUrl) },
                        visitedUrlRegistry = visitedUrlRegistry,
                    )
            }
        },
        modifier = modifier.testTag(WEB_VIEW_TEST_TAG),
        update = { webView ->
            visitedUrlRegistry.record(url = page.baseUrl)
            webView.loadDataWithBaseURL(page.baseUrl, page.body, MIME_TYPE, ENCODING, null)
        },
    )
}

// 처리기가 없으면 WebView는 모든 링크와 주소 안내를 다른 앱으로 넘기고, 처리기만 두면 웹이 아닌 주소도 WebView 안에서 열려다 오류 화면을 그린다.
// 그래서 웹 주소는 WebView 안에서 열고, 웹 표시 수단이 열 수 없는 주소만 가로채 넘긴다.
// Android WebView는 세션 쿠키를 주소 하나씩만 읽을 수 있어, 최상위 페이지로 여는 웹 주소를 쿠키 확인 목록에 남긴다.
// 옮겨 가는 중간 주소는 이동 판정에서, 이동을 마친 주소는 방문 기록 갱신에서 받는다.
internal class WebDetailWebViewClient(
    private val onOtherAppUrl: (String) -> Unit,
    private val visitedUrlRegistry: WebViewVisitedUrlRegistry,
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest,
    ): Boolean {
        val url = request.url.toString()

        if (!url.opensInOtherApp()) {
            if (request.isForMainFrame) recordPageUrl(url = url)
            return false
        }

        onOtherAppUrl(url)
        return true
    }

    override fun doUpdateVisitedHistory(
        view: WebView,
        url: String,
        isReload: Boolean,
    ) {
        recordPageUrl(url = url)
    }

    private fun recordPageUrl(url: String) {
        if (url.isWebUrl()) {
            visitedUrlRegistry.record(url = url)
        }
    }
}
