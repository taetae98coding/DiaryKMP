package io.github.taetae98coding.diary.core.naver.network.impl

import io.github.taetae98coding.diary.logger.testing.recordCrashlyticsLog
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode

class RemoteResponseFailureReportTest :
    FunSpec({
        test("TC-a03f08d5-1c4f-4bf2-bcf0-c166ec3f0baa 네이버 장소 검색 요청이 500 응답을 받으면 오류 보고가 한 번 남는다") {
            val reportList = recordCrashlyticsLog()
            val engine = MockEngine { respond(content = "", status = HttpStatusCode.InternalServerError) }
            val client = createNaverHttpClient(config = NaverOpenApiConfig(clientId = "id", clientSecret = "secret"), engine = engine)

            runCatching { client.get("report-test") }

            reportList shouldHaveSize 1
        }
    })
