package io.github.taetae98coding.diary.core.youtube.network.impl

import io.github.taetae98coding.diary.logger.testing.recordCrashlyticsLog
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode

class RemoteResponseFailureReportTest :
    FunSpec({
        test("TC-a03f08d5-1c4f-4bf2-bcf0-c166ec3f0baa YouTube 영상 정보 요청이 500 응답을 받으면 오류 보고가 한 번 남는다") {
            val reportList = recordCrashlyticsLog()
            val engine = MockEngine { respond(content = "", status = HttpStatusCode.InternalServerError) }
            val client = createYoutubeHttpClient(engine = engine)

            runCatching { client.get("report-test") }

            reportList shouldHaveSize 1
        }
    })
