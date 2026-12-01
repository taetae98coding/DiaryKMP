@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.web.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.web.WebListEffect
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.core.model.web.WebDetail
import io.github.taetae98coding.diary.core.testing.web.webDetail
import io.github.taetae98coding.diary.domain.web.usecase.DeleteWebUseCase
import io.github.taetae98coding.diary.domain.web.usecase.PageWebUseCase
import io.github.taetae98coding.diary.domain.web.usecase.RestoreWebUseCase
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant

class WebHomeViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-3743b05e-be76-4e63-a0df-984a4fcc040a 조회한 웹 항목 페이지를 그대로 노출한다") {
            runTest(mainDispatcher) {
                val webList = listOf(web(title = "Alpha"), web(title = "Bravo"))
                val viewModel = viewModel(pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.success(webList))))

                flowOf(viewModel.webPagingData.first()).asSnapshot() shouldBe webList
            }
        }

        test("TC-280b2dfa-027e-49d2-9abd-683b1bda1b04 웹 항목 페이지 조회에 실패하면 빈 페이지를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.failure(IllegalStateException()))),
                    )

                flowOf(viewModel.webPagingData.first()).asSnapshot().shouldBeEmpty()
            }
        }

        test("TC-a28ec890-b9f6-4b81-a106-885d70b4f5a3 저장된 웹 항목이 바뀌면 바뀐 페이지를 노출한다") {
            runTest(mainDispatcher) {
                val beforeWebList = listOf(web(title = "Alpha"))
                val afterWebList = listOf(web(title = "Alpha"), web(title = "Bravo"))
                val webListFlow = MutableStateFlow(Result.success(beforeWebList))
                val viewModel = viewModel(pageWebUseCase = pageWebUseCase(webListFlow = webListFlow))

                viewModel.webPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe beforeWebList

                    webListFlow.value = Result.success(afterWebList)

                    flowOf(awaitItem()).asSnapshot() shouldBe afterWebList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("처음 정렬은 제목순이다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.success(emptyList()))))

                viewModel.sortUiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.TITLE)
                }
            }
        }

        test("TC-1f541392-c628-4b52-b48c-a655ca110a4a 정렬을 바꾸면 그 정렬로 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val titleWebList = listOf(web(title = "Alpha"), web(title = "Bravo"))
                val recentlyUpdatedWebList = listOf(web(title = "Bravo"), web(title = "Alpha"))
                val pageWebUseCase = mockk<PageWebUseCase>()
                every { pageWebUseCase(parameter = ListSort.TITLE) } returns flowOf(Result.success(PagingData.from(titleWebList)))
                every { pageWebUseCase(parameter = ListSort.RECENTLY_UPDATED) } returns
                    flowOf(Result.success(PagingData.from(recentlyUpdatedWebList)))
                val viewModel = viewModel(pageWebUseCase = pageWebUseCase)

                viewModel.webPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe titleWebList

                    viewModel.select(sort = ListSort.RECENTLY_UPDATED)

                    flowOf(awaitItem()).asSnapshot() shouldBe recentlyUpdatedWebList
                    viewModel.sortUiState.test {
                        advanceUntilIdle()
                        expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
                    }
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-66f330bf-440b-4571-aa38-685a4d683fb6 지금 선택된 정렬을 다시 골라도 목록을 다시 조회하지 않아 순서가 그대로다") {
            runTest(mainDispatcher) {
                val webList = listOf(web(title = "A-${Arb.string().next()}"), web(title = "B-${Arb.string().next()}"))
                val pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.success(webList)))
                val viewModel = viewModel(pageWebUseCase = pageWebUseCase)

                viewModel.webPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe webList

                    viewModel.select(sort = ListSort.TITLE)
                    advanceUntilIdle()

                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.sortUiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.TITLE)
                }
                coVerify(exactly = 1) { pageWebUseCase(parameter = ListSort.TITLE) }
            }
        }

        test("TC-b6eb4a10-bb07-4d9c-9ae2-4955a3aeb9d1 삭제에 성공하면 그 웹 항목의 삭제를 요청하고 삭제 안내를 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deleteWebUseCase = mockk<DeleteWebUseCase>()
                coEvery { deleteWebUseCase(parameter = id) } returns Result.success(1)
                val viewModel =
                    viewModel(
                        pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.success(emptyList()))),
                        deleteWebUseCase = deleteWebUseCase,
                    )

                viewModel.effect.test {
                    viewModel.delete(id = id)

                    awaitItem() shouldBe WebListEffect.Deleted(id = id)
                    expectNoEvents()
                }
                coVerify(exactly = 1) { deleteWebUseCase(parameter = id) }
            }
        }

        test("TC-a61f7c33-1a1f-40e2-9e13-0e3c3b551f96 삭제가 저장되지 못하면 삭제 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deleteWebUseCase = mockk<DeleteWebUseCase>()
                coEvery { deleteWebUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel =
                    viewModel(
                        pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.success(emptyList()))),
                        deleteWebUseCase = deleteWebUseCase,
                    )

                viewModel.effect.test {
                    viewModel.delete(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-b47c5332-9960-40e2-b9fc-41d687d583a7 실행 취소를 저장하지 못하면 별도 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restoreWebUseCase = mockk<RestoreWebUseCase>()
                coEvery { restoreWebUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel =
                    viewModel(
                        pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.success(emptyList()))),
                        restoreWebUseCase = restoreWebUseCase,
                    )

                viewModel.effect.test {
                    viewModel.restore(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
                coVerify(exactly = 1) { restoreWebUseCase(parameter = id) }
            }
        }

        test("TC-07a9652a-cb13-4ed4-bebd-32e69f7a419b 실행 취소하면 그 웹 항목의 삭제를 되돌리는 요청을 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restoreWebUseCase = mockk<RestoreWebUseCase>()
                coEvery { restoreWebUseCase(parameter = id) } returns Result.success(1)
                val viewModel =
                    viewModel(
                        pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.success(emptyList()))),
                        restoreWebUseCase = restoreWebUseCase,
                    )

                viewModel.restore(id = id)
                advanceUntilIdle()

                coVerify(exactly = 1) { restoreWebUseCase(parameter = id) }
            }
        }
        test("TC-07a9652a-cb13-4ed4-bebd-32e69f7a419b 같은 웹 항목의 삭제나 실행 취소가 진행 중일 때 다시 요청하면 한 번만 실행한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val gate = CompletableDeferred<Unit>()
                val deleteWebUseCase = mockk<DeleteWebUseCase>()
                coEvery { deleteWebUseCase(parameter = id) } coAnswers {
                    gate.await()
                    Result.success(1)
                }
                val restoreWebUseCase = mockk<RestoreWebUseCase>()
                coEvery { restoreWebUseCase(parameter = id) } coAnswers {
                    gate.await()
                    Result.success(1)
                }
                val viewModel =
                    viewModel(
                        pageWebUseCase = pageWebUseCase(webListFlow = flowOf(Result.success(emptyList()))),
                        deleteWebUseCase = deleteWebUseCase,
                        restoreWebUseCase = restoreWebUseCase,
                    )

                viewModel.delete(id = id)
                viewModel.delete(id = id)
                viewModel.restore(id = id)
                viewModel.restore(id = id)
                runCurrent()
                gate.complete(Unit)
                advanceUntilIdle()

                coVerify(exactly = 1) { deleteWebUseCase(parameter = id) }
                coVerify(exactly = 1) { restoreWebUseCase(parameter = id) }
            }
        }
    }

    private companion object {
        private fun viewModel(
            pageWebUseCase: PageWebUseCase,
            deleteWebUseCase: DeleteWebUseCase = mockk(),
            restoreWebUseCase: RestoreWebUseCase = mockk(),
        ): WebHomeViewModel =
            WebHomeViewModel(
                savedStateHandle = SavedStateHandle(),
                pageWebUseCase = pageWebUseCase,
                deleteWebUseCase = deleteWebUseCase,
                restoreWebUseCase = restoreWebUseCase,
            )

        private fun pageWebUseCase(webListFlow: Flow<Result<List<Web>>>): PageWebUseCase {
            val pageWebUseCase = mockk<PageWebUseCase>()
            every { pageWebUseCase(parameter = ListSort.TITLE) } returns
                webListFlow.map { result -> result.map { webList -> PagingData.from(webList) } }

            return pageWebUseCase
        }

        private fun web(title: String): Web {
            val detail =
                Arb
                    .webDetail()
                    .next()
                    .copy(
                        title = title,
                    )

            return Web(
                id = Arb.kotlinUuid().next(),
                detail = detail,
                isDeleted = false,
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            )
        }
    }
}
