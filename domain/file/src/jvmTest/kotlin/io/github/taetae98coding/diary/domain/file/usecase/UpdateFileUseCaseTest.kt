package io.github.taetae98coding.diary.domain.file.usecase

import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.file.DiaryFile
import io.github.taetae98coding.diary.core.model.file.DiaryFileDetail
import io.github.taetae98coding.diary.core.model.file.trimmed
import io.github.taetae98coding.diary.core.testing.account.accountUser
import io.github.taetae98coding.diary.core.testing.file.diaryFile
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.file.exception.FileNameBlankException
import io.github.taetae98coding.diary.domain.file.exception.FileNameTooLongException
import io.github.taetae98coding.diary.domain.file.exception.FileTitleBlankException
import io.github.taetae98coding.diary.domain.file.repository.FileDetailRepository
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlin.uuid.Uuid

class UpdateFileUseCaseTest :
    BehaviorSpec({
        Given("로그인한 계정이 제목, 설명, 파일 이름을 고쳤다") {
            When("수정한다") {
                Then("TC-4b0d8565-3332-48f7-9243-d2e06c2f1dee 입력한 값의 앞뒤 공백을 지워 보내고 설명은 비워 둘 수 있다") {
                    val id = Arb.kotlinUuid().next()
                    val updated = Arb.diaryFile().next()
                    val fileRepository = mockk<FileDetailRepository>()
                    coEvery { fileRepository.updateDetail(id = id, detail = any()) } returns updated
                    val useCase = UpdateFileUseCase(getAccountUseCase = getAccountUseCase(), fileDetailRepository = fileRepository)

                    useCase(parameter = UpdateFileUseCase.Parameter(id = id, detail = DiaryFileDetail(name = " report.pdf", title = " 보고서 ", description = ""))).shouldBeSuccess()

                    coVerify(exactly = 1) { fileRepository.updateDetail(id = id, detail = DiaryFileDetail(name = "report.pdf", title = "보고서", description = "")) }
                }

                Then("TC-cea02561-804f-4c46-99c6-404560236918 세 값을 함께 보내고 서버가 돌려준 정보를 돌려준다") {
                    val detail = DiaryFileDetail(name = Arb.nonBlankString().next(), title = Arb.nonBlankString().next(), description = Arb.string().next()).trimmed()
                    val id = Arb.kotlinUuid().next()
                    val updated = Arb.diaryFile().next()
                    val fileRepository = mockk<FileDetailRepository>()
                    coEvery { fileRepository.updateDetail(id = id, detail = detail) } returns updated
                    val useCase = UpdateFileUseCase(getAccountUseCase = getAccountUseCase(), fileDetailRepository = fileRepository)

                    val result = useCase(parameter = UpdateFileUseCase.Parameter(id = id, detail = detail))

                    result.shouldBeSuccess() shouldBe updated
                }
            }
        }

        Given("수정 성립 조건을 어긴 입력이 있다") {
            When("수정한다") {
                Then("TC-f4446f67-dd3d-4b7f-a77f-d426fff2763d TC-fc9976b9-ffb7-40c5-b037-cbf6a3b979f4 TC-049583bf-ac42-46b6-b79f-1c00b4f53ba3 TC-b4b5c536-1561-4a32-a836-c3a4358e907b 처음 어긴 조건의 실패로 끝나고 서버에 보내지 않는다") {
                    listOf(
                        DiaryFileDetail(name = "", title = "", description = "") to FileTitleBlankException::class,
                        DiaryFileDetail(name = "a.txt", title = "  ", description = "") to FileTitleBlankException::class,
                        DiaryFileDetail(name = "", title = "제목", description = "") to FileNameBlankException::class,
                        DiaryFileDetail(name = "   ", title = "제목", description = "") to FileNameBlankException::class,
                        DiaryFileDetail(name = "a".repeat(256), title = "제목", description = "") to FileNameTooLongException::class,
                        DiaryFileDetail(name = "👨‍👩‍👧".repeat(52), title = "제목", description = "") to FileNameTooLongException::class,
                    ).forEach { (detail, expected) ->
                        val fileRepository = mockk<FileDetailRepository>()
                        val useCase = UpdateFileUseCase(getAccountUseCase = getAccountUseCase(), fileDetailRepository = fileRepository)

                        val result = useCase(parameter = UpdateFileUseCase.Parameter(id = Arb.kotlinUuid().next(), detail = detail))

                        result.shouldBeFailure()::class shouldBe expected
                        coVerify(exactly = 0) { fileRepository.updateDetail(id = any(), detail = any()) }
                    }
                }

                Then("TC-b4b5c536-1561-4a32-a836-c3a4358e907b 255자 이름은 받는다") {
                    listOf("a".repeat(255), "😀".repeat(255)).forEach { name ->
                        val detail = DiaryFileDetail(name = name, title = Arb.nonBlankString().next().trim(), description = Arb.string().next().trim())
                        val fileRepository = mockk<FileDetailRepository>()
                        coEvery { fileRepository.updateDetail(id = any(), detail = detail) } returns Arb.diaryFile().next()
                        val useCase = UpdateFileUseCase(getAccountUseCase = getAccountUseCase(), fileDetailRepository = fileRepository)

                        useCase(parameter = UpdateFileUseCase.Parameter(id = Arb.kotlinUuid().next(), detail = detail)).shouldBeSuccess()
                    }
                }

                Then("TC-b4b5c536-1561-4a32-a836-c3a4358e907b 앞뒤 공백을 지우면 255자인 이름은 지운 값으로 받는다") {
                    val name = "a".repeat(255)
                    val detail = DiaryFileDetail(name = " $name ", title = Arb.nonBlankString().next().trim(), description = Arb.string().next().trim())
                    val fileRepository = mockk<FileDetailRepository>()
                    coEvery { fileRepository.updateDetail(id = any(), detail = any()) } returns Arb.diaryFile().next()
                    val useCase = UpdateFileUseCase(getAccountUseCase = getAccountUseCase(), fileDetailRepository = fileRepository)

                    useCase(parameter = UpdateFileUseCase.Parameter(id = Arb.kotlinUuid().next(), detail = detail)).shouldBeSuccess()

                    coVerify(exactly = 1) { fileRepository.updateDetail(id = any(), detail = detail.copy(name = name)) }
                }
            }
        }

        Given("계정이 게스트이거나 확인되지 않았다") {
            When("수정한다") {
                Then("TC-dd6a353f-2bc5-4709-a362-218ee5cdfd32 실패로 끝나고 서버에 보내지 않는다") {
                    listOf(
                        Result.success(Account.Guest),
                        Result.failure(IllegalStateException("account")),
                    ).forEach { accountResult ->
                        val fileRepository = mockk<FileDetailRepository>()
                        val useCase = UpdateFileUseCase(getAccountUseCase = getAccountUseCase(result = accountResult), fileDetailRepository = fileRepository)

                        val result = useCase(parameter = UpdateFileUseCase.Parameter(id = Arb.kotlinUuid().next(), detail = DiaryFileDetail(name = Arb.nonBlankString().next(), title = Arb.nonBlankString().next(), description = Arb.string().next())))

                        result.shouldBeFailure().shouldBeInstanceOf<IllegalStateException>()
                        coVerify(exactly = 0) { fileRepository.updateDetail(id = any(), detail = any()) }
                    }
                }
            }
        }
    })

private fun getAccountUseCase(result: Result<Account> = Result.success(Arb.accountUser().next())): GetAccountUseCase = mockk<GetAccountUseCase>().also { useCase -> every { useCase() } returns flowOf(result) }
