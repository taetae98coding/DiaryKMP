package io.github.taetae98coding.diary.domain.qr.usecase

import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.qr.Qr
import io.github.taetae98coding.diary.core.model.qr.QrDetail
import io.github.taetae98coding.diary.core.model.qr.trimmed
import io.github.taetae98coding.diary.core.testing.account.accountUser
import io.github.taetae98coding.diary.core.testing.qr.qr
import io.github.taetae98coding.diary.core.testing.qr.qrDetail
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.qr.exception.QrValueEmptyException
import io.github.taetae98coding.diary.domain.qr.exception.QrValueTooLongException
import io.github.taetae98coding.diary.domain.qr.repository.AccountQrRepository
import io.github.taetae98coding.diary.domain.sync.SyncTrigger
import io.github.taetae98coding.diary.domain.sync.usecase.RequestSyncUseCase
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.property.Arb
import io.kotest.property.arbitrary.constant
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock
import kotlin.time.Instant

class UpdateQrUseCaseTest :
    BehaviorSpec({
        Given("현재 계정과 연결된 제목 회사, 설명 출입용, QR 값 hello인 QR이 저장되어 있고 현재 시각이 고정되어 있다") {
            val account = Arb.accountUser().next()
            val stored = Arb.qr(isDeleted = false).next().copy(detail = QrDetail(title = "회사", description = "출입용", value = "hello"))
            val now = Arb.secondPrecisionInstant().next()
            val accountQrRepository = accountQrRepository(account = account, stored = stored)
            val requestSyncUseCase = requestSyncUseCase()
            val useCase =
                useCase(
                    account = account,
                    accountQrRepository = accountQrRepository,
                    requestSyncUseCase = requestSyncUseCase,
                    now = now,
                )

            When("테스트 데이터의 입력으로 수정한다") {
                Then("TC-7f4998e2-c7ea-4f83-ac01-cd0e25920a89 입력한 내용으로 수정하고 수정 시각을 기록한다") {
                    val caseList =
                        listOf(
                            QrDetail(title = " 학교 ", description = " 후문 ", value = " bye ") to QrDetail(title = "학교", description = "후문", value = "bye"),
                            QrDetail(title = "", description = "정문", value = "hello") to QrDetail(title = "회사", description = "정문", value = "hello"),
                            QrDetail(title = "  ", description = "", value = "hello") to QrDetail(title = "회사", description = "", value = "hello"),
                        )

                    caseList.forEach { (input, expected) ->
                        useCase(parameter = UpdateQrUseCase.Parameter(id = stored.id, detail = input)).shouldBeSuccess(1)

                        coVerify(exactly = 1) {
                            accountQrRepository.updateDetail(account = account, qrId = stored.id, detail = expected, updatedAt = now)
                        }
                    }
                }
            }
        }

        Given("제목 회사, 설명 출입용, QR 값 hello인 QR이 저장되어 있다") {
            val account = Arb.accountUser().next()
            val stored = Arb.qr(isDeleted = false).next().copy(detail = QrDetail(title = "회사", description = "출입용", value = "hello"))
            val accountQrRepository = accountQrRepository(account = account, stored = stored)
            val requestSyncUseCase = requestSyncUseCase()
            val useCase = useCase(account = account, accountQrRepository = accountQrRepository, requestSyncUseCase = requestSyncUseCase)

            When("제목 학교, 설명 정문, 공백 두 칸인 QR 값으로 수정한다") {
                Then("TC-d808be46-9054-4d44-892b-0b4de4d0d89e QR 내용 미입력으로 판정하고 어떤 내용도 수정하지 않는다") {
                    useCase(parameter = UpdateQrUseCase.Parameter(id = stored.id, detail = QrDetail(title = "학교", description = "정문", value = "  ")))
                        .shouldBeFailure()
                        .shouldBeInstanceOf<QrValueEmptyException>()

                    coVerify(exactly = 0) { accountQrRepository.updateDetail(account = any(), qrId = any(), detail = any(), updatedAt = any()) }
                    coVerify(exactly = 0) { requestSyncUseCase(parameter = any()) }
                }
            }
        }

        Given("제목 회사, 설명 출입용, QR 값 hello인 QR이 저장되어 있고 고칠 QR 값이 QR 하나에 담을 수 없을 만큼 길다") {
            val account = Arb.accountUser().next()
            val stored = Arb.qr(isDeleted = false).next().copy(detail = QrDetail(title = "회사", description = "출입용", value = "hello"))
            val accountQrRepository = accountQrRepository(account = account, stored = stored)
            val requestSyncUseCase = requestSyncUseCase()
            val useCase = useCase(account = account, accountQrRepository = accountQrRepository, requestSyncUseCase = requestSyncUseCase)

            When("제목 학교, 설명 정문과 그 QR 값으로 수정한다") {
                Then("TC-331c6546-2890-4602-8ee9-28c247cbaeb1 QR 값 길이 예외로 실패하고 어떤 내용도 수정하지 않는다") {
                    useCase(parameter = UpdateQrUseCase.Parameter(id = stored.id, detail = QrDetail(title = "학교", description = "정문", value = "1".repeat(7090))))
                        .shouldBeFailure()
                        .shouldBeInstanceOf<QrValueTooLongException>()

                    coVerify(exactly = 0) { accountQrRepository.updateDetail(account = any(), qrId = any(), detail = any(), updatedAt = any()) }
                    coVerify(exactly = 0) { requestSyncUseCase(parameter = any()) }
                }
            }
        }

        Given("QR 하나에 담을 수 없는 길이의 QR 값이 기록된 QR이 저장되어 있다") {
            val account = Arb.accountUser().next()
            val storedValue = "1".repeat(7090)
            val stored = Arb.qr(isDeleted = false).next().copy(detail = QrDetail(title = "회사", description = "출입용", value = storedValue))

            When("제목만 학교로 바꾸고 QR 값은 기록된 그대로 수정한다") {
                Then("TC-5077b3e9-6523-4bd4-af9f-fd5af0662d93 QR 값 길이 예외로 실패하고 어떤 내용도 수정하지 않는다") {
                    val accountQrRepository = accountQrRepository(account = account, stored = stored)
                    val useCase = useCase(account = account, accountQrRepository = accountQrRepository, requestSyncUseCase = requestSyncUseCase())

                    useCase(parameter = UpdateQrUseCase.Parameter(id = stored.id, detail = stored.detail.copy(title = "학교")))
                        .shouldBeFailure()
                        .shouldBeInstanceOf<QrValueTooLongException>()

                    coVerify(exactly = 0) { accountQrRepository.updateDetail(account = any(), qrId = any(), detail = any(), updatedAt = any()) }
                }
            }

            When("제목을 학교로 바꾸고 QR 값을 hello로 줄여 수정한다") {
                Then("TC-5077b3e9-6523-4bd4-af9f-fd5af0662d93 줄인 QR 값으로 수정한다") {
                    val accountQrRepository = accountQrRepository(account = account, stored = stored)
                    val useCase = useCase(account = account, accountQrRepository = accountQrRepository, requestSyncUseCase = requestSyncUseCase())
                    val detail = QrDetail(title = "학교", description = "출입용", value = "hello")

                    useCase(parameter = UpdateQrUseCase.Parameter(id = stored.id, detail = detail)).shouldBeSuccess()

                    coVerify(exactly = 1) { accountQrRepository.updateDetail(account = account, qrId = stored.id, detail = detail.trimmed(), updatedAt = any()) }
                }
            }
        }

        Given("동기화를 요청할 수 있는 현재 계정과 QR이 저장되어 있다") {
            val account = Arb.accountUser().next()
            val stored = Arb.qr(isDeleted = false).next()
            val requestSyncUseCase = requestSyncUseCase()
            val useCase = useCase(account = account, accountQrRepository = accountQrRepository(account = account, stored = stored), requestSyncUseCase = requestSyncUseCase)

            When("QR을 수정한다") {
                Then("TC-541e8b7e-a72b-4768-ae1e-8a46e49afb9c TC-9f38037d-9012-41e2-a0d8-2e520c4c214c 기기에 저장한 뒤 동기화를 한 번 요청한다") {
                    useCase(parameter = UpdateQrUseCase.Parameter(id = stored.id, detail = Arb.qrDetail().next())).shouldBeSuccess(1)

                    coVerify(exactly = 1) { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) }
                }
            }
        }

        Given("수정할 QR이 저장되어 있다") {
            val account = Arb.accountUser().next()
            val stored = Arb.qr(isDeleted = false).next()
            val accountQrRepository = accountQrRepository(account = account, stored = stored)
            val requestSyncUseCase = requestSyncUseCase()
            val useCase = useCase(account = account, accountQrRepository = accountQrRepository, requestSyncUseCase = requestSyncUseCase)

            When("빈 QR 값으로 수정한다") {
                Then("TC-0b9278c4-ade3-487e-8eff-073b74d09ad8 QR 내용 미입력으로 판정하고 어떤 내용도 수정하지 않는다") {
                    listOf(Arb.qrDetail(value = "").next(), Arb.qrDetail(title = "", value = "").next()).forEach { detail ->
                        useCase(parameter = UpdateQrUseCase.Parameter(id = stored.id, detail = detail))
                            .shouldBeFailure()
                            .shouldBeInstanceOf<QrValueEmptyException>()
                    }

                    coVerify(exactly = 0) { accountQrRepository.updateDetail(account = any(), qrId = any(), detail = any(), updatedAt = any()) }
                    coVerify(exactly = 0) { requestSyncUseCase(parameter = any()) }
                }
            }
        }

        Given("게스트 계정과 연결된 QR이 저장되어 있다") {
            val account = Arb.constant(Account.Guest).next()
            val stored = Arb.qr(isDeleted = false).next()
            val accountQrRepository = accountQrRepository(account = account, stored = stored)
            val useCase = useCase(account = account, accountQrRepository = accountQrRepository)

            When("QR을 수정한다") {
                Then("TC-448de895-ec55-4a6f-8a8a-e4ca87b5d5f0 게스트 계정 기준으로 기기에 반영한다") {
                    val detail = Arb.qrDetail().next().trimmed()

                    useCase(parameter = UpdateQrUseCase.Parameter(id = stored.id, detail = detail)).shouldBeSuccess(1)

                    coVerify(exactly = 1) { accountQrRepository.updateDetail(account = account, qrId = stored.id, detail = detail, updatedAt = any()) }
                }
            }
        }

        Given("수정 저장이 실패하도록 준비되어 있다") {
            val account = Arb.accountUser().next()
            val throwable = IllegalStateException(Arb.string().next())
            val accountQrRepository = mockk<AccountQrRepository>()
            coEvery { accountQrRepository.updateDetail(account = any(), qrId = any(), detail = any(), updatedAt = any()) } throws throwable
            val requestSyncUseCase = requestSyncUseCase()
            val useCase = useCase(account = account, accountQrRepository = accountQrRepository, requestSyncUseCase = requestSyncUseCase)

            When("QR을 수정한다") {
                Then("TC-62a4c7b9-793e-4460-bcaf-c67f820f1b5f 실패를 그대로 전달하고 동기화를 요청하지 않는다") {
                    useCase(parameter = UpdateQrUseCase.Parameter(id = Arb.qr(isDeleted = false).next().id, detail = Arb.qrDetail().next()))
                        .shouldBeFailure()
                        .shouldBeSameInstanceAs(throwable)

                    coVerify(exactly = 0) { requestSyncUseCase(parameter = any()) }
                }
            }
        }

        Given("현재 계정과 연결된 QR이 없도록 준비되어 있다") {
            val account = Arb.accountUser().next()
            val accountQrRepository = mockk<AccountQrRepository>()
            coEvery { accountQrRepository.updateDetail(account = account, qrId = any(), detail = any(), updatedAt = any()) } returns 0
            val useCase = useCase(account = account, accountQrRepository = accountQrRepository)

            When("QR을 수정한다") {
                Then("TC-bf951041-bfba-43bc-8ba4-54622a935849 바뀐 QR이 없음을 전달한다") {
                    useCase(parameter = UpdateQrUseCase.Parameter(id = Arb.qr(isDeleted = false).next().id, detail = Arb.qrDetail().next())).shouldBeSuccess(0)
                }
            }
        }
    }) {
    public companion object {
        private fun accountQrRepository(
            account: Account,
            stored: Qr,
        ): AccountQrRepository {
            val repository = mockk<AccountQrRepository>()
            every { repository.find(account = account, qrId = stored.id) } returns flowOf(stored)
            coEvery { repository.updateDetail(account = account, qrId = stored.id, detail = any(), updatedAt = any()) } returns 1

            return repository
        }

        private fun useCase(
            account: Account,
            accountQrRepository: AccountQrRepository,
            requestSyncUseCase: RequestSyncUseCase = requestSyncUseCase(),
            now: Instant = Arb.secondPrecisionInstant().next(),
        ): UpdateQrUseCase {
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.success(account))
            val clock = mockk<Clock>()
            every { clock.now() } returns now

            return UpdateQrUseCase(
                getAccountUseCase = getAccountUseCase,
                requestSyncUseCase = requestSyncUseCase,
                accountQrRepository = accountQrRepository,
                clock = clock,
            )
        }

        private fun requestSyncUseCase(): RequestSyncUseCase {
            val useCase = mockk<RequestSyncUseCase>()
            coEvery { useCase(parameter = any()) } returns Result.success(Unit)

            return useCase
        }
    }
}
