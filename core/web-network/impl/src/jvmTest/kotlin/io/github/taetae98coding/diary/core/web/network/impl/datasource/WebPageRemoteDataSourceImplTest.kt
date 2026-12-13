package io.github.taetae98coding.diary.core.web.network.impl.datasource

import dev.zacsweers.metro.createGraphFactory
import io.github.taetae98coding.diary.core.web.network.api.datasource.WebPageRemoteDataSource
import io.github.taetae98coding.diary.core.web.network.api.entity.WebPageHeaderRemoteEntity
import io.github.taetae98coding.diary.core.web.network.impl.WebNetworkTestGraph
import io.github.taetae98coding.diary.core.web.network.impl.createWebPageHttpClient
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

class WebPageRemoteDataSourceImplTest :
    FunSpec({
        test("TC-178ebe51-6c6f-4137-8b09-b4009f5bd484 저장된 URL로 요청하고 응답 본문을 그대로 전달한다") {
            val body = "<html><body>${Arb.string().next()}</body></html>"
            val engine = createMockEngine(body = body)
            val dataSource = createDataSource(engine)

            val actual = dataSource.read(url = URL, headerList = emptyList())

            engine.requestHistory
                .single()
                .url
                .toString() shouldBe URL
            actual.url shouldBe URL
            actual.body shouldBe body
        }

        test("TC-c0f80397-8368-4688-8bda-5f9884bf9f96 TC-178ebe51-6c6f-4137-8b09-b4009f5bd484 저장된 요청 헤더를 순서대로 모두 요청에 담는다") {
            val headerList =
                listOf(
                    WebPageHeaderRemoteEntity(name = "X-Diary", value = "first"),
                    WebPageHeaderRemoteEntity(name = "X-Diary", value = "second"),
                    WebPageHeaderRemoteEntity(name = "Accept-Language", value = "ko-KR"),
                )
            val engine = createMockEngine()
            val dataSource = createDataSource(engine)

            dataSource.read(url = URL, headerList = headerList)

            val requestHeaders = engine.requestHistory.single().headers
            requestHeaders.getAll("X-Diary").shouldContainExactly("first", "second")
            requestHeaders.getAll("Accept-Language").shouldContainExactly("ko-KR")
        }

        test("TC-0f334e0a-20d6-4d5e-a6db-05996db633e8 저장된 요청 헤더 외에 앱의 인증 정보를 요청에 담지 않는다") {
            val engine = createMockEngine()
            val dataSource = createDataSource(engine)

            dataSource.read(url = URL, headerList = listOf(WebPageHeaderRemoteEntity(name = "X-Diary", value = "value")))

            val requestHeaders = engine.requestHistory.single().headers
            requestHeaders[HttpHeaders.Authorization].shouldBeNull()
            requestHeaders[HttpHeaders.Cookie].shouldBeNull()
        }

        test("TC-069417bf-bcdf-4e50-9f52-6337d1805387 상태 코드와 관계없이 실패로 다루지 않고 본문을 전달한다") {
            listOf(HttpStatusCode.OK, HttpStatusCode.NotFound, HttpStatusCode.InternalServerError).forEach { status ->
                val body = "<html><body>${status.value}</body></html>"
                val dataSource = createDataSource(createMockEngine(body = body, status = status))

                dataSource.read(url = URL, headerList = emptyList()).body shouldBe body
            }
        }

        test("TC-b8dfa3f3-7752-4c7e-8d4c-9e57373efca9 다른 주소로 옮겨 가라는 응답을 따라가 마지막 응답과 그 주소를 결과로 삼는다") {
            val body = "<html><body>${Arb.string().next()}</body></html>"
            val engine =
                MockEngine { request ->
                    if (request.url.toString() == URL) {
                        respond(content = "", status = HttpStatusCode.Found, headers = headersOf(HttpHeaders.Location, REDIRECTED_URL))
                    } else {
                        respond(
                            content = body,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString()),
                        )
                    }
                }
            val dataSource = createDataSource(engine)

            val actual = dataSource.read(url = URL, headerList = emptyList())

            engine.requestHistory.map { request -> request.url.toString() } shouldBe listOf(URL, REDIRECTED_URL)
            actual.url shouldBe REDIRECTED_URL
            actual.body shouldBe body
        }

        test("TC-4b156dc7-b92b-4d8c-9d93-ce488d71753c 보안 연결에서 일반 연결로 옮겨 가라는 응답도 따라간다") {
            val body = "<html><body>${Arb.string().next()}</body></html>"
            val engine =
                MockEngine { request ->
                    if (request.url.toString() == URL) {
                        respond(content = "", status = HttpStatusCode.MovedPermanently, headers = headersOf(HttpHeaders.Location, DOWNGRADED_URL))
                    } else {
                        respond(
                            content = body,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString()),
                        )
                    }
                }
            val dataSource = createDataSource(engine)

            val actual = dataSource.read(url = URL, headerList = emptyList())

            engine.requestHistory.map { request -> request.url.toString() } shouldBe listOf(URL, DOWNGRADED_URL)
            actual.url shouldBe DOWNGRADED_URL
            actual.body shouldBe body
        }

        test("TC-cdfc3ae2-0726-4aea-affe-0561d96be6a4 옮겨 가라는 응답이 한도를 넘어 이어지면 실패로 끝난다") {
            val engine =
                MockEngine { request ->
                    respond(content = "", status = HttpStatusCode.Found, headers = headersOf(HttpHeaders.Location, "${request.url}next/"))
                }
            val dataSource = createDataSource(engine)

            shouldThrowAny { dataSource.read(url = URL, headerList = emptyList()) }

            engine.requestHistory.size shouldBeLessThan REDIRECT_REQUEST_CEILING
        }
    }) {
    public companion object {
        private const val URL = "https://developer.android.com/"
        private const val REDIRECTED_URL = "https://developer.android.com/redirected/"
        private const val DOWNGRADED_URL = "http://developer.android.com/downgraded/"

        // 요청 수단의 한도 값을 단정하지 않고, 끝없이 이어지지 않는다는 것만 넉넉한 상한으로 판정한다.
        private const val REDIRECT_REQUEST_CEILING = 100

        private fun createMockEngine(
            body: String = "<html></html>",
            status: HttpStatusCode = HttpStatusCode.OK,
        ): MockEngine =
            MockEngine {
                respond(
                    content = body,
                    status = status,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString()),
                )
            }

        private fun createDataSource(engine: HttpClientEngine): WebPageRemoteDataSource =
            createGraphFactory<WebNetworkTestGraph.Factory>()
                .create(httpClient = createWebPageHttpClient(engine = engine))
                .webPageRemoteDataSource
    }
}
