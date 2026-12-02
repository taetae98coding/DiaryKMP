@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.domain.file.usecase

import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.file.DiaryFile
import io.github.taetae98coding.diary.core.model.file.FileUploadContent
import io.github.taetae98coding.diary.core.model.file.FileUploadStep
import io.github.taetae98coding.diary.core.model.file.FileUri
import io.github.taetae98coding.diary.core.testing.account.accountUser
import io.github.taetae98coding.diary.core.testing.file.diaryFile
import io.github.taetae98coding.diary.core.testing.file.fileUploadSource
import io.github.taetae98coding.diary.core.testing.file.fileUri
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.file.exception.FileTooLargeException
import io.github.taetae98coding.diary.domain.file.exception.FileUploadAccountChangedException
import io.github.taetae98coding.diary.domain.file.repository.FileRepository
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldNotBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.uuid.Uuid

private const val MAX_SIZE = 52_428_800L

class UploadFileUseCaseTest :
    BehaviorSpec({
        Given("고른 파일을 서버에 보관할 수 있다") {
            val account = Arb.accountUser().next()
            val source = Arb.fileUploadSource().next()
            val partialSentBytes = source.size / 2
            val file = Arb.diaryFile().next()
            val fileRepository = mockk<FileRepository>()
            coEvery { fileRepository.readSource(uri = source.uri) } returns source
            coEvery { fileRepository.create(source = source, title = any(), description = any(), accountId = any(), onSent = any()) } answers {
                arg<(Long) -> Unit>(4).invoke(partialSentBytes)
                arg<(Long) -> Unit>(4).invoke(source.size)
                file
            }
            val useCase = useCase(accountFlow = MutableStateFlow(Result.success(account)), fileRepository = fileRepository)

            When("그 파일을 올린다") {
                val resultList = useCase(parameter = UploadFileRequest(content = content(uri = source.uri), accountId = account.id)).toList()

                Then("TC-6dbf702d-7086-4551-a6e0-e8e92d936f8b 시작, 보낸 양, 보관한 파일을 차례로 알린다") {
                    resultList.map { result -> result.getOrThrow() } shouldBe
                        listOf(
                            FileUploadStep.Started(source = source),
                            FileUploadStep.Sent(source = source, sentBytes = partialSentBytes),
                            FileUploadStep.Sent(source = source, sentBytes = source.size),
                            FileUploadStep.Completed(source = source, file = file),
                        )
                }
            }
        }

        Given("고른 파일의 크기가 테스트 데이터와 같다") {
            When("그 파일을 올린다") {
                Then("TC-a9d4d2f4-55e1-468b-bb08-9967c864e7a4 50MB 이하는 서버에 올리고 넘으면 서버에 요청하지 않고 크기 초과로 실패한다") {
                    mapOf(
                        0L to true,
                        MAX_SIZE to true,
                        MAX_SIZE + 1 to false,
                    ).forEach { (size, isUploaded) ->
                        val account = Arb.accountUser().next()
                        val source = Arb.fileUploadSource(size = size).next()
                        val file = Arb.diaryFile().next()
                        val fileRepository = mockk<FileRepository>()
                        coEvery { fileRepository.readSource(uri = source.uri) } returns source
                        coEvery { fileRepository.create(source = source, title = any(), description = any(), accountId = any(), onSent = any()) } returns file
                        val useCase = useCase(accountFlow = MutableStateFlow(Result.success(account)), fileRepository = fileRepository)

                        val last = useCase(parameter = UploadFileRequest(content = content(uri = source.uri), accountId = account.id)).toList().last()

                        if (isUploaded) {
                            last.getOrThrow() shouldBe FileUploadStep.Completed(source = source, file = file)
                            coVerify(exactly = 1) { fileRepository.create(source = source, title = any(), description = any(), accountId = any(), onSent = any()) }
                        } else {
                            last.shouldBeFailure().shouldBeInstanceOf<FileTooLargeException>()
                            coVerify(exactly = 0) { fileRepository.create(source = any(), title = any(), description = any(), accountId = any(), onSent = any()) }
                        }
                    }
                }
            }
        }

        Given("고른 파일의 이름이나 크기를 읽을 수 없다") {
            val account = Arb.accountUser().next()
            val uri = Arb.fileUri().next()
            val exception = IllegalStateException(Arb.string().next())
            val fileRepository = mockk<FileRepository>()
            coEvery { fileRepository.readSource(uri = uri) } throws exception
            val useCase = useCase(accountFlow = MutableStateFlow(Result.success(account)), fileRepository = fileRepository)

            When("그 파일을 올린다") {
                val resultList = useCase(parameter = UploadFileRequest(content = content(uri = uri), accountId = account.id)).toList()

                Then("TC-aab59fbf-b414-4195-aed3-3fecd5be4f91 서버에 요청하지 않고 크기 초과가 아닌 실패로 끝난다") {
                    // 채널 흐름을 건너며 코루틴이 예외를 복제할 수 있으므로 같은 종류와 내용인지로 확인한다.
                    val failure = resultList.last().shouldBeFailure()
                    failure.shouldNotBeInstanceOf<FileTooLargeException>()
                    failure.shouldBeInstanceOf<IllegalStateException>().message shouldBe exception.message
                    coVerify(exactly = 0) { fileRepository.create(source = any(), title = any(), description = any(), accountId = any(), onSent = any()) }
                }
            }
        }

        Given("올리는 도중 고른 파일의 내용을 읽을 수 없다") {
            val account = Arb.accountUser().next()
            val source = Arb.fileUploadSource().next()
            val exception = IllegalStateException(Arb.string().next())
            val fileRepository = mockk<FileRepository>()
            coEvery { fileRepository.readSource(uri = source.uri) } returns source
            coEvery { fileRepository.create(source = source, title = any(), description = any(), accountId = any(), onSent = any()) } throws exception
            val useCase = useCase(accountFlow = MutableStateFlow(Result.success(account)), fileRepository = fileRepository)

            When("그 파일을 올린다") {
                val resultList = useCase(parameter = UploadFileRequest(content = content(uri = source.uri), accountId = account.id)).toList()

                Then("TC-24dc37eb-887e-4982-bbe8-d5e86d4a989c 크기 초과가 아닌 실패로 끝난다") {
                    // 채널 흐름을 건너며 코루틴이 예외를 복제할 수 있으므로 같은 종류와 내용인지로 확인한다.
                    val failure = resultList.last().shouldBeFailure()
                    failure.shouldNotBeInstanceOf<FileTooLargeException>()
                    failure.shouldBeInstanceOf<IllegalStateException>().message shouldBe exception.message
                }
            }
        }

        Given("계정 A로 파일을 올리는 중이다") {
            When("계정이 게스트나 다른 계정으로 바뀐다") {
                Then("TC-ed5b1282-068d-4dd7-8b12-ac33f18fe8aa 올리기를 중단하고 계정이 바뀌었다는 실패로 끝난다") {
                    listOf<Account>(Account.Guest, Arb.accountUser().next()).forEach { changedAccount ->
                        runTest {
                            val account = Arb.accountUser().next()
                            val accountFlow = MutableStateFlow<Result<Account>>(Result.success(account))
                            val isCancelled = CompletableDeferred<Unit>()
                            val source = Arb.fileUploadSource().next()
                            val fileRepository = mockk<FileRepository>()
                            coEvery { fileRepository.readSource(uri = source.uri) } returns source
                            coEvery { fileRepository.create(source = source, title = any(), description = any(), accountId = any(), onSent = any()) } coAnswers {
                                try {
                                    awaitCancellation()
                                } finally {
                                    isCancelled.complete(Unit)
                                }
                            }
                            val useCase = useCase(accountFlow = accountFlow, fileRepository = fileRepository)

                            val result = async { useCase(parameter = UploadFileRequest(content = content(uri = source.uri), accountId = account.id)).toList() }
                            runCurrent()
                            accountFlow.value = Result.success(changedAccount)

                            val resultList = result.await()
                            resultList.map { item -> item.getOrNull() } shouldBe listOf(FileUploadStep.Started(source = source), null)
                            resultList.last().shouldBeFailure().shouldBeInstanceOf<FileUploadAccountChangedException>()
                            isCancelled.isCompleted shouldBe true
                        }
                    }
                }
            }

            When("같은 계정의 세션 갱신 여부만 바뀌거나 계정을 잠시 확인하지 못한다") {
                Then("TC-ed5b1282-068d-4dd7-8b12-ac33f18fe8aa TC-cfdfb082-926f-421d-82cb-0dc590b0b2bd 올리기가 이어지고 서버가 응답하면 그 결과가 나온다") {
                    listOf<(Account.User) -> Result<Account>>(
                        { account -> Result.success(account.copy(isSessionValid = !account.isSessionValid)) },
                        { Result.failure(IllegalStateException(Arb.string().next())) },
                    ).forEach { change ->
                        runTest {
                            val account = Arb.accountUser().next()
                            val accountFlow = MutableStateFlow<Result<Account>>(Result.success(account))
                            val source = Arb.fileUploadSource().next()
                            val file = Arb.diaryFile().next()
                            val completion = CompletableDeferred<DiaryFile>()
                            val fileRepository = mockk<FileRepository>()
                            coEvery { fileRepository.readSource(uri = source.uri) } returns source
                            coEvery { fileRepository.create(source = source, title = any(), description = any(), accountId = any(), onSent = any()) } coAnswers { completion.await() }
                            val useCase = useCase(accountFlow = accountFlow, fileRepository = fileRepository)

                            val result = async { useCase(parameter = UploadFileRequest(content = content(uri = source.uri), accountId = account.id)).toList() }
                            runCurrent()
                            accountFlow.value = change(account)
                            runCurrent()
                            completion.complete(file)

                            result.await().last().getOrThrow() shouldBe FileUploadStep.Completed(source = source, file = file)
                        }
                    }
                }
            }
        }

        Given("올리기를 시작한 계정이 이미 현재 계정이 아니다") {
            val source = Arb.fileUploadSource().next()
            val fileRepository = mockk<FileRepository>()
            coEvery { fileRepository.readSource(uri = source.uri) } coAnswers { awaitCancellation() }
            val useCase = useCase(accountFlow = MutableStateFlow(Result.success(Account.Guest)), fileRepository = fileRepository)

            When("그 계정으로 올리기를 시작한다") {
                val resultList = useCase(parameter = UploadFileRequest(content = content(uri = source.uri), accountId = Arb.kotlinUuid().next())).toList()

                Then("TC-ed5b1282-068d-4dd7-8b12-ac33f18fe8aa 서버에 보내지 않고 곧바로 중단한다") {
                    resultList.last().shouldBeFailure().shouldBeInstanceOf<FileUploadAccountChangedException>()
                    coVerify(exactly = 0) { fileRepository.create(source = any(), title = any(), description = any(), accountId = any(), onSent = any()) }
                }
            }
        }

        listOf(
            Triple("회의록", "첫 줄\n둘째 줄", "회의록" to "첫 줄\n둘째 줄"),
            Triple(" 앞뒤 공백 ", "  ", "앞뒤 공백" to ""),
            Triple("가".repeat(1_000), "가".repeat(10_000), "가".repeat(1_000) to "가".repeat(10_000)),
        ).forEach { (title, description, sent) ->
            Given("사용자가 ${title.length}자 제목과 ${description.length}자 설명을 적어 파일 올리기를 시작했다") {
                val account = Arb.accountUser().next()
                val source = Arb.fileUploadSource().next()
                val content = content(uri = source.uri).copy(title = title, description = description)
                val file = Arb.diaryFile().next()
                val fileRepository = mockk<FileRepository>()
                coEvery { fileRepository.readSource(uri = source.uri) } returns source
                coEvery { fileRepository.create(source = source, title = any(), description = any(), accountId = account.id, onSent = any()) } returns file
                val useCase = useCase(accountFlow = MutableStateFlow(Result.success(account)), fileRepository = fileRepository)

                When("그 파일을 올린다") {
                    val last = useCase(parameter = UploadFileRequest(content = content, accountId = account.id)).toList().last()

                    Then("TC-08f47950-516c-4c98-9c41-325a15bb6f0b 파일 내용과 함께 보내는 제목과 설명을 올린다") {
                        last.getOrThrow() shouldBe FileUploadStep.Completed(source = source, file = file)
                        coVerify(exactly = 1) { fileRepository.create(source = source, title = sent.first, description = sent.second, accountId = account.id, onSent = any()) }
                    }
                }
            }
        }

        Given("고를 때 1,024바이트였던 파일이 올리기를 시작할 때는 52,428,801바이트다") {
            val account = Arb.accountUser().next()
            val source = Arb.fileUploadSource(size = MAX_SIZE + 1).next()
            val fileRepository = mockk<FileRepository>()
            coEvery { fileRepository.readSource(uri = source.uri) } returns source
            val useCase = useCase(accountFlow = MutableStateFlow(Result.success(account)), fileRepository = fileRepository)

            When("그 파일을 올린다") {
                val last = useCase(parameter = UploadFileRequest(content = content(uri = source.uri), accountId = account.id)).toList().last()

                Then("TC-4b227fbf-f5f5-43c2-af1d-77a8fedfda78 다시 확인해 서버에 요청하지 않고 크기 초과로 실패한다") {
                    last.shouldBeFailure().shouldBeInstanceOf<FileTooLargeException>()
                    coVerify(exactly = 0) { fileRepository.create(source = any(), title = any(), description = any(), accountId = any(), onSent = any()) }
                }
            }
        }
    }) {
    public companion object {
        private fun content(uri: FileUri): FileUploadContent =
            FileUploadContent(
                uri = uri,
                title = "title-${Arb.string().next()}",
                description = Arb.string().next(),
            )

        private fun useCase(
            accountFlow: MutableStateFlow<Result<Account>>,
            fileRepository: FileRepository,
        ): UploadFileUseCase {
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns accountFlow

            return UploadFileUseCase(
                awaitFileUploadAccountChangeUseCase = AwaitFileUploadAccountChangeUseCase(getAccountUseCase = getAccountUseCase),
                fileRepository = fileRepository,
            )
        }
    }
}
