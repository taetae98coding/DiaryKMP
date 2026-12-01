@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.contact.ui.detail.memo

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.memo.list.MemoListEffect
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.memo.MemoDetail
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.memo.memoDetail
import io.github.taetae98coding.diary.domain.memo.usecase.DeleteMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.FinishMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageContactMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestartMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestoreMemoUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ContactDetailMemoViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        listOf(ListSort.TITLE, ListSort.RECENTLY_UPDATED).forEach { sort ->
            test("TC-89a5e403-8096-425d-9b90-9aad461340a0 $sort 정렬을 고르면 그 정렬로 목록을 다시 조회한다") {
                runTest(mainDispatcher) {
                    val contactId = Arb.kotlinUuid().next()
                    val memo = memo()
                    val pageContactMemoUseCase = mockk<PageContactMemoUseCase>()
                    every { pageContactMemoUseCase(parameter = PageContactMemoUseCase.Parameter(contactId = contactId, sort = ListSort.DEFAULT)) } returns
                        flowOf(Result.success(PagingData.from(emptyList())))
                    every { pageContactMemoUseCase(parameter = PageContactMemoUseCase.Parameter(contactId = contactId, sort = sort)) } returns
                        flowOf(Result.success(PagingData.from(listOf(memo))))
                    val viewModel = viewModel(contactId = contactId, pageContactMemoUseCase = pageContactMemoUseCase)

                    viewModel.select(sort = sort)
                    val itemList = flowOf(viewModel.memoPagingData.first()).asSnapshot()
                    viewModel.sortUiState.test {
                        advanceUntilIdle()
                        expectMostRecentItem() shouldBe ListSortUiState(sort = sort)
                    }
                    viewModel.viewModelScope.cancel()
                    advanceUntilIdle()
                    itemList.filterIsInstance<MemoListItem.Content>().map { it.memo } shouldBe listOf(memo)
                    verify(exactly = 1) { pageContactMemoUseCase(parameter = PageContactMemoUseCase.Parameter(contactId = contactId, sort = sort)) }
                }
            }
        }

        test("TC-32411d04-27aa-4911-bd6d-5339b9846d2f 연락처별 메모 paging에 주입된 연락처 ID를 전달한다") {
            runTest(mainDispatcher) {
                val contactId = Arb.kotlinUuid().next()
                val memo = memo()
                val pageContactMemoUseCase = mockk<PageContactMemoUseCase>()
                every { pageContactMemoUseCase(parameter = PageContactMemoUseCase.Parameter(contactId = contactId, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.success(PagingData.from(listOf(memo))))
                val viewModel = viewModel(contactId = contactId, pageContactMemoUseCase = pageContactMemoUseCase)

                val itemList = flowOf(viewModel.memoPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList.filterIsInstance<MemoListItem.Content>().map { it.memo } shouldBe listOf(memo)
                verify(exactly = 1) { pageContactMemoUseCase(parameter = PageContactMemoUseCase.Parameter(contactId = contactId, sort = ListSort.DEFAULT)) }
            }
        }

        test("TC-3503d5e5-d242-4b66-b80a-a5083962f72d 연락처별 메모 최초 조회가 실패하면 조회가 끝난 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val contactId = Arb.kotlinUuid().next()
                val pageContactMemoUseCase = mockk<PageContactMemoUseCase>()
                every { pageContactMemoUseCase(parameter = PageContactMemoUseCase.Parameter(contactId = contactId, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.failure<PagingData<Memo>>(IllegalStateException()))
                val viewModel = viewModel(contactId = contactId, pageContactMemoUseCase = pageContactMemoUseCase)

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

        test("TC-3503d5e5-d242-4b66-b80a-a5083962f72d 연락처별 메모 조회가 성공한 뒤 다시 조회가 실패하면 이전 목록을 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val contactId = Arb.kotlinUuid().next()
                val memo = memo()
                val resultFlow = MutableStateFlow<Result<PagingData<Memo>>>(Result.success(PagingData.from(listOf(memo))))
                val pageContactMemoUseCase = mockk<PageContactMemoUseCase>()
                every { pageContactMemoUseCase(parameter = PageContactMemoUseCase.Parameter(contactId = contactId, sort = ListSort.DEFAULT)) } returns
                    resultFlow
                val viewModel = viewModel(contactId = contactId, pageContactMemoUseCase = pageContactMemoUseCase)

                viewModel.memoPagingData.test {
                    advanceUntilIdle()
                    val firstItemList = flowOf(expectMostRecentItem()).asSnapshot()
                    resultFlow.value = Result.failure(IllegalStateException())
                    advanceUntilIdle()
                    val secondItemList = flowOf(expectMostRecentItem()).asSnapshot()

                    firstItemList.filterIsInstance<MemoListItem.Content>().map { it.memo } shouldBe listOf(memo)
                    secondItemList shouldBe emptyList()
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
        contactId: Uuid = Arb.kotlinUuid().next(),
        pageContactMemoUseCase: PageContactMemoUseCase =
            mockk {
                every { this@mockk(parameter = PageContactMemoUseCase.Parameter(contactId = contactId, sort = ListSort.DEFAULT)) } returns emptyFlow()
            },
        finishMemoUseCase: FinishMemoUseCase = mockk(),
        restartMemoUseCase: RestartMemoUseCase = mockk(),
        deleteMemoUseCase: DeleteMemoUseCase = mockk(),
        restoreMemoUseCase: RestoreMemoUseCase = mockk(),
    ): ContactDetailMemoViewModel =
        ContactDetailMemoViewModel(
            savedStateHandle = SavedStateHandle(),
            contactId = contactId,
            pageContactMemoUseCase = pageContactMemoUseCase,
            finishMemoUseCase = finishMemoUseCase,
            restartMemoUseCase = restartMemoUseCase,
            deleteMemoUseCase = deleteMemoUseCase,
            restoreMemoUseCase = restoreMemoUseCase,
        )

    private fun memo(): Memo =
        Arb
            .memo()
            .next()
            .copy(
                detail = Arb.memoDetail().next().copy(dateTime = null),
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            )
}
