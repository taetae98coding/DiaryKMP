package io.github.taetae98coding.diary.core.webcookie.impl

import android.webkit.CookieManager
import androidx.webkit.CookieManagerCompat
import androidx.webkit.WebViewFeature
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.webcookie.api.WebViewCookieDataSource
import io.github.taetae98coding.diary.core.webcookie.api.WebViewCookieEntity
import io.github.taetae98coding.diary.core.webcookie.api.WebViewSessionCookieEntity
import io.github.taetae98coding.diary.core.webcookie.api.WebViewVisitedUrlRegistry
import io.github.taetae98coding.diary.core.webcookie.impl.di.WebCookieDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

// CookieManager는 쿠키를 넣은 결과를 부른 스레드의 Looper로 돌려주므로, 앱 화면이 메인 스레드에서 부르는 것을 전제로 쿠키를 넣는 일은 스레드를 옮기지 않는다.
@Inject
@ContributesBinding(AppScope::class)
internal class AndroidWebViewCookieDataSource(
    private val cookieManager: CookieManager,
    @WebCookieDispatcher private val dispatcher: CoroutineDispatcher,
    private val visitedUrlRegistry: WebViewVisitedUrlRegistry,
) : WebViewCookieDataSource {
    // Android WebView는 쿠키 목록 전체를 꺼낼 수 없고, 주소 하나에 보내는 쿠키만 속성과 함께 읽을 수 있다.
    override suspend fun readSessionCookie(siteUrlSet: Set<String>): WebViewSessionCookieEntity? {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.GET_COOKIE_INFO)) return null

        val cookieListByUrl =
            (siteUrlSet + visitedUrlRegistry.read()).associateWith { url ->
                CookieManagerCompat
                    .getCookieInfo(cookieManager, url)
                    .mapNotNull { setCookie -> parseSetCookie(url = url, setCookie = setCookie) }
                    .filter { cookie -> cookie.isSession }
                    .map { cookie -> cookie.entity }
            }

        return WebViewSessionCookieEntity(
            cookieList =
                cookieListByUrl.values
                    .flatten()
                    .distinctBy { cookie -> cookie.identity() },
            siteUrlSet = cookieListByUrl.requiredSiteUrlSet(),
        )
    }

    override suspend fun upsertCookie(cookieList: List<WebViewCookieEntity>) {
        cookieList.forEach { cookie ->
            suspendCancellableCoroutine { continuation ->
                cookieManager.setCookie(cookie.toUrl(), cookie.toSetCookie()) { continuation.resume(Unit) }
            }
        }
    }

    override suspend fun flush() {
        withContext(dispatcher) { cookieManager.flush() }
    }
}

private fun WebViewCookieEntity.identity(): Triple<String, String, String> = Triple(name, domain, path)

// 다른 주소로 모두 찾을 수 있는 쿠키만 찾는 주소를 하나씩 빼, 남은 주소마다 그 주소로만 찾는 쿠키가 남게 한다.
// 같은 쿠키를 찾는 주소 가운데서는 긴 주소부터 빼서 더 넓은 경로의 주소를 남긴다.
private fun Map<String, List<WebViewCookieEntity>>.requiredSiteUrlSet(): Set<String> {
    val identitySetByUrl =
        filterValues { cookieList -> cookieList.isNotEmpty() }
            .mapValues { (_, cookieList) -> cookieList.map { cookie -> cookie.identity() }.toSet() }
            .toMutableMap()

    identitySetByUrl.keys
        .sortedWith(compareByDescending<String> { url -> url.length }.thenBy { url -> url })
        .forEach { url ->
            val otherIdentitySet =
                identitySetByUrl
                    .filterKeys { otherUrl -> otherUrl != url }
                    .values
                    .flatten()
                    .toSet()

            if (otherIdentitySet.containsAll(identitySetByUrl.getValue(url))) {
                identitySetByUrl.remove(url)
            }
        }

    return identitySetByUrl.keys
}
