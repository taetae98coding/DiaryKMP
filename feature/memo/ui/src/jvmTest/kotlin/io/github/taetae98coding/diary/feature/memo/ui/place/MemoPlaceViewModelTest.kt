@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.place

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.testing.place.place
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoPlaceUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoPlaceUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RemoveMemoPlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.PagePlaceUseCase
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class MemoPlaceViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-41b7a438-c9ca-4fa5-9c6f-dfddd2dca958 선택 목록을 열지 않아도 선택할 수 있는 장소 전체를 빈 검색어로 조회한다") {
            runTest(mainDispatcher) {
                val item = place()
                val pagePlaceUseCase = mockk<PagePlaceUseCase>()
                every { pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.DEFAULT)) } returns flowOf(Result.success(PagingData.from(listOf(item))))
                val viewModel = viewModel(pagePlaceUseCase = pagePlaceUseCase)

                val itemList = flowOf(viewModel.selectablePlacePagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe listOf(item)
                verify(exactly = 1) { pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.DEFAULT)) }
            }
        }

        test("저장된 장소 연결이 조회되지 않으면 로딩 상태를 유지한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(memoPlaceFlow = emptyFlow())

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("장소 목록 페이지 조회에 실패하면 빈 목록을 노출하고 선택 상태는 그대로 표시한다") {
            runTest(mainDispatcher) {
                val connectedPlace = place()
                val viewModel =
                    viewModel(
                        placePagingFlow = flowOf(Result.failure(IllegalStateException("place error"))),
                        memoPlaceFlow = flowOf(Result.success(listOf(connectedPlace))),
                    )

                viewModel.placePagingData.test {
                    advanceUntilIdle()
                    flowOf(expectMostRecentItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = listOf(connectedPlace))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("장소 목록 페이지 조회 결과를 그대로 전달한다") {
            runTest(mainDispatcher) {
                val placeList = List(2) { place() }
                val viewModel = viewModel(placePagingFlow = flowOf(Result.success(PagingData.from(placeList))))

                val itemList = flowOf(viewModel.placePagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe placeList
            }
        }

        test("저장된 장소 연결 조회에 실패하면 로딩 상태를 유지한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(memoPlaceFlow = flowOf(Result.failure(IllegalStateException("memo place error"))))

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()
                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-acdcbc3e-70a1-42cd-aef5-4605de7db1ad 장소 목록이 준비되지 않아도 선택한 장소를 표시한다") {
            runTest(mainDispatcher) {
                val connectedPlace = place()
                val viewModel =
                    viewModel(
                        placePagingFlow = emptyFlow(),
                        memoPlaceFlow = flowOf(Result.success(listOf(connectedPlace))),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = listOf(connectedPlace))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-8b243328-139d-410d-82b7-315fea5621a5 장소 카드에 저장된 장소 연결이 표시된다") {
            runTest(mainDispatcher) {
                val connectedPlace = place()
                val otherPlace = place()
                val viewModel =
                    viewModel(
                        placePagingFlow = flowOf(Result.success(PagingData.from(listOf(connectedPlace, otherPlace)))),
                        memoPlaceFlow = flowOf(Result.success(listOf(connectedPlace))),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = listOf(connectedPlace))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-f71b8c94-f25e-4f04-b3a1-a837863a6ab0 다른 경로로 저장된 장소 연결이 바뀌면 장소 카드에 반영된다") {
            runTest(mainDispatcher) {
                val place = place()
                val memoPlaceFlow = MutableStateFlow(Result.success(emptyList<Place>()))
                val viewModel =
                    viewModel(
                        placePagingFlow = flowOf(Result.success(PagingData.from(listOf(place)))),
                        memoPlaceFlow = memoPlaceFlow,
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = emptyList())

                    memoPlaceFlow.value = Result.success(listOf(place))
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = listOf(place))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-eb05fee1-a6e0-493b-8b69-4d6cbd442908 장소 연결 변경에 실패하면 별도 안내 없이 저장된 연결을 그대로 표시한다") {
            runTest(mainDispatcher) {
                val connectedPlace = place()
                val otherPlace = place()
                val addMemoPlaceUseCase = mockk<AddMemoPlaceUseCase>()
                coEvery { addMemoPlaceUseCase(any<AddMemoPlaceUseCase.Parameter>()) } returns Result.failure(IllegalStateException("save error"))
                val removeMemoPlaceUseCase = mockk<RemoveMemoPlaceUseCase>()
                coEvery { removeMemoPlaceUseCase(any<RemoveMemoPlaceUseCase.Parameter>()) } returns Result.failure(IllegalStateException("save error"))
                val viewModel =
                    viewModel(
                        placePagingFlow = flowOf(Result.success(PagingData.from(listOf(connectedPlace, otherPlace)))),
                        memoPlaceFlow = flowOf(Result.success(listOf(connectedPlace))),
                        addMemoPlaceUseCase = addMemoPlaceUseCase,
                        removeMemoPlaceUseCase = removeMemoPlaceUseCase,
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()

                    val savedUiState = expectMostRecentItem()
                    savedUiState shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = listOf(connectedPlace))

                    viewModel.selectPlace(placeId = otherPlace.id)
                    viewModel.unselectPlace(placeId = connectedPlace.id)
                    advanceUntilIdle()

                    expectNoEvents()
                    viewModel.uiState.value shouldBe savedUiState
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-7cf65b5b-70b2-4298-ac53-3303c960aff2 삭제된 장소는 선택한 것으로 표시하지 않는다") {
            runTest(mainDispatcher) {
                val remainingPlace = place()
                val deletedPlace = place()
                val memoPlaceFlow = MutableStateFlow(Result.success(listOf(deletedPlace)))
                val viewModel =
                    viewModel(
                        placePagingFlow = flowOf(Result.success(PagingData.from(listOf(remainingPlace, deletedPlace)))),
                        memoPlaceFlow = memoPlaceFlow,
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = listOf(deletedPlace))

                    memoPlaceFlow.value = Result.success(emptyList())
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = emptyList())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("장소를 선택하면 그 메모와 장소의 연결 추가를 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val placeId = Arb.kotlinUuid().next()
                val addMemoPlaceUseCase = mockk<AddMemoPlaceUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, addMemoPlaceUseCase = addMemoPlaceUseCase)

                viewModel.selectPlace(placeId = placeId)
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoPlaceUseCase(AddMemoPlaceUseCase.Parameter(memoId = id, placeId = placeId)) }
            }
        }

        test("장소 선택을 해제하면 그 메모와 장소의 연결 제거를 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val placeId = Arb.kotlinUuid().next()
                val removeMemoPlaceUseCase = mockk<RemoveMemoPlaceUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, removeMemoPlaceUseCase = removeMemoPlaceUseCase)

                viewModel.unselectPlace(placeId = placeId)
                advanceUntilIdle()

                coVerify(exactly = 1) { removeMemoPlaceUseCase(RemoveMemoPlaceUseCase.Parameter(memoId = id, placeId = placeId)) }
            }
        }

        test("TC-272f0653-ae21-41ac-be9b-05b19642e54c 앞선 장소 연결 변경이 처리 중이어도 뒤이은 장소 연결 변경을 처리한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val firstPlaceId = Arb.kotlinUuid().next()
                val secondPlaceId = Arb.kotlinUuid().next()
                val completion = CompletableDeferred<Result<Unit>>()
                val addMemoPlaceUseCase = mockk<AddMemoPlaceUseCase>()
                coEvery { addMemoPlaceUseCase(any()) } coAnswers { completion.await() }
                val viewModel = viewModel(id = id, addMemoPlaceUseCase = addMemoPlaceUseCase)

                viewModel.selectPlace(placeId = firstPlaceId)
                runCurrent()
                viewModel.selectPlace(placeId = secondPlaceId)
                runCurrent()
                completion.complete(Result.success(Unit))
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoPlaceUseCase(AddMemoPlaceUseCase.Parameter(memoId = id, placeId = firstPlaceId)) }
                coVerify(exactly = 1) { addMemoPlaceUseCase(AddMemoPlaceUseCase.Parameter(memoId = id, placeId = secondPlaceId)) }
            }
        }
        searchTests()
        searchStateTests()
    }

    private fun searchTests() {
        test("TC-56d7583e-169a-4162-b65f-8c12d501a15a 검색어가 바뀌면 새 검색어 기준으로 선택 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val allPlaceList = List(2) { place() }
                val matchedPlaceList = listOf(allPlaceList.first())
                val pagePlaceUseCase = mockk<PagePlaceUseCase>()
                every { pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.DEFAULT)) } returns flowOf(Result.success(PagingData.from(allPlaceList)))
                every { pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = SEARCH_QUERY, sort = ListSort.DEFAULT)) } returns flowOf(Result.success(PagingData.from(matchedPlaceList)))
                val viewModel = viewModel(pagePlaceUseCase = pagePlaceUseCase)

                viewModel.placePagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allPlaceList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe matchedPlaceList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-ebc3f1bd-8bba-4455-b56e-d64037f9c07a 검색어를 바꿔 다시 조회하다 실패하면 이전 장소을 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val placeList = List(2) { place() }
                val pagePlaceUseCase = mockk<PagePlaceUseCase>()
                every { pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.DEFAULT)) } returns flowOf(Result.success(PagingData.from(placeList)))
                every { pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = SEARCH_QUERY, sort = ListSort.DEFAULT)) } returns flowOf(Result.failure(IllegalStateException()))
                val viewModel = viewModel(pagePlaceUseCase = pagePlaceUseCase)

                viewModel.placePagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe placeList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private fun searchStateTests() {
        test("TC-3ddcd5d5-32ec-4787-b118-31b9b2901311 검색어를 바꿔도 카드에 노출하는 장소는 그대로다") {
            runTest(mainDispatcher) {
                val connectedPlaceList = List(2) { place() }
                val viewModel = viewModel(memoPlaceFlow = flowOf(Result.success(connectedPlaceList)))

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoPlaceInputUiState()
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe
                        MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = connectedPlaceList)

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = connectedPlaceList, appliedQuery = SEARCH_QUERY)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-5833576a-1a50-410a-a08c-16171ab49d4c 같은 Place 선택이나 선택 해제가 진행 중일 때 다시 요청하면 한 번만 실행한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val placeId = Arb.kotlinUuid().next()
                val addMemoPlaceUseCase = mockk<AddMemoPlaceUseCase>(relaxed = true)
                val removeMemoPlaceUseCase = mockk<RemoveMemoPlaceUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, addMemoPlaceUseCase = addMemoPlaceUseCase, removeMemoPlaceUseCase = removeMemoPlaceUseCase)

                viewModel.selectPlace(placeId = placeId)
                viewModel.selectPlace(placeId = placeId)
                viewModel.unselectPlace(placeId = placeId)
                viewModel.unselectPlace(placeId = placeId)
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoPlaceUseCase(parameter = AddMemoPlaceUseCase.Parameter(memoId = id, placeId = placeId)) }
                coVerify(exactly = 1) { removeMemoPlaceUseCase(parameter = RemoveMemoPlaceUseCase.Parameter(memoId = id, placeId = placeId)) }
            }
        }
    }

    public companion object {
        private const val SEARCH_QUERY = "Riverside"

        private fun place(): Place =
            Arb
                .place()
                .next()
                .copy(
                    isDeleted = false,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun viewModel(
            id: Uuid = Arb.kotlinUuid().next(),
            placePagingFlow: Flow<Result<PagingData<Place>>> = emptyFlow(),
            memoPlaceFlow: Flow<Result<List<Place>>> = emptyFlow(),
            addMemoPlaceUseCase: AddMemoPlaceUseCase = mockk(relaxed = true),
            removeMemoPlaceUseCase: RemoveMemoPlaceUseCase = mockk(relaxed = true),
            pagePlaceUseCase: PagePlaceUseCase =
                mockk<PagePlaceUseCase>().apply {
                    every { this@apply(parameter = any()) } returns placePagingFlow
                },
        ): MemoPlaceViewModel {
            val getMemoPlaceUseCase = mockk<GetMemoPlaceUseCase>()
            every { getMemoPlaceUseCase(any()) } returns memoPlaceFlow

            return MemoPlaceViewModel(
                id = id,
                pagePlaceUseCase = pagePlaceUseCase,
                getMemoPlaceUseCase = getMemoPlaceUseCase,
                addMemoPlaceUseCase = addMemoPlaceUseCase,
                removeMemoPlaceUseCase = removeMemoPlaceUseCase,
            )
        }
    }
}
