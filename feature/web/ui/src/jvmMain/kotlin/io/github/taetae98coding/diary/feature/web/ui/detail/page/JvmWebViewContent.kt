package io.github.taetae98coding.diary.feature.web.ui.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.compose.core.interop.rememberNativeViewInputTarget
import io.github.taetae98coding.diary.core.model.web.WebPage
import io.github.taetae98coding.diary.library.webkit.WebKitInputOverlay
import io.github.taetae98coding.diary.library.webkit.WebKitWebViewPanel
import io.github.taetae98coding.diary.library.webkit.ignoreInputWhileCoveredByOverlay
import io.github.taetae98coding.diary.library.webkit.webKitWebViewOverlayId
import javax.swing.SwingUtilities
import kotlin.uuid.Uuid

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<WebViewContent>())
internal class JvmWebViewContent : WebViewContent {
    @Composable
    override fun UrlContent(
        url: String,
        onOtherAppUrl: (String) -> Unit,
        modifier: Modifier,
    ) {
        WebKitWebView(
            onOtherAppUrl = onOtherAppUrl,
            modifier = modifier,
            update = { panel -> panel.loadUrl(url = url) },
        )
    }

    @Composable
    override fun PageContent(
        page: WebPage,
        onOtherAppUrl: (String) -> Unit,
        modifier: Modifier,
    ) {
        WebKitWebView(
            onOtherAppUrl = onOtherAppUrl,
            modifier = modifier,
            update = { panel -> panel.loadHtml(html = page.body, baseUrl = page.baseUrl) },
        )
    }
}

@Composable
private fun WebKitWebView(
    onOtherAppUrl: (String) -> Unit,
    modifier: Modifier,
    update: (WebKitWebViewPanel) -> Unit,
) {
    val latestOnOtherAppUrl by rememberUpdatedState(onOtherAppUrl)
    val inputTarget = rememberNativeViewInputTarget()
    val webViewPanel =
        remember(inputTarget) {
            WebKitWebViewPanel(
                shouldCancelNavigation = { url ->
                    val isOtherAppUrl = url.opensInOtherApp()

                    if (isOtherAppUrl) {
                        // 이동 판정은 AppKit 메인 스레드에서 불리므로, 화면이 처리하도록 Swing 이벤트 스레드로 넘긴다.
                        SwingUtilities.invokeLater { latestOnOtherAppUrl(url) }
                    }

                    isOtherAppUrl
                },
                inputOverlay = WebKitInputOverlay(inputTarget::contains),
            )
        }
    val overlayId = remember(webViewPanel) { Uuid.random() }

    LaunchedEffect(webViewPanel, overlayId) {
        webViewPanel.ignoreInputWhileCoveredByOverlay(overlayId = overlayId)
    }

    SwingPanel(
        factory = { webViewPanel },
        modifier =
            modifier
                .then(inputTarget.modifier)
                .testTag(WEB_VIEW_TEST_TAG)
                .semantics { webKitWebViewOverlayId = overlayId },
        update = update,
    )
}
