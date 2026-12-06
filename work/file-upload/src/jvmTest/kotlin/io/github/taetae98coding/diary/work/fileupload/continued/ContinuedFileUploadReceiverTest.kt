@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.work.fileupload.continued

import io.github.taetae98coding.diary.core.model.file.ContinuedFileUploadResult
import io.github.taetae98coding.diary.core.testing.file.diaryFile
import io.github.taetae98coding.diary.domain.file.repository.FileRepository
import io.github.taetae98coding.diary.work.fileupload.report.FileUploadResult
import io.github.taetae98coding.diary.work.fileupload.report.FileUploadResultReporter
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class ContinuedFileUploadReceiverTest :
    BehaviorSpec({
        Given("앱이 시작된다") {
            When("이어지는 올리기를 받기 시작한다") {
                Then("시스템이 이어 보내는 전송을 복원하고 앞선 실행이 둔 사본을 지운다") {
                    runTest {
                        val fixture = ReceiverFixture(scope = backgroundScope)

                        fixture.receiver().start()
                        runCurrent()

                        verify(exactly = 1) { fixture.fileRepository.startContinuedUpload() }
                        coVerify(exactly = 1) { fixture.fileRepository.deleteLeftoverUploadSources() }
                    }
                }
            }
        }

        Given("앞선 실행에서 시작한 올리기를 시스템이 이어서 보내고 있다") {
            When("이어서 보내던 올리기가 끝난다") {
                Then("TC-07e4c4bb-5dc5-47d8-8161-b82c2b903104 성공, 크기 초과, 그 밖의 실패를 올리기 결과로 알린다") {
                    runTest {
                        val fixture = ReceiverFixture(scope = backgroundScope)
                        val file = Arb.diaryFile().next()
                        fixture.receiver().start()
                        runCurrent()

                        fixture.continuedUploadResult.emit(ContinuedFileUploadResult.Succeeded(name = file.name, file = file))
                        fixture.continuedUploadResult.emit(ContinuedFileUploadResult.TooLarge(name = file.name))
                        fixture.continuedUploadResult.emit(ContinuedFileUploadResult.Failed(name = file.name))
                        runCurrent()

                        verify(exactly = 1) { fixture.reporter.report(result = FileUploadResult.Succeeded(name = file.name, fileId = file.id)) }
                        verify(exactly = 1) { fixture.reporter.report(result = FileUploadResult.TooLarge) }
                        verify(exactly = 1) { fixture.reporter.report(result = FileUploadResult.Failed(name = file.name)) }
                    }
                }
            }
        }
    })

private class ReceiverFixture(
    private val scope: CoroutineScope,
) {
    val continuedUploadResult = MutableSharedFlow<ContinuedFileUploadResult>()
    val fileRepository =
        mockk<FileRepository> {
            every { startContinuedUpload() } returns Unit
            every { getContinuedUploadResult() } returns continuedUploadResult
            coEvery { deleteLeftoverUploadSources() } returns Unit
        }
    val reporter =
        mockk<FileUploadResultReporter> {
            every { report(result = any()) } returns Unit
        }

    fun receiver(): ContinuedFileUploadReceiver =
        ContinuedFileUploadReceiver(
            fileRepository = fileRepository,
            fileUploadResultReporter = reporter,
            scope = scope,
        )
}
