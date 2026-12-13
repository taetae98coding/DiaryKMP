package io.github.taetae98coding.diary.feature.web.ui.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.UIKitView
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.core.model.web.WebPage
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.darwin.NSObject

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<WebViewContent>())
internal class IosWebViewContent : WebViewContent {
    @Composable
    override fun UrlContent(
        url: String,
        onOtherAppUrl: (String) -> Unit,
        modifier: Modifier,
    ) {
        UrlWebView(
            url = url,
            onOtherAppUrl = onOtherAppUrl,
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
            modifier = modifier,
        )
    }
}

@Composable
private fun UrlWebView(
    url: String,
    onOtherAppUrl: (String) -> Unit,
    modifier: Modifier,
) {
    val navigationDelegate = rememberOtherAppUrlNavigationDelegate(onOtherAppUrl = onOtherAppUrl)

    UIKitView(
        factory = { WKWebView().apply { this.navigationDelegate = navigationDelegate } },
        modifier = modifier.testTag(WEB_VIEW_TEST_TAG),
        update = { webView ->
            NSURL.URLWithString(url)?.let { nsUrl -> webView.loadRequest(NSURLRequest.requestWithURL(nsUrl)) }
        },
    )
}

@Composable
private fun PageWebView(
    page: WebPage,
    onOtherAppUrl: (String) -> Unit,
    modifier: Modifier,
) {
    val navigationDelegate = rememberOtherAppUrlNavigationDelegate(onOtherAppUrl = onOtherAppUrl)

    UIKitView(
        factory = { WKWebView().apply { this.navigationDelegate = navigationDelegate } },
        modifier = modifier.testTag(WEB_VIEW_TEST_TAG),
        update = { webView ->
            webView.loadHTMLString(page.body, NSURL.URLWithString(page.baseUrl))
        },
    )
}

@Composable
private fun rememberOtherAppUrlNavigationDelegate(onOtherAppUrl: (String) -> Unit): OtherAppUrlNavigationDelegate {
    val latestOnOtherAppUrl by rememberUpdatedState(onOtherAppUrl)

    return remember { OtherAppUrlNavigationDelegate(onOtherAppUrl = { url -> latestOnOtherAppUrl(url) }) }
}

private class OtherAppUrlNavigationDelegate(
    private val onOtherAppUrl: (String) -> Unit,
) : NSObject(),
    WKNavigationDelegateProtocol {
    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val url = decidePolicyForNavigationAction.request.URL?.absoluteString

        if (url == null || !url.opensInOtherApp()) {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
            return
        }

        onOtherAppUrl(url)
        decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
    }
}
