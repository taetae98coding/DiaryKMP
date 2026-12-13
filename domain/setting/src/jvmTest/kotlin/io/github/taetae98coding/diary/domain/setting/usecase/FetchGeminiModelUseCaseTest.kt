package io.github.taetae98coding.diary.domain.setting.usecase

import io.github.taetae98coding.diary.domain.setting.repository.GeminiModelRepository
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

class FetchGeminiModelUseCaseTest :
    BehaviorSpec({
        Given("앞뒤에 공백이 있는 인증 정보가 주어졌다") {
            val apiKey = Arb.alphanumericString(prefix = "key").next()
            val repository = mockk<GeminiModelRepository>()
            coEvery { repository.fetch(apiKey = any()) } returns emptyList()
            val useCase = FetchGeminiModelUseCase(geminiModelRepository = repository)

            When("모델 목록을 조회한다") {
                useCase(parameter = " $apiKey ").shouldBeSuccess()

                Then("TC-5cbc0a33-8d92-4584-93ab-eac3b5b91643 앞뒤 공백을 지운 값으로 조회를 요청한다") {
                    coVerify(exactly = 1) { repository.fetch(apiKey = apiKey) }
                }
            }
        }
    })
