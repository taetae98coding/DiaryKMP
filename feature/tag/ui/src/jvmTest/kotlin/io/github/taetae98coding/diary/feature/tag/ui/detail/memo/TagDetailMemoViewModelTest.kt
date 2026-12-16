@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.detail.memo

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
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
import io.github.taetae98coding.diary.core.model.tag.TagScope
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.memo.memoDetail
import io.github.taetae98coding.diary.core.testing.paging.appendFailingPagingData
import io.github.taetae98coding.diary.domain.memo.usecase.DeleteMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.FinishMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageTagMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestartMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestoreMemoUseCase
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeUiState
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.kotlinxLocalDate
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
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
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.atTime
import kotlin.time.Instant
import kotlin.uuid.Uuid

class TagDetailMemoViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("태그별 메모 paging에 주입된 태그 ID를 전달한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val memo = memo()
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.success(PagingData.from(listOf(memo))))
                val viewModel = viewModel(tagId = tagId, pageTagMemoUseCase = pageTagMemoUseCase)

                val itemList = flowOf(viewModel.memoPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList.filterIsInstance<MemoListItem.Content>().map { it.memo } shouldBe listOf(memo)
                verify(exactly = 1) { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) }
            }
        }

        test("상세 대상 태그마다 그 태그로만 조회한다") {
            runTest(mainDispatcher) {
                val firstTagId = Arb.kotlinUuid().next()
                val secondTagId = Arb.kotlinUuid().next()
                val firstMemoList = List(2) { memo() }
                val secondMemoList = List(2) { memo() }
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = firstTagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.success(PagingData.from(firstMemoList)))
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = secondTagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.success(PagingData.from(secondMemoList)))
                val secondViewModel = viewModel(tagId = secondTagId, pageTagMemoUseCase = pageTagMemoUseCase)

                val itemList = flowOf(secondViewModel.memoPagingData.first()).asSnapshot()
                secondViewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList.memoList() shouldContainExactlyInAnyOrder secondMemoList
                verify(exactly = 0) { pageTagMemoUseCase(parameter = match { parameter -> parameter.tagId == firstTagId }) }
            }
        }

        test("TC-2991e08b-63dd-4752-b878-9e688f528e50 기간 없는 메모를 날짜 그룹 없이 먼저 두고 시작 날짜가 같은 메모를 한 그룹으로 묶는다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val date = Arb.kotlinxLocalDate().next()
                val noDateMemo = memo()
                val allDayMemo = memo(dateTime = MemoDateTime.AllDay(dateRange = date..date))
                val dateTimeMemo = memo(dateTime = MemoDateTime.DateTime(start = date.atTime(hour = 9, minute = 0), endInclusive = date.atTime(hour = 10, minute = 0)))
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.success(PagingData.from(listOf(noDateMemo, allDayMemo, dateTimeMemo))))
                val viewModel = viewModel(tagId = tagId, pageTagMemoUseCase = pageTagMemoUseCase)

                val itemList = flowOf(viewModel.memoPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe
                    listOf(
                        MemoListItem.Content(memo = noDateMemo),
                        MemoListItem.DateHeader(date = date),
                        MemoListItem.Content(memo = allDayMemo),
                        MemoListItem.Content(memo = dateTimeMemo),
                    )
            }
        }

        test("TC-a048be6a-b28a-4c4a-8190-ed701d1c45de 목록을 보고 있지 않아도 표시 범위가 바뀌면 바로 새 범위로 다시 조회한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                every { pageTagMemoUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(emptyList<Memo>())))
                val scopeUiState = MutableStateFlow(TagDetailScopeUiState())
                val viewModel = viewModel(scopeUiState = scopeUiState, tagId = tagId, pageTagMemoUseCase = pageTagMemoUseCase)
                val viewing = backgroundScope.launch { viewModel.memoPagingData.collect {} }
                runCurrent()
                viewing.cancel()
                runCurrent()

                scopeUiState.value = TagDetailScopeUiState(scope = TagScope.CHILD)
                runCurrent()

                verify(exactly = 1) { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.CHILD, sort = ListSort.DEFAULT)) }
            }
        }

        test("TC-6e914ebb-0357-4604-87f2-6dc4438a9e03 표시 범위를 넓혔다 되돌리면 메모 목록을 각 범위 기준으로 다시 조회한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val selfMemoList = List(2) { memo() }
                val childMemoList = selfMemoList + List(2) { memo() }
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.success(PagingData.from(selfMemoList)))
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.CHILD, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.success(PagingData.from(childMemoList)))
                val scopeUiState = MutableStateFlow(TagDetailScopeUiState())
                val viewModel = viewModel(scopeUiState = scopeUiState, tagId = tagId, pageTagMemoUseCase = pageTagMemoUseCase)

                viewModel.memoPagingData.test {
                    flowOf(awaitItem()).asSnapshot().memoList() shouldContainExactlyInAnyOrder selfMemoList

                    scopeUiState.value = TagDetailScopeUiState(scope = TagScope.CHILD)
                    flowOf(awaitItem()).asSnapshot().memoList() shouldContainExactlyInAnyOrder childMemoList

                    scopeUiState.value = TagDetailScopeUiState(scope = TagScope.SELF)
                    flowOf(awaitItem()).asSnapshot().memoList() shouldContainExactlyInAnyOrder selfMemoList
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()
            }
        }
        test("TC-8cb16d42-a8ad-499e-a09e-aa5ec9b5f62e 표시 범위를 바꿔도 저장소에 기록하지 않는다") {
            runTest(mainDispatcher) {
                val finishMemoUseCase = mockk<FinishMemoUseCase>()
                val restartMemoUseCase = mockk<RestartMemoUseCase>()
                val deleteMemoUseCase = mockk<DeleteMemoUseCase>()
                val restoreMemoUseCase = mockk<RestoreMemoUseCase>()
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                every { pageTagMemoUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(emptyList<Memo>())))
                val scopeUiState = MutableStateFlow(TagDetailScopeUiState())
                val viewModel =
                    viewModel(
                        scopeUiState = scopeUiState,
                        pageTagMemoUseCase = pageTagMemoUseCase,
                        finishMemoUseCase = finishMemoUseCase,
                        restartMemoUseCase = restartMemoUseCase,
                        deleteMemoUseCase = deleteMemoUseCase,
                        restoreMemoUseCase = restoreMemoUseCase,
                    )

                viewModel.memoPagingData.test {
                    awaitItem()
                    scopeUiState.value = TagDetailScopeUiState(scope = TagScope.DESCENDANT)
                    advanceUntilIdle()
                    awaitItem()
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                // 표시 범위는 조회 기준만 바꾸므로 저장을 맡는 UseCase는 하나도 호출되지 않는다.
                coVerify(exactly = 0) { finishMemoUseCase(parameter = any()) }
                coVerify(exactly = 0) { restartMemoUseCase(parameter = any()) }
                coVerify(exactly = 0) { deleteMemoUseCase(parameter = any()) }
                coVerify(exactly = 0) { restoreMemoUseCase(parameter = any()) }
            }
        }

        test("TC-3c0b71f2-1005-42f5-a7fd-f909eb3bf37c 태그별 메모 최초 조회가 실패하면 조회가 끝난 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.failure<PagingData<Memo>>(IllegalStateException()))
                val viewModel = viewModel(tagId = tagId, pageTagMemoUseCase = pageTagMemoUseCase)

                viewModel.memoPagingData.test {
                    advanceUntilIdle()
                    val itemList = flowOf(awaitItem()).asSnapshot()
                    expectNoEvents()

                    itemList shouldBe emptyList()
                }
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()
            }
        }

        test("TC-3c0b71f2-1005-42f5-a7fd-f909eb3bf37c 태그별 메모 조회가 이어서 불러오기에 실패해도 이미 불러온 목록을 그대로 노출한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val memo = memo()
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns
                    appendFailingPagingData(firstPage = listOf(memo)).map { pagingData -> Result.success(pagingData) }
                val viewModel = viewModel(tagId = tagId, pageTagMemoUseCase = pageTagMemoUseCase)

                val itemList =
                    flowOf(viewModel.memoPagingData.first()).asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }) {
                        appendScrollWhile { true }
                    }

                itemList.filterIsInstance<MemoListItem.Content>().map { it.memo } shouldBe listOf(memo)
            }
        }

        test("TC-3c0b71f2-1005-42f5-a7fd-f909eb3bf37c 태그별 메모 조회가 다시 조회하다 실패하면 이전 목록을 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val memo = memo()
                val pageTagMemoUseCase = mockk<PageTagMemoUseCase>()
                val resultFlow = MutableStateFlow<Result<PagingData<Memo>>>(Result.success(PagingData.from(listOf(memo))))
                every { pageTagMemoUseCase(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns resultFlow
                val viewModel = viewModel(tagId = tagId, pageTagMemoUseCase = pageTagMemoUseCase)

                viewModel.memoPagingData.test {
                    advanceUntilIdle()
                    flowOf(awaitItem()).asSnapshot().filterIsInstance<MemoListItem.Content>().map { it.memo } shouldBe listOf(memo)

                    resultFlow.value = Result.failure(IllegalStateException())
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe emptyList()
                    expectNoEvents()
                }
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()
            }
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

        test("메모 완료에 실패하면 Effect를 보내지 않는다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val finishMemoUseCase = mockk<FinishMemoUseCase>()
                coEvery { finishMemoUseCase(any()) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(finishMemoUseCase = finishMemoUseCase)

                viewModel.effect.test {
                    viewModel.finish(id = memoId)
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("완료 실행 취소는 다시 시작을 요청하고 Effect를 보내지 않는다") {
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

        test("메모 삭제에 실패하면 Effect를 보내지 않는다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val deleteMemoUseCase = mockk<DeleteMemoUseCase>()
                coEvery { deleteMemoUseCase(any()) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(deleteMemoUseCase = deleteMemoUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = memoId)
                    advanceUntilIdle()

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
    }

    private fun viewModel(
        scopeUiState: StateFlow<TagDetailScopeUiState> = MutableStateFlow(TagDetailScopeUiState()),
        tagId: Uuid = Arb.kotlinUuid().next(),
        pageTagMemoUseCase: PageTagMemoUseCase =
            mockk {
                every { this@mockk(parameter = PageTagMemoUseCase.Parameter(tagId = tagId, scope = TagScope.SELF, sort = ListSort.DEFAULT)) } returns emptyFlow()
            },
        finishMemoUseCase: FinishMemoUseCase = mockk(),
        restartMemoUseCase: RestartMemoUseCase = mockk(),
        deleteMemoUseCase: DeleteMemoUseCase = mockk(),
        restoreMemoUseCase: RestoreMemoUseCase = mockk(),
    ): TagDetailMemoViewModel =
        TagDetailMemoViewModel(
            scopeUiState = scopeUiState,
            savedStateHandle = SavedStateHandle(),
            tagId = tagId,
            pageTagMemoUseCase = pageTagMemoUseCase,
            finishMemoUseCase = finishMemoUseCase,
            restartMemoUseCase = restartMemoUseCase,
            deleteMemoUseCase = deleteMemoUseCase,
            restoreMemoUseCase = restoreMemoUseCase,
        )

    private fun List<MemoListItem>.memoList(): List<Memo> = filterIsInstance<MemoListItem.Content>().map { item -> item.memo }

    private fun memo(dateTime: MemoDateTime? = null): Memo =
        Arb
            .memo()
            .next()
            .copy(
                detail = Arb.memoDetail().next().copy(dateTime = dateTime),
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            )
}
