@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.memo.finished

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.memo.MemoDetail
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.memo.memoDetail
import io.github.taetae98coding.diary.core.testing.paging.appendFailingPagingData
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.core.testing.tag.tagDetail
import io.github.taetae98coding.diary.domain.memo.usecase.DeleteMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.FinishMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageFinishedTagMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestartMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RestoreMemoUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.FindTagUseCase
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListEffect
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListUiState
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class TagMemoFinishedListViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-13388ef2-d0eb-4e06-b53c-4c0c12428706 태그별 완료 메모 paging에 주입된 태그 ID를 전달한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val memo = memo()
                val pageFinishedTagMemoUseCase = mockk<PageFinishedTagMemoUseCase>()
                every { pageFinishedTagMemoUseCase(parameter = PageFinishedTagMemoUseCase.Parameter(tagId = tagId, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.success(PagingData.from(listOf(memo))))
                val viewModel = viewModel(tagId = tagId, pageFinishedTagMemoUseCase = pageFinishedTagMemoUseCase)

                val itemList = flowOf(viewModel.memoPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList.filterIsInstance<MemoListItem.Content>().map { it.memo } shouldBe listOf(memo)
                verify(exactly = 1) { pageFinishedTagMemoUseCase(parameter = PageFinishedTagMemoUseCase.Parameter(tagId = tagId, sort = ListSort.DEFAULT)) }
            }
        }

        test("TC-48ca7beb-c171-45cb-a825-6b3394694fc4 조회한 태그의 이모지와 제목을 상단 바 제목으로 노출한다") {
            listOf(
                tagDetail(emoji = TAG_EMOJI, title = TAG_TITLE) to "$TAG_EMOJI $TAG_TITLE",
                tagDetail(emoji = "", title = TAG_TITLE) to TAG_TITLE,
            ).forEach { (detail, expectedTitle) ->
                runTest(mainDispatcher) {
                    val tag = tag(isFinished = false, isDeleted = false).copy(detail = detail)
                    val findTagUseCase = mockk<FindTagUseCase>()
                    every { findTagUseCase(parameter = tag.id) } returns flowOf(Result.success(tag))
                    val viewModel = viewModel(tagId = tag.id, findTagUseCase = findTagUseCase)

                    viewModel.uiState.test {
                        awaitItem() shouldBe EntityMemoFinishedListUiState()
                        advanceUntilIdle()
                        awaitItem().title shouldBe expectedTitle
                        cancelAndIgnoreRemainingEvents()
                    }
                }
            }
        }

        test("TC-6cb1435c-44a9-48e1-8e79-d69dd8c363d7 태그를 조회할 수 없거나 조회에 실패하면 상단 바 태그 표시를 비운다") {
            listOf<Result<Tag?>>(
                Result.success(null),
                Result.failure(IllegalStateException()),
            ).forEach { result ->
                runTest(mainDispatcher) {
                    val tagId = Arb.kotlinUuid().next()
                    val findTagUseCase = mockk<FindTagUseCase>()
                    every { findTagUseCase(parameter = tagId) } returns flowOf(result)
                    val viewModel = viewModel(tagId = tagId, findTagUseCase = findTagUseCase)

                    viewModel.uiState.test {
                        awaitItem() shouldBe EntityMemoFinishedListUiState()
                        advanceUntilIdle()
                        expectNoEvents()
                        cancelAndIgnoreRemainingEvents()
                    }
                }
            }
        }

        test("TC-35229e7a-b0e8-408f-99f4-d1792e806bdd 태그의 저장 이모지나 제목이 바뀌면 상단 바 표시를 갱신한다") {
            runTest(mainDispatcher) {
                val tag =
                    tag(isFinished = false, isDeleted = false)
                        .copy(detail = tagDetail(emoji = TAG_EMOJI, title = TAG_TITLE))
                val tagFlow = MutableStateFlow<Result<Tag?>>(Result.success(tag))
                val findTagUseCase = mockk<FindTagUseCase>()
                every { findTagUseCase(parameter = tag.id) } returns tagFlow
                val viewModel = viewModel(tagId = tag.id, findTagUseCase = findTagUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe EntityMemoFinishedListUiState()
                    advanceUntilIdle()
                    awaitItem().title shouldBe "$TAG_EMOJI $TAG_TITLE"

                    tagFlow.value =
                        Result.success(
                            tag.copy(detail = tagDetail(emoji = UPDATED_TAG_EMOJI, title = UPDATED_TAG_TITLE)),
                        )
                    advanceUntilIdle()
                    awaitItem().title shouldBe "$UPDATED_TAG_EMOJI $UPDATED_TAG_TITLE"
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-e7a82908-76dc-471d-9b48-d875210e218e 태그의 완료·삭제 상태는 화면 상태에 영향을 주지 않는다") {
            listOf(
                tag(isFinished = false, isDeleted = false),
                tag(isFinished = true, isDeleted = false),
                tag(isFinished = false, isDeleted = true),
            ).forEach { tag ->
                runTest(mainDispatcher) {
                    val findTagUseCase = mockk<FindTagUseCase>()
                    every { findTagUseCase(parameter = tag.id) } returns flowOf(Result.success(tag))
                    val viewModel = viewModel(tagId = tag.id, findTagUseCase = findTagUseCase)

                    viewModel.uiState.test {
                        awaitItem() shouldBe EntityMemoFinishedListUiState()
                        advanceUntilIdle()
                        awaitItem() shouldBe EntityMemoFinishedListUiState(title = tag.detail.emojiWithTitle)
                        cancelAndIgnoreRemainingEvents()
                    }
                }
            }
        }

        test("TC-42496419-842a-4b68-9aa6-0ff6f578a011 태그별 완료 메모 최초 조회가 실패하면 조회가 끝난 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val pageFinishedTagMemoUseCase = mockk<PageFinishedTagMemoUseCase>()
                every { pageFinishedTagMemoUseCase(parameter = PageFinishedTagMemoUseCase.Parameter(tagId = tagId, sort = ListSort.DEFAULT)) } returns
                    flowOf(Result.failure<PagingData<Memo>>(IllegalStateException()))
                val viewModel = viewModel(tagId = tagId, pageFinishedTagMemoUseCase = pageFinishedTagMemoUseCase)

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

        test("TC-42496419-842a-4b68-9aa6-0ff6f578a011 태그별 완료 메모 조회가 이어서 불러오기에 실패해도 이미 불러온 목록을 그대로 노출한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val memo = memo()
                val pageFinishedTagMemoUseCase = mockk<PageFinishedTagMemoUseCase>()
                every { pageFinishedTagMemoUseCase(parameter = PageFinishedTagMemoUseCase.Parameter(tagId = tagId, sort = ListSort.DEFAULT)) } returns
                    appendFailingPagingData(firstPage = listOf(memo)).map { pagingData -> Result.success(pagingData) }
                val viewModel = viewModel(tagId = tagId, pageFinishedTagMemoUseCase = pageFinishedTagMemoUseCase)

                val itemList =
                    flowOf(viewModel.memoPagingData.first()).asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }) {
                        appendScrollWhile { true }
                    }

                itemList.filterIsInstance<MemoListItem.Content>().map { it.memo } shouldBe listOf(memo)
            }
        }

        test("TC-42496419-842a-4b68-9aa6-0ff6f578a011 태그별 완료 메모 조회가 다시 조회하다 실패하면 이전 목록을 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val tagId = Arb.kotlinUuid().next()
                val memo = memo()
                val pageFinishedTagMemoUseCase = mockk<PageFinishedTagMemoUseCase>()
                val resultFlow = MutableStateFlow<Result<PagingData<Memo>>>(Result.success(PagingData.from(listOf(memo))))
                every { pageFinishedTagMemoUseCase(parameter = PageFinishedTagMemoUseCase.Parameter(tagId = tagId, sort = ListSort.DEFAULT)) } returns resultFlow
                val viewModel = viewModel(tagId = tagId, pageFinishedTagMemoUseCase = pageFinishedTagMemoUseCase)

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

        test("TC-4ff545fd-dc92-439d-b2a5-90942a03e819 메모 다시 시작에 성공하면 다시 시작 Effect를 보낸다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val restartMemoUseCase = mockk<RestartMemoUseCase>()
                coEvery { restartMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(restartMemoUseCase = restartMemoUseCase)

                viewModel.effect.test {
                    viewModel.restart(id = memoId)
                    advanceUntilIdle()

                    awaitItem() shouldBe EntityMemoFinishedListEffect.Restarted(id = memoId)
                    expectNoEvents()
                }

                coVerify(exactly = 1) { restartMemoUseCase(parameter = memoId) }
            }
        }

        test("TC-82349e81-70b6-4d7d-859c-4832bb63094c 메모 다시 시작 저장에 실패하면 안내 Effect를 보내지 않는다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val restartMemoUseCase = mockk<RestartMemoUseCase>()
                coEvery { restartMemoUseCase(any()) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(restartMemoUseCase = restartMemoUseCase)

                viewModel.effect.test {
                    viewModel.restart(id = memoId)
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-4dd19bb3-4b69-42aa-90d9-e6ae455930b0 다시 시작 실행 취소는 완료를 요청하고 Effect를 보내지 않는다") {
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

        test("TC-7d012eef-54c2-404e-82a1-fd4e2a9f1977 메모 삭제에 성공하면 삭제 Effect를 보낸다") {
            runTest(mainDispatcher) {
                val memoId = Arb.kotlinUuid().next()
                val deleteMemoUseCase = mockk<DeleteMemoUseCase>()
                coEvery { deleteMemoUseCase(any()) } returns Result.success(1)
                val viewModel = viewModel(deleteMemoUseCase = deleteMemoUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = memoId)
                    advanceUntilIdle()

                    awaitItem() shouldBe EntityMemoFinishedListEffect.Deleted(id = memoId)
                    expectNoEvents()
                }

                coVerify(exactly = 1) { deleteMemoUseCase(parameter = memoId) }
            }
        }

        test("TC-82349e81-70b6-4d7d-859c-4832bb63094c 메모 삭제 저장에 실패하면 안내 Effect를 보내지 않는다") {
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

        test("TC-4dd19bb3-4b69-42aa-90d9-e6ae455930b0 삭제 실행 취소는 복구를 요청하고 Effect를 보내지 않는다") {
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
        tagId: Uuid = Arb.kotlinUuid().next(),
        pageFinishedTagMemoUseCase: PageFinishedTagMemoUseCase =
            mockk {
                every { this@mockk(parameter = PageFinishedTagMemoUseCase.Parameter(tagId = tagId, sort = ListSort.DEFAULT)) } returns emptyFlow()
            },
        findTagUseCase: FindTagUseCase =
            mockk {
                every { this@mockk(parameter = tagId) } returns flowOf(Result.success(null))
            },
        restartMemoUseCase: RestartMemoUseCase = mockk(),
        finishMemoUseCase: FinishMemoUseCase = mockk(),
        deleteMemoUseCase: DeleteMemoUseCase = mockk(),
        restoreMemoUseCase: RestoreMemoUseCase = mockk(),
    ): TagMemoFinishedListViewModel =
        TagMemoFinishedListViewModel(
            savedStateHandle = SavedStateHandle(),
            tagId = tagId,
            pageFinishedTagMemoUseCase = pageFinishedTagMemoUseCase,
            findTagUseCase = findTagUseCase,
            restartMemoUseCase = restartMemoUseCase,
            finishMemoUseCase = finishMemoUseCase,
            deleteMemoUseCase = deleteMemoUseCase,
            restoreMemoUseCase = restoreMemoUseCase,
        )

    private fun tagDetail(
        emoji: String,
        title: String,
    ): TagDetail = Arb.tagDetail().next().copy(emoji = emoji, title = title)

    private fun tag(
        isFinished: Boolean,
        isDeleted: Boolean,
    ): Tag =
        Arb
            .tag()
            .next()
            .copy(
                // 이모지와 제목이 모두 비면 화면 상태가 초깃값과 같아져 새 상태가 전달되지 않는다.
                detail = tagDetail(emoji = Arb.string().next(), title = Arb.nonBlankString().next()),
                isFinished = isFinished,
                isDeleted = isDeleted,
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

    private companion object {
        const val TAG_EMOJI = "📌"
        const val TAG_TITLE = "TagTitle"
        const val UPDATED_TAG_EMOJI = "📎"
        const val UPDATED_TAG_TITLE = "UpdatedTagTitle"
    }
}
