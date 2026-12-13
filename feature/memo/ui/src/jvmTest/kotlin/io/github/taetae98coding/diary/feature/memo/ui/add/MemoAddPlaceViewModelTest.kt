@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.testing.place.place
import io.github.taetae98coding.diary.domain.place.usecase.GetSelectedPlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.PagePlaceUseCase
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlaceInputUiState
import io.github.taetae98coding.diary.library.coroutines.flow.INPUT_IDLE_DELAY
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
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

class MemoAddPlaceViewModelTest : FunSpec() {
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

        test("TC-65b06f4e-afc1-49bb-8e71-b7d9992aaa08 선택한 장소의 제목, 컬러, 위치가 바뀌면 장소 카드에 바로 반영된다") {
            runTest(mainDispatcher) {
                val place = place()
                val changedPlace =
                    place.copy(
                        detail =
                            Arb
                                .place()
                                .next()
                                .detail
                                .copy(title = "changed-${Arb.string().next()}"),
                    )
                val savedPlaceListFlow = MutableStateFlow(Result.success(listOf(place)))
                val viewModel = viewModel(savedPlaceListFlow = savedPlaceListFlow)

                viewModel.selectPlace(placeId = place.id)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().selectedPlaceList shouldBe listOf(place)

                    savedPlaceListFlow.value = Result.success(listOf(changedPlace))
                    advanceUntilIdle()

                    val selectedPlace = expectMostRecentItem().selectedPlaceList.single()
                    selectedPlace.detail.title shouldBe changedPlace.detail.title
                    selectedPlace.detail.color shouldBe changedPlace.detail.color
                    selectedPlace.detail.coordinate shouldBe changedPlace.detail.coordinate
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-338aec84-a9b2-42ce-9cb2-eadfa29397c0 복원 뒤 새로 만든 화면이 되살린 검색어를 알리면 입력 정지 대기 시간 뒤 그 검색어로 좁힌 목록을 보여 준다") {
            runTest(mainDispatcher) {
                val query = Arb.alphanumericString(prefix = "Query").next()
                val allList = List(2) { place() }
                val matchedList = listOf(allList.first())
                val useCase = mockk<PagePlaceUseCase>()
                every { useCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.DEFAULT)) } returns flowOf(Result.success(PagingData.from(allList)))
                every { useCase(parameter = PagePlaceUseCase.Parameter(query = query, sort = ListSort.DEFAULT)) } returns flowOf(Result.success(PagingData.from(matchedList)))
                val viewModel = viewModel(pagePlaceUseCase = useCase)

                viewModel.placePagingData.test {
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

        test("선택한 장소가 조회되지 않으면 장소 카드는 로딩 상태를 유지한다") {
            runTest(mainDispatcher) {
                val place = place()
                val viewModel = viewModel(savedPlaceListFlow = emptyFlow())

                viewModel.selectPlace(placeId = place.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("선택한 장소 조회에 실패하면 장소 카드는 로딩 상태를 유지한다") {
            runTest(mainDispatcher) {
                val place = place()
                val viewModel = viewModel(savedPlaceListFlow = flowOf(Result.failure(IllegalStateException("place error"))))

                viewModel.selectPlace(placeId = place.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("장소 선택 목록은 페이지 조회 결과를 그대로 전달한다") {
            runTest(mainDispatcher) {
                val placeList = listOf(place(), place())
                val viewModel = viewModel(placePagingFlow = flowOf(Result.success(PagingData.from(placeList))))

                val itemList = flowOf(viewModel.placePagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe placeList
            }
        }

        test("장소 선택 목록 페이지 조회에 실패하면 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(placePagingFlow = flowOf(Result.failure(IllegalStateException("place error"))))

                viewModel.placePagingData.test {
                    advanceUntilIdle()
                    flowOf(expectMostRecentItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()
            }
        }

        test("TC-8bc7e7d0-9705-4bf2-ad5b-c7233fa2d634 PlaceDetail 메모 탭에서 진입하면 그 장소만 선택된 상태로 시작한다") {
            runTest(mainDispatcher) {
                val target = place()
                val other = place()
                val viewModel =
                    viewModel(
                        initialPlaceId = target.id,
                        placePagingFlow = flowOf(Result.success(PagingData.from(listOf(target, other)))),
                        savedPlaceListFlow = flowOf(Result.success(listOf(target, other))),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList shouldBe listOf(target)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-8a446cb3-f4b7-4dde-aed0-222187c3edba PlaceDetail 메모 탭에서 진입해도 초기 선택을 해제하거나 더 선택할 수 있다") {
            runTest(mainDispatcher) {
                val target = place()
                val other = place()
                val viewModel =
                    viewModel(
                        initialPlaceId = target.id,
                        savedPlaceListFlow = flowOf(Result.success(listOf(target, other))),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().selectedPlaceList shouldBe listOf(target)

                    viewModel.unselectPlace(placeId = target.id)
                    viewModel.selectPlace(placeId = other.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList shouldBe listOf(other)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-e3ab310f-da8b-4f95-9484-ce8580f19ba6 삭제된 대상 장소는 선택한 것으로 보이지 않지만 선택에 남는다") {
            runTest(mainDispatcher) {
                val deletedTarget = place()
                val viewModel =
                    viewModel(
                        initialPlaceId = deletedTarget.id,
                        savedPlaceListFlow = flowOf(Result.success(emptyList())),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.currentSelection() shouldBe MemoAddPlaceSelectionUiState(placeIdSet = setOf(deletedTarget.id))
            }
        }

        test("TC-bc3f31af-16ec-41b2-b0d5-9adbd70de1d1 진입하면 선택한 장소가 없는 상태로 시작한다") {
            runTest(mainDispatcher) {
                val placeList = listOf(place(), place())
                val viewModel =
                    viewModel(
                        placePagingFlow = flowOf(Result.success(PagingData.from(placeList))),
                        savedPlaceListFlow = flowOf(Result.success(placeList)),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("선택한 장소를 즉시 선택 장소 목록으로 노출하고 해제하면 즉시 제외한다") {
            runTest(mainDispatcher) {
                val place = place()
                val viewModel = viewModel(savedPlaceListFlow = flowOf(Result.success(listOf(place))))

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList.shouldBeEmpty()

                    viewModel.selectPlace(placeId = place.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList shouldBe listOf(place)

                    viewModel.unselectPlace(placeId = place.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-ab2ece94-f511-437c-8719-99cd4027364c 화면 구성이 변경되어도 선택한 장소를 유지한다") {
            runTest(mainDispatcher) {
                val place = place()
                val viewModel = viewModel(savedPlaceListFlow = flowOf(Result.success(listOf(place))))

                viewModel.uiState.test {
                    advanceUntilIdle()
                    viewModel.selectPlace(placeId = place.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList shouldBe listOf(place)
                    cancelAndIgnoreRemainingEvents()
                }

                // 화면 구성 변경으로 UI가 재생성되어 같은 ViewModel을 새로 구독해도 선택이 유지된다.
                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList shouldBe listOf(place)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-f97ab42a-b037-45f2-817d-791adbec3df9 선택한 장소가 삭제되면 선택에서 제외된 것으로 표시된다") {
            runTest(mainDispatcher) {
                val remainingPlace = place()
                val removedPlace = place()
                val savedPlaceListFlow = MutableStateFlow(Result.success(listOf(remainingPlace, removedPlace)))
                val viewModel = viewModel(savedPlaceListFlow = savedPlaceListFlow)

                viewModel.selectPlace(placeId = removedPlace.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList shouldBe listOf(removedPlace)

                    savedPlaceListFlow.value = Result.success(listOf(remainingPlace))
                    advanceUntilIdle()

                    expectMostRecentItem().selectedPlaceList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-5cd9d853-1b39-4712-9282-b33a84585338 선택한 뒤 삭제된 장소도 선택으로 남는다") {
            runTest(mainDispatcher) {
                val remainingPlace = place()
                val deletedPlace = place()
                val savedPlaceListFlow = MutableStateFlow(Result.success(listOf(remainingPlace, deletedPlace)))
                val viewModel = viewModel(savedPlaceListFlow = savedPlaceListFlow)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    viewModel.selectPlace(placeId = remainingPlace.id)
                    viewModel.selectPlace(placeId = deletedPlace.id)
                    advanceUntilIdle()

                    savedPlaceListFlow.value = Result.success(listOf(remainingPlace))
                    advanceUntilIdle()
                    cancelAndIgnoreRemainingEvents()
                }

                viewModel.currentSelection().placeIdSet shouldBe setOf(remainingPlace.id, deletedPlace.id)
            }
        }

        test("선택할 수 있는 장소에 없는 장소도 선택으로 남는다") {
            runTest(mainDispatcher) {
                val selectablePlace = place()
                val unselectablePlace = place()
                val viewModel = viewModel(savedPlaceListFlow = flowOf(Result.success(listOf(selectablePlace))))

                viewModel.uiState.test {
                    advanceUntilIdle()
                    viewModel.selectPlace(placeId = selectablePlace.id)
                    viewModel.selectPlace(placeId = unselectablePlace.id)
                    advanceUntilIdle()
                    cancelAndIgnoreRemainingEvents()
                }

                viewModel.currentSelection().placeIdSet shouldBe setOf(selectablePlace.id, unselectablePlace.id)
            }
        }
        searchTests()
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

        test("TC-3ddcd5d5-32ec-4787-b118-31b9b2901311 검색어를 바꿔도 카드에 노출하는 장소는 그대로다") {
            runTest(mainDispatcher) {
                val place = place()
                val viewModel = viewModel(savedPlaceListFlow = flowOf(Result.success(listOf(place))))
                viewModel.selectPlace(placeId = place.id)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = listOf(place))

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoPlaceInputUiState(isSelectedPlaceLoaded = true, selectedPlaceList = listOf(place), appliedQuery = SEARCH_QUERY)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private companion object {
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
            initialPlaceId: Uuid? = null,
            placePagingFlow: Flow<Result<PagingData<Place>>> = emptyFlow(),
            savedPlaceListFlow: Flow<Result<List<Place>>> = flowOf(Result.success(emptyList())),
            pagePlaceUseCase: PagePlaceUseCase =
                mockk<PagePlaceUseCase>().apply {
                    every { this@apply(parameter = any()) } returns placePagingFlow
                },
        ): MemoAddPlaceViewModel {
            // 선택한 식별자로 저장소를 조회하는 동작을 저장된 장소 목록에서 골라내는 방식으로 대신한다.
            val getSelectedPlaceUseCase = mockk<GetSelectedPlaceUseCase>()
            every { getSelectedPlaceUseCase(parameter = any()) } answers {
                val placeIdSet = firstArg<Set<Uuid>>()

                if (placeIdSet.isEmpty()) {
                    flowOf(Result.success(emptyList()))
                } else {
                    savedPlaceListFlow.map { result -> result.map { placeList -> placeList.filter { place -> place.id in placeIdSet } } }
                }
            }

            return MemoAddPlaceViewModel(
                savedStateHandle = SavedStateHandle(),
                initialPlaceId = initialPlaceId,
                pagePlaceUseCase = pagePlaceUseCase,
                getSelectedPlaceUseCase = getSelectedPlaceUseCase,
            )
        }
    }
}
