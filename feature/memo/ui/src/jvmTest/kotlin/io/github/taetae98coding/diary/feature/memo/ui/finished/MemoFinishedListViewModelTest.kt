@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.finished

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.memo.MemoDateTime
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.paging.appendFailingPagingData
import io.github.taetae98coding.diary.domain.memo.usecase.DeleteMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.FinishMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageFinishedMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestartMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestoreMemoUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.kotlinxLocalDate
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.uuid.Uuid

class MemoFinishedListViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-a0437ed6-af73-40b1-9476-537e4aae6df0 완료된 메모 목록 UseCase를 한 번 조회한다") {
            runTest(mainDispatcher) {
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns flowOf(Result.success(PagingData.empty()))
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase)

                viewModel.memoPagingData.test {
                    awaitItem()
                    cancelAndIgnoreRemainingEvents()
                }

                verify(exactly = 1) { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) }
            }
        }

        test("TC-1ef63eda-de50-40a0-a6a6-11efc71536e3 메모 다시 시작에 성공하면 다시 시작 Effect를 보낸다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val restartMemoUseCase = mockk<RestartMemoUseCase>()
                coEvery { restartMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(restartMemoUseCase = restartMemoUseCase)

                viewModel.effect.test {
                    viewModel.restart(id = memoId)
                    advanceUntilIdle()

                    awaitItem() shouldBe MemoFinishedListEffect.Restarted(id = memoId)
                    expectNoEvents()
                }

                coVerify(exactly = 1) { restartMemoUseCase(parameter = memoId) }
            }
        }

        test("TC-8f4f06f0-df07-4f84-9662-aa2798fcd547 메모 다시 시작이 저장되지 못하면 안내 Effect를 보내지 않고 메모가 목록에 남는다") {
            runTest(mainDispatcher) {
                val memo = Arb.memo().next()
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns flowOf(Result.success(PagingData.from(listOf(memo))))
                val restartMemoUseCase = mockk<RestartMemoUseCase>()
                coEvery { restartMemoUseCase(any()) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase, restartMemoUseCase = restartMemoUseCase)

                viewModel.effect.test {
                    viewModel.restart(id = memo.id)
                    advanceUntilIdle()

                    expectNoEvents()
                }

                viewModel.memoPagingData.test {
                    flowOf(awaitItem())
                        .asSnapshot()
                        .filterIsInstance<MemoListItem.Content>()
                        .map { item -> item.memo } shouldBe listOf(memo)
                    expectNoEvents()
                }
            }
        }

        test("TC-f8006e64-5c55-4081-b0bb-e2d694e00988 다시 시작 실행 취소는 완료를 요청하고 Effect를 보내지 않는다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val finishMemoUseCase = mockk<FinishMemoUseCase>()
                coEvery { finishMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(finishMemoUseCase = finishMemoUseCase)

                viewModel.effect.test {
                    viewModel.finish(id = memoId)
                    advanceUntilIdle()

                    expectNoEvents()
                }

                coVerify(exactly = 1) { finishMemoUseCase(parameter = memoId) }
            }
        }

        test("TC-72adc9f7-a269-41ef-a86c-ba35e313d143 메모 삭제에 성공하면 삭제 Effect를 보낸다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val deleteMemoUseCase = mockk<DeleteMemoUseCase>()
                coEvery { deleteMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(deleteMemoUseCase = deleteMemoUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = memoId)
                    advanceUntilIdle()

                    awaitItem() shouldBe MemoFinishedListEffect.Deleted(id = memoId)
                    expectNoEvents()
                }

                coVerify(exactly = 1) { deleteMemoUseCase(parameter = memoId) }
            }
        }

        test("TC-8f4f06f0-df07-4f84-9662-aa2798fcd547 메모 삭제가 저장되지 못하면 안내 Effect를 보내지 않고 메모가 목록에 남는다") {
            runTest(mainDispatcher) {
                val memo = Arb.memo().next()
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns flowOf(Result.success(PagingData.from(listOf(memo))))
                val deleteMemoUseCase = mockk<DeleteMemoUseCase>()
                coEvery { deleteMemoUseCase(any()) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase, deleteMemoUseCase = deleteMemoUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = memo.id)
                    advanceUntilIdle()

                    expectNoEvents()
                }

                viewModel.memoPagingData.test {
                    flowOf(awaitItem())
                        .asSnapshot()
                        .filterIsInstance<MemoListItem.Content>()
                        .map { item -> item.memo } shouldBe listOf(memo)
                    expectNoEvents()
                }
            }
        }

        test("TC-bd7a3c2d-71e3-477c-91c1-30055be2259b 삭제 실행 취소는 복구를 요청하고 Effect를 보내지 않는다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val restoreMemoUseCase = mockk<RestoreMemoUseCase>()
                coEvery { restoreMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(restoreMemoUseCase = restoreMemoUseCase)

                viewModel.effect.test {
                    viewModel.restore(id = memoId)
                    advanceUntilIdle()

                    expectNoEvents()
                }

                coVerify(exactly = 1) { restoreMemoUseCase(parameter = memoId) }
            }
        }

        test("TC-86ea0420-41ef-40a8-8f34-71347b0bdb40 정렬을 바꾸면 그 정렬로 목록을 다시 조회한다") {
            listOf(ListSort.TITLE, ListSort.RECENTLY_UPDATED).forEach { sort ->
                runTest(mainDispatcher) {
                    val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                    every { pageFinishedMemoUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.empty()))
                    val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase)

                    viewModel.memoPagingData.test {
                        awaitItem()

                        viewModel.select(sort = sort)

                        awaitItem()
                        cancelAndIgnoreRemainingEvents()
                    }

                    viewModel.sortUiState.test {
                        advanceUntilIdle()
                        expectMostRecentItem() shouldBe ListSortUiState(sort = sort)
                    }
                    verify(exactly = 1) { pageFinishedMemoUseCase(parameter = sort) }
                }
            }
        }

        test("TC-3699fead-e7af-4daf-b0a4-98de4ba4e490 시작 날짜가 다른 메모 묶음마다 그 날짜의 헤더를 둔다") {
            runTest(mainDispatcher) {
                val firstDate = Arb.kotlinxLocalDate().next()
                val secondDate = firstDate.plus(1, DateTimeUnit.DAY)
                val firstMemo = memoOf(dateTime = MemoDateTime.AllDay(dateRange = firstDate..firstDate))
                val secondMemo = memoOf(dateTime = MemoDateTime.AllDay(dateRange = secondDate..secondDate))
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns flowOf(Result.success(PagingData.from(listOf(firstMemo, secondMemo))))
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase)

                viewModel.memoPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe
                        listOf(
                            MemoListItem.DateHeader(date = firstDate),
                            MemoListItem.Content(memo = firstMemo),
                            MemoListItem.DateHeader(date = secondDate),
                            MemoListItem.Content(memo = secondMemo),
                        )
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-8068ed89-cbd3-49ee-bcc2-d877c3d6c82f 시작 날짜가 같고 시작 시각이 다른 메모들에는 날짜 헤더를 하나만 둔다") {
            runTest(mainDispatcher) {
                val date = Arb.kotlinxLocalDate().next()
                val morningMemo =
                    memoOf(dateTime = MemoDateTime.DateTime(start = LocalDateTime(date, LocalTime(9, 0)), endInclusive = LocalDateTime(date, LocalTime(10, 0))))
                val afternoonMemo =
                    memoOf(dateTime = MemoDateTime.DateTime(start = LocalDateTime(date, LocalTime(13, 0)), endInclusive = LocalDateTime(date, LocalTime(14, 0))))
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns
                    flowOf(Result.success(PagingData.from(listOf(morningMemo, afternoonMemo))))
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase)

                viewModel.memoPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe
                        listOf(
                            MemoListItem.DateHeader(date = date),
                            MemoListItem.Content(memo = morningMemo),
                            MemoListItem.Content(memo = afternoonMemo),
                        )
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-d798dbeb-65ec-4aec-ad4f-17fe699c5c1e 기본순이 아닌 정렬에서는 날짜 헤더를 표시하지 않는다") {
            runTest(mainDispatcher) {
                val memo =
                    Arb
                        .memo()
                        .next()
                        .let { value ->
                            value.copy(
                                detail = value.detail.copy(dateTime = MemoDateTime.AllDay(dateRange = LocalDate(2026, 1, 1)..LocalDate(2026, 1, 1))),
                            )
                        }
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(listOf(memo))))
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase)

                viewModel.memoPagingData.test {
                    val defaultItemList = flowOf(awaitItem()).asSnapshot()
                    defaultItemList.filterIsInstance<MemoListItem.DateHeader>().size shouldBe 1

                    viewModel.select(sort = ListSort.TITLE)

                    val titleItemList = flowOf(awaitItem()).asSnapshot()
                    titleItemList.filterIsInstance<MemoListItem.DateHeader>().shouldBeEmpty()
                    titleItemList.filterIsInstance<MemoListItem.Content>().map { item -> item.memo } shouldBe listOf(memo)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-579c3c20-20ad-41ac-bc8f-fa2c9586b25e 최초 조회에 실패하면 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns flowOf(Result.failure(IllegalStateException()))
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase)

                viewModel.memoPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-579c3c20-20ad-41ac-bc8f-fa2c9586b25e 추가 조회에 실패해도 이미 표시된 메모를 유지한다") {
            runTest(mainDispatcher) {
                val memoList = listOf(Arb.memo().next(), Arb.memo().next())
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns
                    appendFailingPagingData(firstPage = memoList).map { pagingData -> Result.success(pagingData) }
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase)

                val itemList =
                    flowOf(viewModel.memoPagingData.first()).asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }) {
                        appendScrollWhile { true }
                    }

                itemList.filterIsInstance<MemoListItem.Content>().map { item -> item.memo } shouldBe memoList
            }
        }

        test("TC-579c3c20-20ad-41ac-bc8f-fa2c9586b25e 다시 조회에 실패하면 이전 메모를 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val memo = Arb.memo().next()
                val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
                every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns
                    flowOf(
                        Result.success(PagingData.from(listOf(memo))),
                        Result.failure(IllegalStateException()),
                    )
                val viewModel = viewModel(pageFinishedMemoUseCase = pageFinishedMemoUseCase)

                viewModel.memoPagingData.test {
                    advanceUntilIdle()

                    flowOf(expectMostRecentItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    public companion object {
        private fun memoOf(dateTime: MemoDateTime): Memo = Arb.memo().next().let { memo -> memo.copy(detail = memo.detail.copy(dateTime = dateTime)) }

        private fun viewModel(
            pageFinishedMemoUseCase: PageFinishedMemoUseCase = finishedMemoUseCase(),
            restartMemoUseCase: RestartMemoUseCase = mockk(),
            finishMemoUseCase: FinishMemoUseCase = mockk(),
            deleteMemoUseCase: DeleteMemoUseCase = mockk(),
            restoreMemoUseCase: RestoreMemoUseCase = mockk(),
        ): MemoFinishedListViewModel =
            MemoFinishedListViewModel(
                savedStateHandle = SavedStateHandle(),
                pageFinishedMemoUseCase = pageFinishedMemoUseCase,
                restartMemoUseCase = restartMemoUseCase,
                finishMemoUseCase = finishMemoUseCase,
                deleteMemoUseCase = deleteMemoUseCase,
                restoreMemoUseCase = restoreMemoUseCase,
            )

        private fun finishedMemoUseCase(): PageFinishedMemoUseCase {
            val pageFinishedMemoUseCase = mockk<PageFinishedMemoUseCase>()
            every { pageFinishedMemoUseCase(parameter = ListSort.DEFAULT) } returns emptyFlow()

            return pageFinishedMemoUseCase
        }
    }
}
