package io.github.taetae98coding.diary.core.webcookie.impl

import android.webkit.CookieManager
import androidx.webkit.CookieManagerCompat
import androidx.webkit.WebViewFeature
import io.github.taetae98coding.diary.core.webcookie.api.WebViewCookieEntity
import io.github.taetae98coding.diary.core.webcookie.api.WebViewCookieSameSiteEntity
import io.github.taetae98coding.diary.core.webcookie.api.WebViewSessionCookieEntity
import io.github.taetae98coding.diary.core.webcookie.api.WebViewVisitedUrlRegistry
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// 쿠키의 이름과 사이트가 판정 대상이고, 웹 표시 수단이 연 주소 목록은 앱 전체에 하나라 테스트마다 다른 사이트를 쓴다.
@RunWith(RobolectricTestRunner::class)
class AndroidWebViewCookieDataSourceTest {
    private val cookieManager = mockk<CookieManager>(relaxed = true)
    private val dispatcher = StandardTestDispatcher()
    private val dataSource = AndroidWebViewCookieDataSource(cookieManager = cookieManager, dispatcher = dispatcher)

    @Before
    fun setUp() {
        mockkStatic(WebViewFeature::class, CookieManagerCompat::class)
        every { WebViewFeature.isFeatureSupported(WebViewFeature.GET_COOKIE_INFO) } returns true
        every { CookieManagerCompat.getCookieInfo(cookieManager, any()) } returns emptyList()
    }

    @After
    fun tearDown() {
        unmockkStatic(WebViewFeature::class, CookieManagerCompat::class)
    }

    @Test
    fun `TC-4f4af7a4-f3ec-45bc-9a06-36ba0812e50d 웹 표시 수단이 연 페이지의 주소에 해당하는 세션 쿠키만 보관한다`() {
        val visitedHost = uniqueHost()
        val otherHost = uniqueHost()
        val visitedUrl = url(host = visitedHost, path = "/page")
        WebViewVisitedUrlRegistry.record(url = visitedUrl)
        every { CookieManagerCompat.getCookieInfo(cookieManager, visitedUrl) } returns listOf("sid=visited; Path=/; Secure; HttpOnly; SameSite=Lax")
        every { CookieManagerCompat.getCookieInfo(cookieManager, url(host = otherHost, path = "/")) } returns listOf("sid=other; Path=/")

        val result = runBlocking { dataSource.readSessionCookie(siteUrlSet = emptySet()) }

        result shouldBe
            WebViewSessionCookieEntity(
                cookieList =
                    listOf(
                        WebViewCookieEntity(
                            name = "sid",
                            value = "visited",
                            domain = visitedHost,
                            path = "/",
                            isSecure = true,
                            isHttpOnly = true,
                            sameSite = WebViewCookieSameSiteEntity.LAX,
                        ),
                    ),
                siteUrlSet = setOf(visitedUrl),
            )
    }

    @Test
    fun `TC-5c2c51e7-49c1-4fd7-9f84-77c0426380ed 이전에 보관한 사이트의 주소에서도 세션 쿠키를 확인한다`() {
        val savedUrl = uniqueUrl()
        every { CookieManagerCompat.getCookieInfo(cookieManager, savedUrl) } returns listOf("sid=saved; Domain=example.com; Path=/")

        val result = runBlocking { dataSource.readSessionCookie(siteUrlSet = setOf(savedUrl)) }

        result?.cookieList?.map { cookie -> cookie.value } shouldBe listOf("saved")
        result?.cookieList?.single()?.domain shouldBe ".example.com"
        result?.siteUrlSet shouldBe setOf(savedUrl)
    }

    @Test
    fun `TC-e5c05f67-9b54-471d-9500-4976ff8cb13e 세션 쿠키가 남지 않은 사이트의 주소는 보관하지 않는다`() {
        val emptyUrl = uniqueUrl()
        val persistentUrl = uniqueUrl()
        WebViewVisitedUrlRegistry.record(url = emptyUrl)
        WebViewVisitedUrlRegistry.record(url = persistentUrl)
        every { CookieManagerCompat.getCookieInfo(cookieManager, persistentUrl) } returns
            listOf("expires=1; Path=/; Expires=Wed, 21 Oct 2099 07:28:00 GMT", "maxAge=1; Path=/; Max-Age=3600")

        val result = runBlocking { dataSource.readSessionCookie(siteUrlSet = emptySet()) }

        result?.siteUrlSet?.contains(emptyUrl) shouldBe false
        result?.siteUrlSet?.contains(persistentUrl) shouldBe false
        result?.cookieList?.any { cookie -> cookie.name == "expires" || cookie.name == "maxAge" } shouldBe false
    }

    @Test
    fun `TC-5af3c19f-698d-4340-bade-b68e163a5da9 세션 쿠키를 확인하는 기능이 없으면 확인할 수 없다고 알린다`() {
        every { WebViewFeature.isFeatureSupported(WebViewFeature.GET_COOKIE_INFO) } returns false
        WebViewVisitedUrlRegistry.record(url = uniqueUrl())

        runBlocking { dataSource.readSessionCookie(siteUrlSet = emptySet()) }.shouldBeNull()
    }

    @Test
    fun `TC-f2f9cbff-6f3d-47fe-a8cd-e5e8a527031e 웹 표시 수단의 로그인 정보를 기기에 바로 기록한다`() {
        runTest(context = dispatcher) { dataSource.flush() }

        verify(exactly = 1) { cookieManager.flush() }
    }

    @Test
    fun `TC-229f13d1-a55a-4f0d-b6aa-62aba66c4efd 주소의 질의와 조각을 떼고 세션 쿠키를 확인한다`() {
        val pageUrl = uniqueUrl()
        WebViewVisitedUrlRegistry.record(url = "$pageUrl?tab=1#top")
        every { CookieManagerCompat.getCookieInfo(cookieManager, pageUrl) } returns listOf("sid=page; Path=/")

        val result = runBlocking { dataSource.readSessionCookie(siteUrlSet = emptySet()) }

        result?.cookieList?.map { cookie -> cookie.value } shouldBe listOf("page")
        result?.siteUrlSet shouldBe setOf(pageUrl)
        WebViewVisitedUrlRegistry.read().none { url -> url.startsWith("$pageUrl?") || url.startsWith("$pageUrl#") } shouldBe true
    }

    @Test
    fun `TC-9417ab3d-34f4-479c-97aa-059c8cf1a1c3 같은 쿠키만 찾는 두 주소는 하나만 보관한다`() {
        val host = uniqueHost()
        val firstUrl = url(host = host, path = "/first")
        val secondUrl = url(host = host, path = "/second")
        every { CookieManagerCompat.getCookieInfo(cookieManager, firstUrl) } returns listOf(FIRST_SESSION_COOKIE)
        every { CookieManagerCompat.getCookieInfo(cookieManager, secondUrl) } returns listOf(FIRST_SESSION_COOKIE)

        val result = runBlocking { dataSource.readSessionCookie(siteUrlSet = setOf(firstUrl, secondUrl)) }.shouldNotBeNull()

        result.cookieList.map { cookie -> cookie.name } shouldBe listOf("s1")
        result.siteUrlSet shouldHaveSize 1
        setOf(firstUrl, secondUrl).containsAll(result.siteUrlSet) shouldBe true
    }

    @Test
    fun `TC-9417ab3d-34f4-479c-97aa-059c8cf1a1c3 다른 주소가 찾는 쿠키를 모두 찾는 주소만 보관한다`() {
        val host = uniqueHost()
        val wideUrl = url(host = host, path = "/wide")
        val narrowUrl = url(host = host, path = "/narrow")
        every { CookieManagerCompat.getCookieInfo(cookieManager, wideUrl) } returns listOf(FIRST_SESSION_COOKIE, SECOND_SESSION_COOKIE)
        every { CookieManagerCompat.getCookieInfo(cookieManager, narrowUrl) } returns listOf(FIRST_SESSION_COOKIE)

        val result = runBlocking { dataSource.readSessionCookie(siteUrlSet = setOf(wideUrl, narrowUrl)) }.shouldNotBeNull()

        result.cookieList.map { cookie -> cookie.name }.toSet() shouldBe setOf("s1", "s2")
        result.siteUrlSet shouldBe setOf(wideUrl)
    }

    @Test
    fun `TC-9417ab3d-34f4-479c-97aa-059c8cf1a1c3 저마다 다른 쿠키도 찾는 주소는 모두 보관한다`() {
        val host = uniqueHost()
        val firstUrl = url(host = host, path = "/first")
        val secondUrl = url(host = host, path = "/second")
        every { CookieManagerCompat.getCookieInfo(cookieManager, firstUrl) } returns listOf(FIRST_SESSION_COOKIE, SECOND_SESSION_COOKIE)
        every { CookieManagerCompat.getCookieInfo(cookieManager, secondUrl) } returns listOf(SECOND_SESSION_COOKIE, THIRD_SESSION_COOKIE)

        val result = runBlocking { dataSource.readSessionCookie(siteUrlSet = setOf(firstUrl, secondUrl)) }.shouldNotBeNull()

        result.cookieList.map { cookie -> cookie.name }.toSet() shouldBe setOf("s1", "s2", "s3")
        result.siteUrlSet shouldBe setOf(firstUrl, secondUrl)
        result.siteUrlSet.size shouldBeLessThanOrEqual result.cookieList.size
    }

    private fun uniqueHost(): String = "${Arb.kotlinUuid().next().toHexString()}.example.com"

    private fun uniqueUrl(): String = url(host = uniqueHost(), path = "/page")

    private fun url(
        host: String,
        path: String,
    ): String = "https://$host$path"

    private companion object {
        const val FIRST_SESSION_COOKIE = "s1=1; Path=/"
        const val SECOND_SESSION_COOKIE = "s2=2; Path=/"
        const val THIRD_SESSION_COOKIE = "s3=3; Path=/"
    }
}
