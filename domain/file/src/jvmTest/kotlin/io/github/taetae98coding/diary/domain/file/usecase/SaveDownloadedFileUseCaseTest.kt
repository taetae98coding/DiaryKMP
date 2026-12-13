package io.github.taetae98coding.diary.domain.file.usecase

import io.github.taetae98coding.diary.core.testing.file.downloadedFile
import io.github.taetae98coding.diary.domain.file.repository.FileDetailRepository
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

class SaveDownloadedFileUseCaseTest :
    BehaviorSpec({
        Given("앱 임시 공간에 받은 파일과 사용자가 고른 곳이 있다") {
            When("고른 곳에 쓴다") {
                Then("TC-d77245dc-0e8e-45b6-87c3-c54b29860c5b 받은 파일을 그곳에 쓴다") {
                    val parameter = parameter()
                    val fileRepository = mockk<FileDetailRepository>(relaxUnitFun = true)

                    SaveDownloadedFileUseCase(fileDetailRepository = fileRepository)(parameter = parameter).shouldBeSuccess()
                    coVerify(exactly = 1) { fileRepository.upsertDownloaded(file = parameter.file, destination = parameter.destination) }
                }

                Then("TC-272920b8-5136-4bce-acd7-0d380baf9213 그곳에 쓰지 못하면 그 실패를 그대로 알린다") {
                    val exception = IllegalStateException("write")
                    val fileRepository = mockk<FileDetailRepository>()
                    coEvery { fileRepository.upsertDownloaded(file = any(), destination = any()) } throws exception

                    SaveDownloadedFileUseCase(fileDetailRepository = fileRepository)(parameter = parameter()).shouldBeFailure() shouldBe exception
                }
            }

            When("받은 임시 파일을 지운다") {
                Then("TC-ec0039e1-410e-4183-b31f-39ed1bc37a35 앱 임시 공간에서 그 파일을 지운다") {
                    val file = Arb.downloadedFile().next()
                    val fileRepository = mockk<FileDetailRepository>(relaxUnitFun = true)

                    DeleteDownloadedFileUseCase(fileDetailRepository = fileRepository)(parameter = file).shouldBeSuccess()
                    coVerify(exactly = 1) { fileRepository.deleteDownloaded(file = file) }
                }
            }
        }
    })

private fun parameter(): SaveDownloadedFileUseCase.Parameter =
    SaveDownloadedFileUseCase.Parameter(
        file = Arb.downloadedFile().next(),
        destination = Arb.alphanumericString(prefix = "destination-").next(),
    )
