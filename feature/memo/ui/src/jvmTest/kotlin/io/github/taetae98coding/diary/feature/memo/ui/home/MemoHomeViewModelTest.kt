@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.memo.list.MemoListEffect
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.memo.MemoDateTime
import io.github.taetae98coding.diary.core.model.memo.MemoDetail
import io.github.taetae98coding.diary.core.model.memo.MemoExistenceFilter
import io.github.taetae98coding.diary.core.model.memo.MemoFilterExistence
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.memo.memoDetail
import io.github.taetae98coding.diary.core.testing.paging.appendFailingPagingData
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.memo.usecase.DeleteMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.FinishMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoExistenceFilterUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoFilterTagIdUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoFilterUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestartMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestoreMemoUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import kotlin.uuid.Uuid

class MemoHomeViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("메모 완료에 성공하면 완료 Effect를 보낸다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val finishMemoUseCase = mockk<FinishMemoUseCase>()
                coEvery { finishMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(finishMemoUseCase = finishMemoUseCase)

                viewModel.effect.test {
                    viewModel.finish(id = memoId)
                    advanceUntilIdle()

                    awaitItem() shouldBe MemoListEffect.Finished(id = memoId)
                    expectNoEvents()
                }

                coVerify(exactly = 1) { finishMemoUseCase(parameter = memoId) }
            }
        }

        test("TC-95961ff0-bb2e-4dbf-bf66-a89280ed7fbd 메모 완료가 저장되지 못하면 안내 Effect를 보내지 않고 메모가 목록에 남는다") {
            runTest(mainDispatcher) {
                val memo = datedMemo()
                val pageMemoUseCase = mockk<PageMemoUseCase>()
                every { pageMemoUseCase(parameter = ListSort.DEFAULT) } returns flowOf(Result.success(PagingData.from(listOf(memo))))
                val finishMemoUseCase = mockk<FinishMemoUseCase>()
                coEvery { finishMemoUseCase(any()) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(pageMemoUseCase = pageMemoUseCase, finishMemoUseCase = finishMemoUseCase)

                viewModel.effect.test {
                    viewModel.finish(id = memo.id)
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

        test("완료 실행 취소는 완료 취소를 요청하고 Effect를 보내지 않는다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val restartMemoUseCase = mockk<RestartMemoUseCase>()
                coEvery { restartMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(restartMemoUseCase = restartMemoUseCase)

                viewModel.effect.test {
                    viewModel.restart(id = memoId)
                    advanceUntilIdle()

                    expectNoEvents()
                }

                coVerify(exactly = 1) { restartMemoUseCase(parameter = memoId) }
            }
        }

        test("메모 삭제에 성공하면 삭제 Effect를 보낸다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val deleteMemoUseCase = mockk<DeleteMemoUseCase>()
                coEvery { deleteMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(deleteMemoUseCase = deleteMemoUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = memoId)
                    advanceUntilIdle()

                    awaitItem() shouldBe MemoListEffect.Deleted(id = memoId)
                    expectNoEvents()
                }

                coVerify(exactly = 1) { deleteMemoUseCase(parameter = memoId) }
            }
        }

        test("TC-95961ff0-bb2e-4dbf-bf66-a89280ed7fbd 메모 삭제가 저장되지 못하면 안내 Effect를 보내지 않고 메모가 목록에 남는다") {
            runTest(mainDispatcher) {
                val memo = datedMemo()
                val pageMemoUseCase = mockk<PageMemoUseCase>()
                every { pageMemoUseCase(parameter = ListSort.DEFAULT) } returns flowOf(Result.success(PagingData.from(listOf(memo))))
                val deleteMemoUseCase = mockk<DeleteMemoUseCase>()
                coEvery { deleteMemoUseCase(any()) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(pageMemoUseCase = pageMemoUseCase, deleteMemoUseCase = deleteMemoUseCase)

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

        test("삭제 실행 취소는 복구를 요청하고 Effect를 보내지 않는다") {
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

        test("MemoHome 목록 UseCase를 한 번 조회한다") {
            runTest(mainDispatcher) {
                val pageMemoUseCase = mockk<PageMemoUseCase>()
                every { pageMemoUseCase(parameter = ListSort.DEFAULT) } returns
                    flowOf(Result.success(PagingData.empty()))
                val viewModel =
                    viewModel(
                        pageMemoUseCase = pageMemoUseCase,
                    )

                viewModel.memoPagingData.test {
                    awaitItem()
                    cancelAndIgnoreRemainingEvents()
                }

                verify(exactly = 1) { pageMemoUseCase(parameter = ListSort.DEFAULT) }
            }
        }

        test("선택한 태그가 있으면 필터 적용 상태를 노출한다") {
            runTest(mainDispatcher) {
                val selectedTagList = listOf(tag())
                val viewModel =
                    viewModel(
                        getMemoFilterUseCase =
                            filterUseCase(
                                filterFlow =
                                    flowOf(
                                        Result.success(selectedTagList),
                                    ),
                            ),
                    )

                viewModel.filterUiState.test {
                    awaitItem() shouldBe MemoHomeScaffoldFilterUiState(isLoaded = false)
                    advanceUntilIdle()
                    awaitItem() shouldBe MemoHomeScaffoldFilterUiState(selectedTagIdSet = selectedTagList.map { tag -> tag.id }.toSet())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("선택한 태그가 선택할 수 없게 되어도 목록 위치 되돌림 기준은 바뀌지 않는다") {
            runTest(mainDispatcher) {
                val selectedTag = tag()
                val filterFlow = MutableStateFlow(Result.success(listOf(selectedTag)))
                val viewModel =
                    viewModel(
                        getMemoFilterUseCase = filterUseCase(filterFlow = filterFlow),
                        getMemoFilterTagIdUseCase = filterTagIdUseCase(tagIdSetFlow = flowOf(Result.success(setOf(selectedTag.id)))),
                    )

                viewModel.filterUiState.test {
                    awaitItem()
                    advanceUntilIdle()
                    val selected = expectMostRecentItem()

                    filterFlow.value = Result.success(emptyList())
                    advanceUntilIdle()
                    val ignored = awaitItem()

                    ignored.isApplied shouldBe false
                    ignored.listQueryFilter shouldBe selected.listQueryFilter
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("저장된 선택이 바뀌면 목록 위치 되돌림 기준도 바뀐다") {
            runTest(mainDispatcher) {
                val firstTagId = Arb.kotlinUuid().next()
                val secondTagId = Arb.kotlinUuid().next()
                val tagIdSetFlow = MutableStateFlow(Result.success(setOf(firstTagId)))
                val viewModel =
                    viewModel(
                        getMemoFilterUseCase = filterUseCase(filterFlow = flowOf(Result.success(emptyList()))),
                        getMemoFilterTagIdUseCase = filterTagIdUseCase(tagIdSetFlow = tagIdSetFlow),
                    )

                viewModel.filterUiState.test {
                    awaitItem()
                    advanceUntilIdle()
                    expectMostRecentItem().listQueryFilter?.storedTagIdSet shouldBe setOf(firstTagId)

                    tagIdSetFlow.value = Result.success(setOf(firstTagId, secondTagId))
                    advanceUntilIdle()

                    awaitItem().listQueryFilter?.storedTagIdSet shouldBe setOf(firstTagId, secondTagId)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("필터 조회에 실패하면 적용되지 않은 상태를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        getMemoFilterUseCase =
                            filterUseCase(
                                filterFlow = flowOf(Result.failure(IllegalStateException())),
                            ),
                    )

                viewModel.filterUiState.test {
                    awaitItem() shouldBe MemoHomeScaffoldFilterUiState(isLoaded = false)
                    advanceUntilIdle()
                    awaitItem() shouldBe MemoHomeScaffoldFilterUiState()
                    expectNoEvents()
                }
            }
        }

        test("유무 필터를 고르면 필터가 적용된 상태를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        getMemoFilterUseCase = filterUseCase(filterFlow = flowOf(Result.success(emptyList()))),
                        getMemoExistenceFilterUseCase =
                            existenceFilterUseCase(
                                existenceFlow =
                                    flowOf(
                                        Result.success(MemoExistenceFilter(date = MemoFilterExistence.EXIST)),
                                    ),
                            ),
                    )

                viewModel.filterUiState.test {
                    awaitItem() shouldBe MemoHomeScaffoldFilterUiState(isLoaded = false)
                    advanceUntilIdle()
                    awaitItem() shouldBe MemoHomeScaffoldFilterUiState(existence = MemoExistenceFilter(date = MemoFilterExistence.EXIST))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("유무 필터 조회에 실패하면 적용되지 않은 상태를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        getMemoFilterUseCase = filterUseCase(filterFlow = flowOf(Result.success(emptyList()))),
                        getMemoExistenceFilterUseCase =
                            existenceFilterUseCase(
                                existenceFlow = flowOf(Result.failure(IllegalStateException())),
                            ),
                    )

                viewModel.filterUiState.test {
                    awaitItem() shouldBe MemoHomeScaffoldFilterUiState(isLoaded = false)
                    advanceUntilIdle()
                    awaitItem() shouldBe MemoHomeScaffoldFilterUiState()
                    expectNoEvents()
                }
            }
        }

        test("TC-7ab7b9e7-1d38-4e85-8468-5ebff35fc3c1 처음 정렬은 기본순이다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel()

                viewModel.sortUiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.DEFAULT)
                }
            }
        }

        test("TC-05f23b36-25e5-4d03-bf02-9aa3bde8c1a3 정렬을 바꾸면 그 정렬로 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val pageMemoUseCase = mockk<PageMemoUseCase>()
                every { pageMemoUseCase(parameter = ListSort.DEFAULT) } returns flowOf(Result.success(PagingData.empty()))
                every { pageMemoUseCase(parameter = ListSort.TITLE) } returns flowOf(Result.success(PagingData.empty()))
                val viewModel = viewModel(pageMemoUseCase = pageMemoUseCase)

                viewModel.memoPagingData.test {
                    awaitItem()

                    viewModel.select(sort = ListSort.TITLE)

                    awaitItem()
                    cancelAndIgnoreRemainingEvents()
                }

                viewModel.sortUiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.TITLE)
                }
                verify(exactly = 1) { pageMemoUseCase(parameter = ListSort.TITLE) }
            }
        }

        test("TC-284cde2c-ca94-4294-b853-451659358510 기본순이 아닌 정렬에서는 날짜 헤더를 표시하지 않는다") {
            runTest(mainDispatcher) {
                val memo = datedMemo()
                val pageMemoUseCase = mockk<PageMemoUseCase>()
                every { pageMemoUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(listOf(memo))))
                val viewModel = viewModel(pageMemoUseCase = pageMemoUseCase)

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

        test("TC-e6e2ae08-6e73-4a51-a80c-edc4a8222c77 처음 불러오기에 실패하면 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val pageMemoUseCase = mockk<PageMemoUseCase>()
                every { pageMemoUseCase(parameter = ListSort.DEFAULT) } returns
                    flowOf(Result.failure(IllegalStateException()))
                val viewModel = viewModel(pageMemoUseCase = pageMemoUseCase)

                viewModel.memoPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-e6e2ae08-6e73-4a51-a80c-edc4a8222c77 이어서 불러오기에 실패해도 앞서 불러온 메모를 유지한다") {
            runTest(mainDispatcher) {
                val memoList = listOf(Arb.memo().next(), Arb.memo().next())
                val pageMemoUseCase = mockk<PageMemoUseCase>()
                every { pageMemoUseCase(parameter = ListSort.DEFAULT) } returns
                    appendFailingPagingData(firstPage = memoList).map { pagingData -> Result.success(pagingData) }
                val viewModel = viewModel(pageMemoUseCase = pageMemoUseCase)

                val itemList =
                    flowOf(viewModel.memoPagingData.first()).asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }) {
                        appendScrollWhile { true }
                    }

                itemList.filterIsInstance<MemoListItem.Content>().map { item -> item.memo } shouldBe memoList
            }
        }

        test("TC-e6e2ae08-6e73-4a51-a80c-edc4a8222c77 메모가 보이는 목록을 다시 불러오다 실패하면 앞서 보이던 메모를 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val memo = Arb.memo().next()
                val pageMemoUseCase = mockk<PageMemoUseCase>()
                every { pageMemoUseCase(parameter = ListSort.DEFAULT) } returns
                    flowOf(
                        Result.success(PagingData.from(listOf(memo))),
                        Result.failure(IllegalStateException()),
                    )
                val viewModel = viewModel(pageMemoUseCase = pageMemoUseCase)

                viewModel.memoPagingData.test {
                    advanceUntilIdle()

                    flowOf(expectMostRecentItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    public companion object {
        private fun viewModel(
            getMemoFilterUseCase: GetMemoFilterUseCase = filterUseCase(filterFlow = emptyFlow()),
            getMemoFilterTagIdUseCase: GetMemoFilterTagIdUseCase = filterTagIdUseCase(),
            getMemoExistenceFilterUseCase: GetMemoExistenceFilterUseCase = existenceFilterUseCase(),
            pageMemoUseCase: PageMemoUseCase = memoUseCase(),
            finishMemoUseCase: FinishMemoUseCase = mockk(),
            restartMemoUseCase: RestartMemoUseCase = mockk(),
            deleteMemoUseCase: DeleteMemoUseCase = mockk(),
            restoreMemoUseCase: RestoreMemoUseCase = mockk(),
        ): MemoHomeViewModel =
            MemoHomeViewModel(
                savedStateHandle = SavedStateHandle(),
                getMemoFilterUseCase = getMemoFilterUseCase,
                getMemoFilterTagIdUseCase = getMemoFilterTagIdUseCase,
                getMemoExistenceFilterUseCase = getMemoExistenceFilterUseCase,
                pageMemoUseCase = pageMemoUseCase,
                finishMemoUseCase = finishMemoUseCase,
                restartMemoUseCase = restartMemoUseCase,
                deleteMemoUseCase = deleteMemoUseCase,
                restoreMemoUseCase = restoreMemoUseCase,
            )

        private fun existenceFilterUseCase(existenceFlow: Flow<Result<MemoExistenceFilter>> = flowOf(Result.success(MemoExistenceFilter()))): GetMemoExistenceFilterUseCase {
            val getMemoExistenceFilterUseCase = mockk<GetMemoExistenceFilterUseCase>()
            every { getMemoExistenceFilterUseCase() } returns existenceFlow

            return getMemoExistenceFilterUseCase
        }

        private fun filterTagIdUseCase(tagIdSetFlow: Flow<Result<Set<Uuid>>> = flowOf(Result.success(emptySet()))): GetMemoFilterTagIdUseCase {
            val getMemoFilterTagIdUseCase = mockk<GetMemoFilterTagIdUseCase>()
            every { getMemoFilterTagIdUseCase() } returns tagIdSetFlow

            return getMemoFilterTagIdUseCase
        }

        private fun filterUseCase(filterFlow: Flow<Result<List<Tag>>>): GetMemoFilterUseCase {
            val getMemoFilterUseCase = mockk<GetMemoFilterUseCase>()
            every { getMemoFilterUseCase() } returns filterFlow

            return getMemoFilterUseCase
        }

        private fun tag(): Tag =
            Arb
                .tag()
                .next()
                .copy(
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun datedMemo(): Memo =
            Arb
                .memo()
                .next()
                .copy(
                    detail = Arb.memoDetail().next().copy(dateTime = MemoDateTime.AllDay(dateRange = LocalDate(2026, 1, 1)..LocalDate(2026, 1, 1))),
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun memoUseCase(): PageMemoUseCase {
            val pageMemoUseCase = mockk<PageMemoUseCase>()
            every { pageMemoUseCase(parameter = ListSort.DEFAULT) } returns emptyFlow()

            return pageMemoUseCase
        }
    }
}
