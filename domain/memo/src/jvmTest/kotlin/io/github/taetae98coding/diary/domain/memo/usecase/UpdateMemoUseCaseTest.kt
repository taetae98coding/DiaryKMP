package io.github.taetae98coding.diary.domain.memo.usecase

import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.memo.MemoDateTime
import io.github.taetae98coding.diary.core.model.memo.MemoDetail
import io.github.taetae98coding.diary.core.model.memo.trimmed
import io.github.taetae98coding.diary.core.testing.account.accountUser
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.memo.memoDateTimeAllDay
import io.github.taetae98coding.diary.core.testing.memo.memoDateTimeDateTime
import io.github.taetae98coding.diary.core.testing.memo.memoDetail
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.memo.repository.AccountMemoRepository
import io.github.taetae98coding.diary.domain.sync.SyncTrigger
import io.github.taetae98coding.diary.domain.sync.usecase.RequestSyncUseCase
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class UpdateMemoUseCaseTest :
    BehaviorSpec({
        listOf(
            "" to "빈 제목",
            "   " to "공백 문자로만 이루어진 제목",
        ).forEach { (blankTitle, label) ->
            Given("$label 으로 수정하고 기존 메모에 저장된 제목이 있다") {
                val account = Arb.accountUser().next()
                val now = Arb.secondPrecisionInstant().next()
                val memoId = Arb.kotlinUuid().next()
                val storedMemo =
                    Arb
                        .memo()
                        .next()
                        .let { memo -> memo.copy(detail = memo.detail.trimmed()) }
                        .copy(
                            updatedAt = Arb.secondPrecisionInstant().next(),
                            createdAt = Arb.secondPrecisionInstant().next(),
                        )
                val detailSlot = slot<MemoDetail>()
                val getAccountUseCase = mockk<GetAccountUseCase>()
                every { getAccountUseCase() } returns flowOf(Result.success(account))
                val requestSyncUseCase = mockk<RequestSyncUseCase>()
                coEvery { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) } returns Result.success(Unit)
                val accountMemoRepository = mockk<AccountMemoRepository>()
                every { accountMemoRepository.find(account = account, memoId = memoId) } returns flowOf(storedMemo)
                coEvery {
                    accountMemoRepository.updateDetail(account = account, memoId = memoId, detail = capture(detailSlot), updatedAt = any())
                } returns 1
                val clock = mockk<Clock>()
                every { clock.now() } returns now
                val useCase =
                    UpdateMemoUseCase(
                        getAccountUseCase = getAccountUseCase,
                        requestSyncUseCase = requestSyncUseCase,
                        accountMemoRepository = accountMemoRepository,
                        clock = clock,
                    )

                When("설명, 컬러, 기간만 바꿔 수정한다") {
                    Then("TC-0e2363e3-7060-411c-bf08-8b868bdffec3 기존 제목을 유지하고 설명, 컬러, 기간은 수정한 내용으로 저장한다") {
                        val detail =
                            Arb
                                .memoDetail()
                                .next()
                                .trimmed()
                                .copy(title = blankTitle)

                        val result = useCase(parameter = UpdateMemoUseCase.Parameter(id = memoId, detail = detail))

                        result.shouldBeSuccess(1)
                        detailSlot.captured.title shouldBe storedMemo.detail.title
                        detailSlot.captured.description shouldBe detail.description
                        detailSlot.captured.color shouldBe detail.color
                        detailSlot.captured.dateTime shouldBe detail.dateTime
                    }
                }
            }
        }

        Given("로그인한 계정과 현재 시각이 준비되어 있다") {
            val account = Arb.accountUser().next()
            val now = Arb.secondPrecisionInstant().next()
            val memoId = Arb.kotlinUuid().next()
            val detailSlot = slot<MemoDetail>()
            val updatedAtSlot = slot<Instant>()
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.success(account))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            coEvery { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) } returns Result.success(Unit)
            val accountMemoRepository = mockk<AccountMemoRepository>()
            coEvery {
                accountMemoRepository.updateDetail(
                    account = account,
                    memoId = memoId,
                    detail = capture(detailSlot),
                    updatedAt = capture(updatedAtSlot),
                )
            } returns 1
            val clock = mockk<Clock>()
            every { clock.now() } returns now
            val useCase =
                UpdateMemoUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountMemoRepository = accountMemoRepository,
                    clock = clock,
                )

            When("공백이 아닌 제목으로 메모를 수정한다") {
                Then("TC-c72ce1a3-4efa-4763-a33d-3e0802a2afd4 제목, 설명, 컬러와 저장 시각으로 현재 계정의 메모를 갱신한다") {
                    val detail =
                        Arb
                            .memoDetail()
                            .next()
                            .copy(title = "title-${Arb.string().next()}")
                            .trimmed()

                    val result = useCase(parameter = UpdateMemoUseCase.Parameter(id = memoId, detail = detail))

                    result.shouldBeSuccess(1)
                    coVerify(exactly = 1) {
                        accountMemoRepository.updateDetail(account = account, memoId = memoId, detail = any(), updatedAt = any())
                    }
                    detailSlot.captured shouldBe detail
                    updatedAtSlot.captured shouldBe now
                }

                Then("TC-c842331b-bb94-4a60-8045-e611340644bf 제목과 설명은 앞뒤 공백을 지워 저장한다") {
                    useCase(parameter = UpdateMemoUseCase.Parameter(id = memoId, detail = Arb.memoDetail().next().copy(title = " 회의록 ", description = "  안건  "))).shouldBeSuccess(1)

                    detailSlot.captured.title shouldBe "회의록"
                    detailSlot.captured.description shouldBe "안건"
                }

                Then("TC-5492d840-0f80-427f-a299-510d1bfea856 수정한 기간이 저장에 반영된다") {
                    listOf(
                        Arb.memoDateTimeAllDay().next(),
                        Arb.memoDateTimeDateTime().next(),
                        null,
                    ).forEach { dateTime ->
                        val detail =
                            Arb.memoDetail().next().copy(
                                title = "title-${Arb.string().next()}",
                                dateTime = dateTime,
                            )

                        val result = useCase(parameter = UpdateMemoUseCase.Parameter(id = memoId, detail = detail))

                        result.shouldBeSuccess(1)
                        detailSlot.captured.dateTime shouldBe dateTime
                    }
                }
            }
        }

        Given("계정 조회가 실패하도록 준비되어 있다") {
            val throwable = IllegalStateException(Arb.string().next())
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.failure(throwable))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            val accountMemoRepository = mockk<AccountMemoRepository>(relaxed = true)
            val clock = mockk<Clock>(relaxed = true)
            val useCase =
                UpdateMemoUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountMemoRepository = accountMemoRepository,
                    clock = clock,
                )

            When("공백이 아닌 제목으로 메모를 수정한다") {
                Then("계정 조회 실패를 전달하고 수정하지 않는다") {
                    val parameter =
                        UpdateMemoUseCase.Parameter(
                            id = Arb.kotlinUuid().next(),
                            detail = Arb.memoDetail().next().copy(title = "title-${Arb.string().next()}"),
                        )

                    val result = useCase(parameter = parameter)

                    result.shouldBeFailure() shouldBeSameInstanceAs throwable
                    coVerify(exactly = 0) {
                        accountMemoRepository.updateDetail(account = any(), memoId = any(), detail = any(), updatedAt = any())
                    }
                    coVerify(exactly = 0) { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) }
                }
            }
        }

        Given("메모 수정과 동기화 요청이 성공하도록 준비되어 있다") {
            val account = Arb.accountUser().next()
            val memoId = Arb.kotlinUuid().next()
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.success(account))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            coEvery { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) } returns Result.success(Unit)
            val accountMemoRepository = mockk<AccountMemoRepository>()
            coEvery {
                accountMemoRepository.updateDetail(account = account, memoId = memoId, detail = any(), updatedAt = any())
            } returns 1
            val clock = mockk<Clock>()
            every { clock.now() } returns Arb.secondPrecisionInstant().next()
            val useCase =
                UpdateMemoUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountMemoRepository = accountMemoRepository,
                    clock = clock,
                )

            When("공백이 아닌 제목으로 메모를 수정한다") {
                Then("TC-541e8b7e-a72b-4768-ae1e-8a46e49afb9c 메모 갱신 후 동기화를 한 번 요청한다") {
                    val detail = Arb.memoDetail().next().copy(title = "title-${Arb.string().next()}")

                    val result = useCase(parameter = UpdateMemoUseCase.Parameter(id = memoId, detail = detail))

                    result.shouldBeSuccess(1)
                    coVerifyOrder {
                        accountMemoRepository.updateDetail(account = account, memoId = memoId, detail = any(), updatedAt = any())
                        requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED)
                    }
                    coVerify(exactly = 1) { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) }
                }
            }
        }
    })
