package io.github.taetae98coding.diary.domain.setting.usecase

import io.github.taetae98coding.diary.core.model.gemini.trimmed
import io.github.taetae98coding.diary.core.testing.gemini.geminiSetting
import io.github.taetae98coding.diary.domain.setting.repository.GeminiSettingRepository
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk

class SetGeminiSettingUseCaseTest :
    BehaviorSpec({
        Given("인증 정보 ` key-1 `과 시스템 프롬프트 `  친절하게  `를 입력했다") {
            val repository = mockk<GeminiSettingRepository>()
            coEvery { repository.upsert(setting = any()) } just Runs
            val useCase = SetGeminiSettingUseCase(geminiSettingRepository = repository)
            val setting =
                Arb
                    .geminiSetting()
                    .next()
                    .trimmed()
                    .copy(apiKey = " key-1 ", systemPrompt = "  친절하게  ")

            When("저장한다") {
                useCase(parameter = setting).shouldBeSuccess()

                Then("TC-1677f6db-eb17-4fe2-86b1-2fe3f08f54c3 인증 정보와 시스템 프롬프트의 앞뒤 공백을 지워 저장한다") {
                    coVerify(exactly = 1) {
                        repository.upsert(setting = setting.copy(apiKey = "key-1", systemPrompt = "친절하게"))
                    }
                }
            }
        }
    })
