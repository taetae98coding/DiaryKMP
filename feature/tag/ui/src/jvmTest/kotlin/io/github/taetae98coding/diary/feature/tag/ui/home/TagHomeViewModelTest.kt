@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.tag.list.TagListEffect
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.core.testing.paging.appendFailingPagingData
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.core.testing.tag.tagDetail
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.tag.usecase.DeleteTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.FinishTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.GetTopLevelTagFilterUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageFilteredTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.RestartTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.RestoreTagUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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
import kotlin.time.Instant
import kotlin.uuid.Uuid

class TagHomeViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-2494c80a-80ea-42d8-91d6-e2efd58aced2 조회한 태그 페이지를 그대로 노출한다") {
            runTest(mainDispatcher) {
                val tagList = listOf(tag(title = Arb.string().next()), tag(title = Arb.string().next()))
                val viewModel = viewModel(pageFilteredTagUseCase = pageFilteredTagUseCase(tagListFlow = flowOf(Result.success(tagList))))

                flowOf(viewModel.tagPagingData.first()).asSnapshot() shouldBe tagList
            }
        }

        test("TC-3fdaec2b-1986-4602-b277-4613a60d9aaf 이어서 불러오기에 실패해도 이미 불러온 태그를 그대로 노출한다") {
            runTest(mainDispatcher) {
                val tagList = listOf(tag(title = Arb.string().next()), tag(title = Arb.string().next()))
                val pageFilteredTagUseCase = mockk<PageFilteredTagUseCase>()
                every { pageFilteredTagUseCase(parameter = ListSort.TITLE) } returns
                    appendFailingPagingData(firstPage = tagList).map { pagingData -> Result.success(pagingData) }
                val viewModel = viewModel(pageFilteredTagUseCase = pageFilteredTagUseCase)

                val itemList =
                    flowOf(viewModel.tagPagingData.first()).asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }) {
                        appendScrollWhile { true }
                    }

                itemList shouldBe tagList
            }
        }

        test("TC-80e11865-b035-466b-a033-fb40cd48e688 태그 페이지를 다시 조회하다 실패하면 이전 태그를 남기지 않고 빈 페이지를 노출한다") {
            runTest(mainDispatcher) {
                val tagList = listOf(tag(title = Arb.string().next()), tag(title = Arb.string().next()))
                val tagListFlow = MutableStateFlow(Result.success(tagList))
                val viewModel = viewModel(pageFilteredTagUseCase = pageFilteredTagUseCase(tagListFlow = tagListFlow))

                viewModel.tagPagingData.test {
                    advanceUntilIdle()
                    flowOf(awaitItem()).asSnapshot() shouldBe tagList

                    tagListFlow.value = Result.failure(IllegalStateException())
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot().shouldBeEmpty()
                }
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()
            }
        }

        test("태그 페이지 조회에 실패하면 빈 페이지를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        pageFilteredTagUseCase = pageFilteredTagUseCase(tagListFlow = flowOf(Result.failure(IllegalStateException()))),
                    )

                flowOf(viewModel.tagPagingData.first()).asSnapshot().shouldBeEmpty()
            }
        }

        test("TC-c225bd89-fb41-49c4-921d-e7cb880ae95f 필터를 켜 두면 필터가 적용된 상태를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(getTopLevelTagFilterUseCase = getTopLevelTagFilterUseCase(flowOf(Result.success(true))))

                viewModel.filterUiState.test {
                    awaitItem() shouldBe TagHomeScaffoldFilterUiState()
                    awaitItem() shouldBe TagHomeScaffoldFilterUiState(isLoaded = true, isApplied = true)
                }
            }
        }

        test("필터 선택을 불러오기 전에는 불러오지 않은 필터 상태를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(getTopLevelTagFilterUseCase = getTopLevelTagFilterUseCase(emptyFlow()))

                viewModel.filterUiState.test {
                    awaitItem() shouldBe TagHomeScaffoldFilterUiState()
                    expectNoEvents()
                }
            }
        }

        test("TC-c225bd89-fb41-49c4-921d-e7cb880ae95f 필터를 끄면 필터가 적용되지 않은 상태를 노출한다") {
            runTest(mainDispatcher) {
                val isTopLevelOnly = MutableStateFlow(true)
                val viewModel =
                    viewModel(
                        getTopLevelTagFilterUseCase = getTopLevelTagFilterUseCase(isTopLevelOnly.map { value -> Result.success(value) }),
                    )

                viewModel.filterUiState.test {
                    awaitItem() shouldBe TagHomeScaffoldFilterUiState()
                    awaitItem() shouldBe TagHomeScaffoldFilterUiState(isLoaded = true, isApplied = true)

                    isTopLevelOnly.value = false

                    awaitItem() shouldBe TagHomeScaffoldFilterUiState(isLoaded = true, isApplied = false)
                }
            }
        }

        test("필터 선택 조회에 실패하면 필터가 적용되지 않은 상태를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        getTopLevelTagFilterUseCase = getTopLevelTagFilterUseCase(flowOf(Result.failure(IllegalStateException()))),
                    )

                viewModel.filterUiState.test {
                    awaitItem() shouldBe TagHomeScaffoldFilterUiState()
                    awaitItem() shouldBe TagHomeScaffoldFilterUiState(isLoaded = true)
                    expectNoEvents()
                }
            }
        }

        test("TC-c4d4a7e6-80e0-42e5-a3fe-5a9288bb8c96 TC-8057a94c-d9bc-491f-b11f-aa65820ee2a3 정렬을 바꾸면 그 정렬로 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val first = tag(title = "A-${Arb.string().next()}")
                val second = tag(title = "B-${Arb.string().next()}")
                val titleTagList = listOf(first, second)
                val recentlyUpdatedTagList = listOf(second, first)
                val pageFilteredTagUseCase = mockk<PageFilteredTagUseCase>()
                every { pageFilteredTagUseCase(parameter = ListSort.TITLE) } returns flowOf(Result.success(PagingData.from(titleTagList)))
                every { pageFilteredTagUseCase(parameter = ListSort.RECENTLY_UPDATED) } returns
                    flowOf(Result.success(PagingData.from(recentlyUpdatedTagList)))
                val viewModel = viewModel(pageFilteredTagUseCase = pageFilteredTagUseCase)

                viewModel.tagPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe titleTagList

                    viewModel.select(sort = ListSort.RECENTLY_UPDATED)

                    flowOf(awaitItem()).asSnapshot() shouldBe recentlyUpdatedTagList
                    viewModel.sortUiState.test {
                        advanceUntilIdle()
                        expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
                    }
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-789dd2df-4ab2-4892-b499-29150f142804 지금 선택된 정렬을 다시 골라도 목록을 다시 조회하지 않아 순서가 그대로다") {
            runTest(mainDispatcher) {
                val tagList = listOf(tag(title = "A-${Arb.string().next()}"), tag(title = "B-${Arb.string().next()}"))
                val pageFilteredTagUseCase = pageFilteredTagUseCase(tagListFlow = flowOf(Result.success(tagList)))
                val viewModel = viewModel(pageFilteredTagUseCase = pageFilteredTagUseCase)

                viewModel.tagPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe tagList

                    viewModel.select(sort = ListSort.TITLE)
                    advanceUntilIdle()

                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.sortUiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.TITLE)
                }
                coVerify(exactly = 1) { pageFilteredTagUseCase(parameter = ListSort.TITLE) }
            }
        }

        test("TC-02c58564-cd30-479e-9e3e-950f995c6271 완료에 성공하면 그 태그의 완료를 요청하고 완료 안내를 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val finishTagUseCase = mockk<FinishTagUseCase>()
                coEvery { finishTagUseCase(parameter = id) } returns Result.success(1)
                val viewModel = viewModel(finishTagUseCase = finishTagUseCase)

                viewModel.effect.test {
                    viewModel.finish(id = id)

                    awaitItem() shouldBe TagListEffect.Finished(id = id)
                    expectNoEvents()
                }
                coVerify(exactly = 1) { finishTagUseCase(parameter = id) }
            }
        }

        test("TC-f04ed4ba-9160-49b3-9119-2b067c786ac8 삭제에 성공하면 그 태그의 삭제를 요청하고 삭제 안내를 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deleteTagUseCase = mockk<DeleteTagUseCase>()
                coEvery { deleteTagUseCase(parameter = id) } returns Result.success(1)
                val viewModel = viewModel(deleteTagUseCase = deleteTagUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = id)

                    awaitItem() shouldBe TagListEffect.Deleted(id = id)
                    expectNoEvents()
                }
                coVerify(exactly = 1) { deleteTagUseCase(parameter = id) }
            }
        }

        test("TC-ee112726-f436-4381-840a-b69f9e199319 완료가 저장되지 못하면 완료 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val finishTagUseCase = mockk<FinishTagUseCase>()
                coEvery { finishTagUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel = viewModel(finishTagUseCase = finishTagUseCase)

                viewModel.effect.test {
                    viewModel.finish(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-ee112726-f436-4381-840a-b69f9e199319 삭제가 저장되지 못하면 삭제 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deleteTagUseCase = mockk<DeleteTagUseCase>()
                coEvery { deleteTagUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel = viewModel(deleteTagUseCase = deleteTagUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-26185d25-e46b-42e4-8ef7-b64293bff745 완료를 실행 취소하면 그 태그의 다시 시작을 한 번 요청하고 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restartTagUseCase = mockk<RestartTagUseCase>()
                coEvery { restartTagUseCase(parameter = id) } returns Result.success(1)
                val viewModel = viewModel(restartTagUseCase = restartTagUseCase)

                viewModel.effect.test {
                    viewModel.restart(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
                coVerify(exactly = 1) { restartTagUseCase(parameter = id) }
            }
        }

        test("TC-718b7a0b-4fe2-4546-8606-427f71a89780 삭제를 실행 취소하면 그 태그의 삭제 되돌리기를 한 번 요청하고 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restoreTagUseCase = mockk<RestoreTagUseCase>()
                coEvery { restoreTagUseCase(parameter = id) } returns Result.success(1)
                val viewModel = viewModel(restoreTagUseCase = restoreTagUseCase)

                viewModel.effect.test {
                    viewModel.restore(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
                coVerify(exactly = 1) { restoreTagUseCase(parameter = id) }
            }
        }

        test("TC-9ea1e569-f3f7-4928-a7c8-fe559cecadce 실행 취소를 저장하지 못하면 별도 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restoreTagUseCase = mockk<RestoreTagUseCase>()
                coEvery { restoreTagUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel = viewModel(restoreTagUseCase = restoreTagUseCase)

                viewModel.effect.test {
                    viewModel.restore(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
                coVerify(exactly = 1) { restoreTagUseCase(parameter = id) }
            }
        }
    }

    public companion object {
        private fun viewModel(
            getTopLevelTagFilterUseCase: GetTopLevelTagFilterUseCase = getTopLevelTagFilterUseCase(emptyFlow()),
            pageFilteredTagUseCase: PageFilteredTagUseCase = pageFilteredTagUseCase(tagListFlow = emptyFlow()),
            finishTagUseCase: FinishTagUseCase = mockk(),
            restartTagUseCase: RestartTagUseCase = mockk(),
            deleteTagUseCase: DeleteTagUseCase = mockk(),
            restoreTagUseCase: RestoreTagUseCase = mockk(),
        ): TagHomeViewModel =
            TagHomeViewModel(
                savedStateHandle = SavedStateHandle(),
                getTopLevelTagFilterUseCase = getTopLevelTagFilterUseCase,
                pageFilteredTagUseCase = pageFilteredTagUseCase,
                finishTagUseCase = finishTagUseCase,
                restartTagUseCase = restartTagUseCase,
                deleteTagUseCase = deleteTagUseCase,
                restoreTagUseCase = restoreTagUseCase,
            )

        private fun getTopLevelTagFilterUseCase(flow: Flow<Result<Boolean>>): GetTopLevelTagFilterUseCase {
            val getTopLevelTagFilterUseCase = mockk<GetTopLevelTagFilterUseCase>()
            every { getTopLevelTagFilterUseCase() } returns flow

            return getTopLevelTagFilterUseCase
        }

        private fun pageFilteredTagUseCase(tagListFlow: Flow<Result<List<Tag>>>): PageFilteredTagUseCase {
            val pageFilteredTagUseCase = mockk<PageFilteredTagUseCase>()
            every { pageFilteredTagUseCase(parameter = ListSort.TITLE) } returns
                tagListFlow.map { result -> result.map { tagList -> PagingData.from(tagList) } }

            return pageFilteredTagUseCase
        }

        private fun tag(title: String): Tag =
            Arb
                .tag()
                .next()
                .copy(
                    detail = Arb.tagDetail().next().copy(title = title),
                    isFinished = false,
                    isDeleted = false,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )
    }
}
