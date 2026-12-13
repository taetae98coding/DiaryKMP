@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.core.testing.web.web
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableWebUseCase
import io.github.taetae98coding.diary.domain.web.usecase.GetSelectedWebUseCase
import io.github.taetae98coding.diary.feature.memo.ui.web.MemoWebInputUiState
import io.github.taetae98coding.diary.library.coroutines.flow.INPUT_IDLE_DELAY
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class MemoAddWebViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-0629cb7e-5a9f-43e8-a1a3-bdabfe84dafa 선택 목록을 열지 않아도 선택할 수 있는 웹 항목 전체를 빈 검색어로 조회한다") {
            runTest(mainDispatcher) {
                val item = web()
                val pageMemoSelectableWebUseCase = mockk<PageMemoSelectableWebUseCase>()
                every { pageMemoSelectableWebUseCase(parameter = "") } returns flowOf(Result.success(PagingData.from(listOf(item))))
                val viewModel = viewModel(pageMemoSelectableWebUseCase = pageMemoSelectableWebUseCase)

                val itemList = flowOf(viewModel.selectableWebPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe listOf(item)
                verify(exactly = 1) { pageMemoSelectableWebUseCase(parameter = "") }
            }
        }

        test("TC-a3b2c5f7-4665-46a0-af16-1126dc013c17 복원 뒤 새로 만든 화면이 되살린 검색어를 알리면 입력 정지 대기 시간 뒤 그 검색어로 좁힌 목록을 보여 준다") {
            runTest(mainDispatcher) {
                val query = Arb.alphanumericString(prefix = "Query").next()
                val allList = List(2) { web() }
                val matchedList = listOf(allList.first())
                val useCase = mockk<PageMemoSelectableWebUseCase>()
                every { useCase(parameter = "") } returns flowOf(Result.success(PagingData.from(allList)))
                every { useCase(parameter = query) } returns flowOf(Result.success(PagingData.from(matchedList)))
                val viewModel = viewModel(pageMemoSelectableWebUseCase = useCase)

                viewModel.webPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allList

                    // 복원된 화면은 목록을 다시 열면서 되살린 검색어를 알려 준다.
                    viewModel.updateQuery(query)
                    advanceTimeBy(INPUT_IDLE_DELAY / 2)
                    expectNoEvents()

                    advanceUntilIdle()
                    flowOf(awaitItem()).asSnapshot() shouldBe matchedList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("선택한 웹 항목 조회에 실패하면 선택한 웹 항목이 없는 상태를 유지한다") {
            runTest(mainDispatcher) {
                val web = web()
                val viewModel = viewModel(savedWebListFlow = flowOf(Result.failure(IllegalStateException("web error"))))

                viewModel.selectWeb(webId = web.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoWebInputUiState()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("웹 선택 목록은 페이지 조회 결과를 그대로 전달한다") {
            runTest(mainDispatcher) {
                val webList = listOf(web(), web())
                val viewModel = viewModel(webPagingFlow = flowOf(Result.success(PagingData.from(webList))))

                val itemList = flowOf(viewModel.webPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe webList
            }
        }

        test("웹 선택 목록 페이지 조회에 실패해도 선택 상태는 그대로 표시한다") {
            runTest(mainDispatcher) {
                val web = web()
                val viewModel =
                    viewModel(
                        webPagingFlow = flowOf(Result.failure(IllegalStateException("web error"))),
                        savedWebListFlow = flowOf(Result.success(listOf(web))),
                    )
                viewModel.selectWeb(webId = web.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList shouldBe listOf(web)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-8bc7e7d0-9705-4bf2-ad5b-c7233fa2d634 WebDetail 메모 탭에서 진입하면 그 웹 항목만 선택된 상태로 시작한다") {
            runTest(mainDispatcher) {
                val target = web()
                val other = web()
                val viewModel =
                    viewModel(
                        initialWebId = target.id,
                        webPagingFlow = flowOf(Result.success(PagingData.from(listOf(target, other)))),
                        savedWebListFlow = flowOf(Result.success(listOf(target, other))),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList shouldBe listOf(target)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-8a446cb3-f4b7-4dde-aed0-222187c3edba WebDetail 메모 탭에서 진입해도 초기 선택을 해제하거나 더 선택할 수 있다") {
            runTest(mainDispatcher) {
                val target = web()
                val other = web()
                val viewModel =
                    viewModel(
                        initialWebId = target.id,
                        savedWebListFlow = flowOf(Result.success(listOf(target, other))),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().selectedWebList shouldBe listOf(target)

                    viewModel.unselectWeb(webId = target.id)
                    viewModel.selectWeb(webId = other.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList shouldBe listOf(other)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-e3ab310f-da8b-4f95-9484-ce8580f19ba6 삭제된 대상 웹 항목은 선택한 것으로 보이지 않지만 선택에 남는다") {
            runTest(mainDispatcher) {
                val deletedTarget = web()
                val viewModel =
                    viewModel(
                        initialWebId = deletedTarget.id,
                        savedWebListFlow = flowOf(Result.success(emptyList())),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.currentSelection() shouldBe MemoAddWebSelectionUiState(webIdSet = setOf(deletedTarget.id))
            }
        }

        test("TC-5355dda3-0c71-4395-ad7c-6091ab036911 진입하면 선택한 웹 항목이 없는 상태로 시작한다") {
            runTest(mainDispatcher) {
                val webList = listOf(web(), web())
                val viewModel =
                    viewModel(
                        webPagingFlow = flowOf(Result.success(PagingData.from(webList))),
                        savedWebListFlow = flowOf(Result.success(webList)),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-182019d3-4d24-47a9-bf9e-5c9eacb453aa TC-e6e37bb6-3f75-4339-bd54-49d403f22e5c 선택한 웹 항목을 즉시 노출하고 해제하면 즉시 제외한다") {
            runTest(mainDispatcher) {
                val web = web()
                val viewModel = viewModel(savedWebListFlow = flowOf(Result.success(listOf(web))))

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList.shouldBeEmpty()

                    viewModel.selectWeb(webId = web.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList shouldBe listOf(web)

                    viewModel.unselectWeb(webId = web.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-8048ff1f-2f8e-4896-a3a8-0884453d5379 한 번에 여러 웹 항목을 선택할 수 있다") {
            runTest(mainDispatcher) {
                val firstWeb = web()
                val secondWeb = web()
                val viewModel = viewModel(savedWebListFlow = flowOf(Result.success(listOf(firstWeb, secondWeb))))

                viewModel.uiState.test {
                    advanceUntilIdle()
                    viewModel.selectWeb(webId = firstWeb.id)
                    viewModel.selectWeb(webId = secondWeb.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList shouldBe listOf(firstWeb, secondWeb)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-1cbf3da8-4f9c-439c-8f7d-2b2e21881d1d 화면 구성이 변경되어도 선택한 웹 항목을 유지한다") {
            runTest(mainDispatcher) {
                val web = web()
                val viewModel = viewModel(savedWebListFlow = flowOf(Result.success(listOf(web))))

                viewModel.uiState.test {
                    advanceUntilIdle()
                    viewModel.selectWeb(webId = web.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList shouldBe listOf(web)
                    cancelAndIgnoreRemainingEvents()
                }

                // 화면 구성 변경으로 UI가 재생성되어 같은 ViewModel을 새로 구독해도 선택이 유지된다.
                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList shouldBe listOf(web)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-945664c8-eb43-42a1-bbdc-d9f3290167d2 선택한 웹 항목이 삭제되면 선택에서 제외된 것으로 표시된다") {
            runTest(mainDispatcher) {
                val remainingWeb = web()
                val removedWeb = web()
                val savedWebListFlow = MutableStateFlow(Result.success(listOf(remainingWeb, removedWeb)))
                val viewModel = viewModel(savedWebListFlow = savedWebListFlow)

                viewModel.selectWeb(webId = removedWeb.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList shouldBe listOf(removedWeb)

                    savedWebListFlow.value = Result.success(listOf(remainingWeb))
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-091ffad3-5a38-48c2-aba5-3d815113610a 선택한 뒤 삭제된 웹 항목도 선택으로 남는다") {
            runTest(mainDispatcher) {
                val remainingWeb = web()
                val deletedWeb = web()
                val savedWebListFlow = MutableStateFlow(Result.success(listOf(remainingWeb, deletedWeb)))
                val viewModel = viewModel(savedWebListFlow = savedWebListFlow)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    viewModel.selectWeb(webId = remainingWeb.id)
                    viewModel.selectWeb(webId = deletedWeb.id)
                    advanceUntilIdle()

                    savedWebListFlow.value = Result.success(listOf(remainingWeb))
                    advanceUntilIdle()
                    cancelAndIgnoreRemainingEvents()
                }

                viewModel.currentSelection().webIdSet shouldBe setOf(remainingWeb.id, deletedWeb.id)
            }
        }

        test("선택한 웹 항목의 선택을 해제하면 선택에서 빠진다") {
            runTest(mainDispatcher) {
                val addedWeb = web()
                val viewModel = viewModel(savedWebListFlow = flowOf(Result.success(listOf(addedWeb))))

                viewModel.selectWeb(webId = addedWeb.id)
                viewModel.unselectWeb(webId = addedWeb.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedWebList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }

                viewModel
                    .currentSelection()
                    .webIdSet
                    .shouldBeEmpty()
            }
        }

        test("TC-027e9d6f-0e02-4be7-9ec2-cf03b407ddc0 검색어가 바뀌면 새 검색어 기준으로 선택 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val allWebList = List(2) { web() }
                val matchedWebList = listOf(allWebList.first())
                val pageMemoSelectableWebUseCase = mockk<PageMemoSelectableWebUseCase>()
                every { pageMemoSelectableWebUseCase(parameter = "") } returns flowOf(Result.success(PagingData.from(allWebList)))
                every { pageMemoSelectableWebUseCase(parameter = SEARCH_QUERY) } returns flowOf(Result.success(PagingData.from(matchedWebList)))
                val viewModel = viewModel(pageMemoSelectableWebUseCase = pageMemoSelectableWebUseCase)

                viewModel.webPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allWebList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe matchedWebList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-ab0d8929-597d-4f30-a90d-5cf979c10608 검색어를 바꿔도 웹 입력에 표시하는 웹 항목은 그대로다") {
            runTest(mainDispatcher) {
                val web = web()
                val viewModel = viewModel(savedWebListFlow = flowOf(Result.success(listOf(web))))
                viewModel.selectWeb(webId = web.id)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe MemoWebInputUiState(selectedWebList = listOf(web))

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoWebInputUiState(selectedWebList = listOf(web), appliedQuery = SEARCH_QUERY)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private companion object {
        private const val SEARCH_QUERY = "Wiki"

        private fun web(): Web =
            Arb
                .web()
                .next()
                .copy(
                    isDeleted = false,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun viewModel(
            initialWebId: Uuid? = null,
            webPagingFlow: Flow<Result<PagingData<Web>>> = emptyFlow(),
            savedWebListFlow: Flow<Result<List<Web>>> = flowOf(Result.success(emptyList())),
            pageMemoSelectableWebUseCase: PageMemoSelectableWebUseCase =
                mockk<PageMemoSelectableWebUseCase>().apply {
                    every { this@apply(parameter = any()) } returns webPagingFlow
                },
        ): MemoAddWebViewModel {
            // 선택한 식별자로 저장소를 조회하는 동작을 저장된 웹 목록에서 골라내는 방식으로 대신한다.
            val getSelectedWebUseCase = mockk<GetSelectedWebUseCase>()
            every { getSelectedWebUseCase(parameter = any()) } answers {
                val webIdSet = firstArg<Set<Uuid>>()

                if (webIdSet.isEmpty()) {
                    flowOf(Result.success(emptyList()))
                } else {
                    savedWebListFlow.map { result -> result.map { webList -> webList.filter { web -> web.id in webIdSet } } }
                }
            }

            return MemoAddWebViewModel(
                savedStateHandle = SavedStateHandle(),
                initialWebId = initialWebId,
                pageMemoSelectableWebUseCase = pageMemoSelectableWebUseCase,
                getSelectedWebUseCase = getSelectedWebUseCase,
            )
        }
    }
}
