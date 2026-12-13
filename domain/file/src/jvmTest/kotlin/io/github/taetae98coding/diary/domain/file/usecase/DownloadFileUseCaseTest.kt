package io.github.taetae98coding.diary.domain.file.usecase

import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.testing.account.accountUser
import io.github.taetae98coding.diary.core.testing.file.diaryFile
import io.github.taetae98coding.diary.core.testing.file.downloadedFile
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.file.repository.FileDetailRepository
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf

class DownloadFileUseCaseTest :
    BehaviorSpec({
        Given("로그인한 계정이다") {
            When("파일을 내려받는다") {
                Then("TC-4cbb7ce1-afec-40ab-996f-c7ee4fd52696 TC-f32cfd05-b47c-42da-b74c-0541b4e9d2ab 쓸 수 없는 글자를 바꾼 이름으로 앱 임시 공간에 받고 받은 파일을 돌려준다") {
                    listOf(
                        "report.pdf" to "report.pdf",
                        "a/b\\c.txt" to "a_b_c.txt",
                    ).forEach { (name, expected) ->
                        val file = Arb.diaryFile().next().copy(name = name)
                        val downloaded = Arb.downloadedFile().next().copy(name = expected)
                        val fileRepository = mockk<FileDetailRepository>()
                        coEvery { fileRepository.download(id = file.id, name = expected) } returns downloaded

                        useCase(fileDetailRepository = fileRepository)(parameter = file).shouldBeSuccess() shouldBe downloaded
                    }
                }

                Then("TC-bdea0fae-415f-47e3-b022-d3966ab26e49 받지 못하면 그 실패를 그대로 알린다") {
                    val exception = IllegalStateException("download")
                    val fileRepository = mockk<FileDetailRepository>()
                    coEvery { fileRepository.download(id = any(), name = any()) } throws exception

                    useCase(fileDetailRepository = fileRepository)(parameter = Arb.diaryFile().next()).shouldBeFailure() shouldBe exception
                    coVerify(exactly = 1) { fileRepository.download(id = any(), name = any()) }
                }
            }
        }

        Given("로그인한 계정을 확인하지 못했거나 게스트다") {
            When("파일을 내려받는다") {
                Then("TC-aebde2d9-41f7-47c1-bbb4-170835d3492c 서버에 요청하지 않고 실패로 끝난다") {
                    listOf(
                        Result.success(Account.Guest),
                        Result.failure(IllegalStateException("account")),
                    ).forEach { accountResult ->
                        val fileRepository = mockk<FileDetailRepository>()

                        useCase(fileDetailRepository = fileRepository, accountResult = accountResult)(parameter = Arb.diaryFile().next()).shouldBeFailure()
                        coVerify(exactly = 0) { fileRepository.download(id = any(), name = any()) }
                    }
                }
            }
        }
    })

private fun useCase(
    fileDetailRepository: FileDetailRepository,
    accountResult: Result<Account> = Result.success(Arb.accountUser().next()),
): DownloadFileUseCase =
    DownloadFileUseCase(
        getAccountUseCase = mockk<GetAccountUseCase>().also { useCase -> every { useCase() } returns flowOf(accountResult) },
        fileDetailRepository = fileDetailRepository,
    )
