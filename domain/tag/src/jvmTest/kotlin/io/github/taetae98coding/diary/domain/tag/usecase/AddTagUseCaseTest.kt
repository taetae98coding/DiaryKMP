package io.github.taetae98coding.diary.domain.tag.usecase

import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.core.model.tag.trimmed
import io.github.taetae98coding.diary.core.testing.account.accountUser
import io.github.taetae98coding.diary.core.testing.tag.tagDetail
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.sync.SyncTrigger
import io.github.taetae98coding.diary.domain.sync.usecase.RequestSyncUseCase
import io.github.taetae98coding.diary.domain.tag.exception.TagTitleBlankException
import io.github.taetae98coding.diary.domain.tag.repository.AccountTagRepository
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class AddTagUseCaseTest :
    BehaviorSpec({
        listOf(
            "" to "빈 제목",
            "   " to "공백 문자로만 이루어진 제목",
        ).forEach { (blankTitle, label) ->
            Given("$label 이 입력되어 있다") {
                val getAccountUseCase = mockk<GetAccountUseCase>()
                val requestSyncUseCase = mockk<RequestSyncUseCase>()
                val accountTagRepository = mockk<AccountTagRepository>(relaxed = true)
                val useCase =
                    AddTagUseCase(
                        getAccountUseCase = getAccountUseCase,
                        requestSyncUseCase = requestSyncUseCase,
                        accountTagRepository = accountTagRepository,
                        clock = Clock.System,
                    )

                When("태그를 추가한다") {
                    Then("TC-e22777d8-af82-4f13-940c-e2d3c9f04fee 제목 공백 예외로 실패하고 태그를 저장하지 않는다") {
                        val detail =
                            Arb
                                .tagDetail()
                                .next()
                                .trimmed()
                                .copy(title = blankTitle)

                        val result = useCase(parameter = AddTagUseCase.Parameter(detail = detail))

                        result.shouldBeFailure().shouldBeInstanceOf<TagTitleBlankException>()
                        verify(exactly = 0) { getAccountUseCase() }
                        coVerify(exactly = 0) { accountTagRepository.upsert(account = any(), tag = any(), linkedTagIdSet = any()) }
                        coVerify(exactly = 0) { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) }
                    }
                }
            }
        }

        Given("현재 계정이 준비되어 있다") {
            val account = Arb.accountUser().next()
            val tagSlot = slot<Tag>()
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.success(account))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            coEvery { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) } returns Result.success(Unit)
            val accountTagRepository = mockk<AccountTagRepository>()
            coEvery { accountTagRepository.upsert(account = account, tag = capture(tagSlot), linkedTagIdSet = any()) } just Runs
            val now = Arb.secondPrecisionInstant().next()
            val clock = mockk<Clock>()
            every { clock.now() } returns now
            val useCase =
                AddTagUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountTagRepository = accountTagRepository,
                    clock = clock,
                )

            When("공백이 아닌 제목으로 태그를 추가한다") {
                Then("TC-6b189131-ffb1-40b3-af1f-3a299eddae0e 현재 계정과 연결된 고유한 태그로 저장한다") {
                    val firstDetail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(title = nonBlankTitle())
                    val secondDetail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(title = nonBlankTitle())

                    val firstId = useCase(parameter = AddTagUseCase.Parameter(detail = firstDetail)).shouldBeSuccess()
                    val secondId = useCase(parameter = AddTagUseCase.Parameter(detail = secondDetail)).shouldBeSuccess()

                    firstId shouldNotBe Uuid.NIL
                    secondId shouldNotBe Uuid.NIL
                    firstId shouldNotBe secondId
                    coVerify(exactly = 2) { accountTagRepository.upsert(account = account, tag = any(), linkedTagIdSet = any()) }
                }

                Then("TC-a16e1dca-972f-4c12-af5e-8a2539ac5d9e 입력한 이모지, 제목, 설명, 컬러를 그대로 저장한다") {
                    val detail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(title = nonBlankTitle())

                    val result = useCase(parameter = AddTagUseCase.Parameter(detail = detail))

                    result.shouldBeSuccess(tagSlot.captured.id)
                    tagSlot.captured.detail shouldBe detail
                }

                Then("TC-dc02d352-5fd2-4457-84aa-e10470dda454 이모지, 제목과 설명은 앞뒤 공백을 지워 저장한다") {
                    useCase(parameter = AddTagUseCase.Parameter(detail = Arb.tagDetail().next().copy(emoji = " 🎉 ", title = " 여행 ", description = "  가족  "))).shouldBeSuccess()

                    tagSlot.captured.detail.emoji shouldBe "🎉"
                    tagSlot.captured.detail.title shouldBe "여행"
                    tagSlot.captured.detail.description shouldBe "가족"
                }

                Then("TC-54afbe51-7aa0-43a8-b26f-4655006c1a24 이모지를 입력하지 않아도 이모지가 빈 태그로 저장한다") {
                    val detail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(emoji = "", title = nonBlankTitle())

                    val result = useCase(parameter = AddTagUseCase.Parameter(detail = detail))

                    result.shouldBeSuccess(tagSlot.captured.id)
                    tagSlot.captured.detail.emoji shouldBe ""
                    tagSlot.captured.detail shouldBe detail
                }

                Then("TC-8218e34f-cf4d-4e9c-b8f4-e2ff033dd1bb 설명을 입력하지 않아도 설명이 빈 태그로 저장한다") {
                    val detail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(title = nonBlankTitle(), description = "")

                    val result = useCase(parameter = AddTagUseCase.Parameter(detail = detail))

                    result.shouldBeSuccess(tagSlot.captured.id)
                    tagSlot.captured.detail.description shouldBe ""
                    tagSlot.captured.detail shouldBe detail
                }

                Then("TC-f9dcded9-62bf-4629-93c1-3ffffb06725e 미완료·미삭제 상태와 추가 시각을 저장한다") {
                    val detail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(title = nonBlankTitle())

                    useCase(parameter = AddTagUseCase.Parameter(detail = detail)).shouldBeSuccess()

                    tagSlot.captured.isFinished shouldBe false
                    tagSlot.captured.isDeleted shouldBe false
                    tagSlot.captured.createdAt shouldBe now
                    tagSlot.captured.updatedAt shouldBe now
                }
            }
        }

        Given("연결할 태그를 고를 수 있는 상태로 현재 계정이 준비되어 있다") {
            val account = Arb.accountUser().next()
            val tagSlot = slot<Tag>()
            val linkedTagIdSetSlot = slot<Set<Uuid>>()
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.success(account))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            coEvery { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) } returns Result.success(Unit)
            val accountTagRepository = mockk<AccountTagRepository>()
            coEvery {
                accountTagRepository.upsert(
                    account = account,
                    tag = capture(tagSlot),
                    linkedTagIdSet = capture(linkedTagIdSetSlot),
                )
            } just Runs
            val clock = mockk<Clock>()
            every { clock.now() } returns Arb.secondPrecisionInstant().next()
            val useCase =
                AddTagUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountTagRepository = accountTagRepository,
                    clock = clock,
                )

            When("고른 태그와 함께 태그를 추가한다") {
                Then("TC-1e53dccb-f364-43cc-9777-8428a3247b7c 고른 태그를 도착 태그로 하는 연결을 새 태그와 함께 저장한다") {
                    val detail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(title = nonBlankTitle())
                    val linkedTagIdSet = List(2) { Arb.kotlinUuid().next() }.toSet()

                    val result =
                        useCase(
                            parameter = AddTagUseCase.Parameter(detail = detail, linkedTagIdSet = linkedTagIdSet),
                        )

                    result.shouldBeSuccess(tagSlot.captured.id)
                    linkedTagIdSetSlot.captured shouldBe linkedTagIdSet
                }
            }

            When("태그를 하나도 고르지 않고 태그를 추가한다") {
                Then("TC-371e7073-94f7-479b-b893-d95ed346f26d 연결 없이 태그를 저장한다") {
                    val detail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(title = nonBlankTitle())

                    val result = useCase(parameter = AddTagUseCase.Parameter(detail = detail))

                    result.shouldBeSuccess(tagSlot.captured.id)
                    linkedTagIdSetSlot.captured.shouldBeEmpty()
                }
            }
        }

        Given("계정 조회가 실패하도록 준비되어 있다") {
            val throwable = IllegalStateException(Arb.string().next())
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.failure(throwable))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            val accountTagRepository = mockk<AccountTagRepository>(relaxed = true)
            val useCase =
                AddTagUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountTagRepository = accountTagRepository,
                    clock = Clock.System,
                )

            When("공백이 아닌 제목으로 태그를 추가한다") {
                Then("TC-8b2ffaae-1e63-44a2-a189-983f26c2ea3b 계정 조회 실패를 전달하고 태그를 저장하지 않는다") {
                    val detail =
                        Arb
                            .tagDetail()
                            .next()
                            .trimmed()
                            .copy(title = nonBlankTitle())

                    val result = useCase(parameter = AddTagUseCase.Parameter(detail = detail))

                    result.shouldBeFailure() shouldBeSameInstanceAs throwable
                    coVerify(exactly = 0) { accountTagRepository.upsert(account = any(), tag = any(), linkedTagIdSet = any()) }
                    coVerify(exactly = 0) { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) }
                }
            }
        }

        Given("태그 저장과 동기화 요청이 성공하도록 준비되어 있다") {
            val account = Arb.accountUser().next()
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.success(account))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            coEvery { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) } returns Result.success(Unit)
            val accountTagRepository = mockk<AccountTagRepository>()
            coEvery { accountTagRepository.upsert(account = account, tag = any(), linkedTagIdSet = any()) } just Runs
            val clock = mockk<Clock>()
            every { clock.now() } returns Arb.secondPrecisionInstant().next()
            val useCase =
                AddTagUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountTagRepository = accountTagRepository,
                    clock = clock,
                )

            When("공백이 아닌 제목으로 태그를 추가한다") {
                Then("TC-541e8b7e-a72b-4768-ae1e-8a46e49afb9c TC-fc0efa55-9c70-44bb-ae31-8eeaec53668f 태그를 기기에 저장한 뒤 동기화를 한 번 요청한다") {
                    val result =
                        useCase(
                            parameter =
                                AddTagUseCase.Parameter(
                                    detail =
                                        Arb
                                            .tagDetail()
                                            .next()
                                            .trimmed()
                                            .copy(title = nonBlankTitle()),
                                ),
                        )

                    result.shouldBeSuccess()
                    coVerifyOrder {
                        accountTagRepository.upsert(account = account, tag = any(), linkedTagIdSet = any())
                        requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED)
                    }
                    coVerify(exactly = 1) { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) }
                }
            }
        }

        Given("태그 저장은 성공하지만 서버 반영이 실패하도록 준비되어 있다") {
            val account = Arb.accountUser().next()
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.success(account))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            coEvery { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) } returns Result.failure(IllegalStateException(Arb.string().next()))
            val tagSlot = slot<Tag>()
            val accountTagRepository = mockk<AccountTagRepository>()
            coEvery { accountTagRepository.upsert(account = account, tag = capture(tagSlot), linkedTagIdSet = any()) } just Runs
            val clock = mockk<Clock>()
            every { clock.now() } returns Arb.secondPrecisionInstant().next()
            val useCase =
                AddTagUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountTagRepository = accountTagRepository,
                    clock = clock,
                )

            When("공백이 아닌 제목으로 태그를 추가한다") {
                Then("TC-96b04aa8-21c9-43f0-bfda-3adcab0b7862 추가는 성공으로 전달되고 저장한 태그를 되돌리지 않는다") {
                    val tagId =
                        useCase(
                            parameter =
                                AddTagUseCase.Parameter(
                                    detail =
                                        Arb
                                            .tagDetail()
                                            .next()
                                            .trimmed()
                                            .copy(title = nonBlankTitle()),
                                ),
                        ).shouldBeSuccess()

                    tagSlot.captured.id shouldBe tagId
                    tagSlot.captured.isDeleted shouldBe false
                    coVerify(exactly = 1) { accountTagRepository.upsert(account = account, tag = any(), linkedTagIdSet = any()) }
                }
            }
        }

        Given("계정이 게스트 상태로 준비되어 있다") {
            val getAccountUseCase = mockk<GetAccountUseCase>()
            every { getAccountUseCase() } returns flowOf(Result.success(Account.Guest))
            val requestSyncUseCase = mockk<RequestSyncUseCase>()
            coEvery { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) } returns Result.success(Unit)
            val accountTagRepository = mockk<AccountTagRepository>()
            coEvery { accountTagRepository.upsert(account = Account.Guest, tag = any(), linkedTagIdSet = any()) } just Runs
            val clock = mockk<Clock>()
            every { clock.now() } returns Arb.secondPrecisionInstant().next()
            val useCase =
                AddTagUseCase(
                    getAccountUseCase = getAccountUseCase,
                    requestSyncUseCase = requestSyncUseCase,
                    accountTagRepository = accountTagRepository,
                    clock = clock,
                )

            When("공백이 아닌 제목으로 태그를 추가한다") {
                Then("TC-197cc6ba-39d2-4103-9201-6f475c8ff995 게스트 계정으로 기기에 저장하고 추가를 성공으로 전달하며 서버 반영 여부는 동기화 요청에 맡긴다") {
                    useCase(
                        parameter =
                            AddTagUseCase.Parameter(
                                detail =
                                    Arb
                                        .tagDetail()
                                        .next()
                                        .trimmed()
                                        .copy(title = nonBlankTitle()),
                            ),
                    ).shouldBeSuccess()

                    coVerify(exactly = 1) { accountTagRepository.upsert(account = Account.Guest, tag = any(), linkedTagIdSet = any()) }
                    coVerify(exactly = 1) { requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED) }
                }
            }
        }
    }) {
    public companion object {
        private fun nonBlankTitle(): String = "title-${Arb.string().next()}".trim()
    }
}
