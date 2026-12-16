@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.place.ui.home.list

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.place.PlaceListEffect
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.location.CoordinateBounds
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.model.place.PlaceDetail
import io.github.taetae98coding.diary.core.testing.location.coordinateBounds
import io.github.taetae98coding.diary.core.testing.paging.appendFailingPagingData
import io.github.taetae98coding.diary.core.testing.place.placeDetail
import io.github.taetae98coding.diary.domain.place.usecase.DeletePlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.GetPlaceListUseCase
import io.github.taetae98coding.diary.domain.place.usecase.PagePlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.RestorePlaceUseCase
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
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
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
import kotlin.uuid.Uuid

class PlaceHomePlaceListViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-964e27af-7d54-4aa9-8b49-6b1108fc3f7c 보이는 영역이 알려지면 그 영역의 장소 목록을 제공한다") {
            runTest(mainDispatcher) {
                val bounds = Arb.coordinateBounds().next()
                val placeList = placeList(PLACE_COUNT)
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                every { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.TITLE)) } returns flowOf(Result.success(placeList))

                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase)

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    viewModel.updateVisibleBounds(bounds)

                    awaitItem() shouldBe placeList
                }

                verify(exactly = 1) { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.TITLE)) }
            }
        }

        test("TC-61830c52-0b85-49ba-bb11-531bd3262895 보이는 영역이 바뀌면 바뀐 영역의 장소 목록으로 갱신한다") {
            runTest(mainDispatcher) {
                val beforeBounds = Arb.coordinateBounds().next()
                val afterBounds = Arb.coordinateBounds().next()
                val beforePlaceList = placeList(PLACE_COUNT)
                val afterPlaceList = placeList(PLACE_COUNT)
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                every { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = beforeBounds, sort = ListSort.TITLE)) } returns flowOf(Result.success(beforePlaceList))
                every { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = afterBounds, sort = ListSort.TITLE)) } returns flowOf(Result.success(afterPlaceList))

                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase)

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    viewModel.updateVisibleBounds(beforeBounds)
                    awaitItem() shouldBe beforePlaceList

                    viewModel.updateVisibleBounds(afterBounds)
                    awaitItem() shouldBe afterPlaceList
                }
            }
        }

        test("TC-7f232c58-f9dc-4789-a0e9-6a63a1736175 보이는 영역 안에 장소가 없으면 빈 목록을 제공한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase(Result.success(emptyList())))

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    viewModel.updateVisibleBounds(Arb.coordinateBounds().next())

                    advanceUntilIdle()
                    expectNoEvents()
                }
            }
        }

        test("TC-415d2502-9395-4180-bdeb-eed7c2f15235 보이는 영역을 확인하기 전에는 장소를 조회하지 않고 빈 목록을 제공한다") {
            runTest(mainDispatcher) {
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase)

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    advanceUntilIdle()
                    expectNoEvents()
                }

                verify(exactly = 0) { getPlaceListUseCase(parameter = any()) }
            }
        }

        test("TC-539d7bfe-bc54-4f17-a7f2-9811a78abdd9 조회 결과가 바뀌면 장소 목록을 갱신한다") {
            runTest(mainDispatcher) {
                val bounds = Arb.coordinateBounds().next()
                val beforePlaceList = placeList(PLACE_COUNT)
                val addedPlace = place()
                val placeListFlow = MutableStateFlow(Result.success(beforePlaceList))
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                every { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.TITLE)) } returns placeListFlow

                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase)

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    viewModel.updateVisibleBounds(bounds)
                    awaitItem() shouldBe beforePlaceList

                    placeListFlow.value = Result.success(beforePlaceList + addedPlace)
                    awaitItem() shouldBe beforePlaceList + addedPlace
                }
            }
        }

        test("TC-2d36d864-2035-4e4e-8684-46e360f9705d 목록을 조회하지 못하면 빈 상태로 제공한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase(Result.failure(IllegalStateException("query error"))))

                viewModel.placeListUiState.test {
                    awaitItem().isEmpty shouldBe false

                    viewModel.updateVisibleBounds(Arb.coordinateBounds().next())

                    val uiState = awaitItem()
                    uiState.placeList.shouldBeEmpty()
                    uiState.isEmpty shouldBe true
                }
            }
        }

        test("TC-0a79258f-5fd4-4075-a970-23465689b975 새로고침으로 기기에 저장된 장소가 보이는 영역 안에 있으면 목록에 나타난다") {
            runTest(mainDispatcher) {
                val bounds = Arb.coordinateBounds().next()
                val shownPlaceList = placeList(PLACE_COUNT)
                val receivedPlace = place()
                val placeListFlow = MutableStateFlow(Result.success(shownPlaceList))
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                every { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.TITLE)) } returns placeListFlow

                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase)

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    viewModel.updateVisibleBounds(bounds)
                    awaitItem() shouldBe shownPlaceList

                    placeListFlow.value = Result.success(shownPlaceList + receivedPlace)

                    awaitItem() shouldBe shownPlaceList + receivedPlace
                }

                verify(exactly = 1) { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.TITLE)) }
            }
        }

        test("TC-fadd65fd-b49e-4f02-9d8a-1d8f4122be2f 보이는 영역이 바뀌면 앞선 조회를 기다리지 않고 새 영역의 목록으로 갱신한다") {
            runTest(mainDispatcher) {
                val beforeBounds = Arb.coordinateBounds().next()
                val afterBounds = Arb.coordinateBounds().next()
                val beforePlaceList = placeList(PLACE_COUNT)
                val afterPlaceList = placeList(PLACE_COUNT)
                val beforePlaceListFlow = MutableStateFlow(Result.success(beforePlaceList))
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                every { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = beforeBounds, sort = ListSort.TITLE)) } returns beforePlaceListFlow
                every { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = afterBounds, sort = ListSort.TITLE)) } returns flowOf(Result.success(afterPlaceList))

                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase)

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    viewModel.updateVisibleBounds(beforeBounds)
                    awaitItem() shouldBe beforePlaceList

                    viewModel.updateVisibleBounds(afterBounds)
                    awaitItem() shouldBe afterPlaceList

                    beforePlaceListFlow.value = Result.success(beforePlaceList + place())
                    advanceUntilIdle()
                    expectNoEvents()
                }
            }
        }

        test("보이는 영역이 없어지면 빈 목록으로 되돌린다") {
            runTest(mainDispatcher) {
                val bounds = Arb.coordinateBounds().next()
                val placeList = placeList(PLACE_COUNT)
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                every { getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.TITLE)) } returns flowOf(Result.success(placeList))

                val viewModel = viewModel(getPlaceListUseCase = getPlaceListUseCase)

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    viewModel.updateVisibleBounds(bounds)
                    awaitItem() shouldBe placeList

                    viewModel.updateVisibleBounds(null)
                    awaitItem() shouldBe emptyList()
                }
            }
        }

        test("TC-2340c6e7-13a5-4728-9f1a-1d0b3847f8b0 TC-edda8644-9fe2-4b74-b810-abb7c9a12a7a 목록 모드는 보이는 영역과 무관하게 계정의 장소를 제공한다") {
            runTest(mainDispatcher) {
                val placeList = placeList(PLACE_COUNT)
                val viewModel =
                    viewModel(
                        getPlaceListUseCase = getPlaceListUseCase(Result.success(emptyList())),
                        placePagingFlow = flowOf(Result.success(PagingData.from(placeList))),
                    )

                viewModel.updateVisibleBounds(Arb.coordinateBounds().next())

                flowOf(viewModel.placePagingData.first()).asSnapshot() shouldBe placeList
            }
        }

        test("TC-8b86ec99-2778-490f-bd5f-772bac789153 계정의 장소를 조회하지 못하면 목록 모드에 노출하는 장소가 없다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(placePagingFlow = flowOf(Result.failure(IllegalStateException("account error"))))

                flowOf(viewModel.placePagingData.first()).asSnapshot().shouldBeEmpty()
            }
        }

        test("TC-bab09598-8421-4424-b1f4-2a18af1b800e 삭제에 성공하면 그 장소의 삭제를 요청하고 삭제 안내를 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deletePlaceUseCase = mockk<DeletePlaceUseCase>()
                coEvery { deletePlaceUseCase(parameter = id) } returns Result.success(1)
                val viewModel = viewModel(deletePlaceUseCase = deletePlaceUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = id)

                    awaitItem() shouldBe PlaceListEffect.Deleted(id = id)
                    expectNoEvents()
                }
                coVerify(exactly = 1) { deletePlaceUseCase(parameter = id) }
            }
        }

        test("TC-78e6f0b4-f324-41a5-9c0f-8d979f8661d4 삭제가 저장되지 못하면 삭제 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deletePlaceUseCase = mockk<DeletePlaceUseCase>()
                coEvery { deletePlaceUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel = viewModel(deletePlaceUseCase = deletePlaceUseCase)

                viewModel.effect.test {
                    viewModel.delete(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-a9ca11c9-6511-4639-8078-b7ed9e907faf 실행 취소하면 그 장소의 삭제를 되돌리는 요청을 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restorePlaceUseCase = mockk<RestorePlaceUseCase>()
                coEvery { restorePlaceUseCase(parameter = id) } returns Result.success(1)
                val viewModel = viewModel(restorePlaceUseCase = restorePlaceUseCase)

                viewModel.restore(id = id)
                advanceUntilIdle()

                coVerify(exactly = 1) { restorePlaceUseCase(parameter = id) }
            }
        }

        test("같은 장소의 삭제나 실행 취소가 진행 중일 때 다시 요청하면 한 번만 실행한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val gate = CompletableDeferred<Unit>()
                val deletePlaceUseCase = mockk<DeletePlaceUseCase>()
                coEvery { deletePlaceUseCase(parameter = id) } coAnswers {
                    gate.await()
                    Result.success(1)
                }
                val restorePlaceUseCase = mockk<RestorePlaceUseCase>()
                coEvery { restorePlaceUseCase(parameter = id) } coAnswers {
                    gate.await()
                    Result.success(1)
                }
                val viewModel = viewModel(deletePlaceUseCase = deletePlaceUseCase, restorePlaceUseCase = restorePlaceUseCase)

                viewModel.delete(id = id)
                viewModel.delete(id = id)
                viewModel.restore(id = id)
                viewModel.restore(id = id)
                runCurrent()
                gate.complete(Unit)
                advanceUntilIdle()

                coVerify(exactly = 1) { deletePlaceUseCase(parameter = id) }
                coVerify(exactly = 1) { restorePlaceUseCase(parameter = id) }
            }
        }

        test("TC-71fd8e18-3a06-4d57-aade-0cd5052a8bf8 실행 취소를 저장하지 못하면 별도 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restorePlaceUseCase = mockk<RestorePlaceUseCase>()
                coEvery { restorePlaceUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel = viewModel(restorePlaceUseCase = restorePlaceUseCase)

                viewModel.effect.test {
                    viewModel.restore(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
                coVerify(exactly = 1) { restorePlaceUseCase(parameter = id) }
            }
        }

        test("TC-ce63dac9-0f58-4869-a592-14a66d69ad15 정렬을 바꾸면 두 보기 모드의 목록에 함께 적용된다") {
            runTest(mainDispatcher) {
                val bounds = Arb.coordinateBounds().next()
                val titlePlaceList = placeList(PLACE_COUNT)
                val recentlyUpdatedPlaceList = placeList(PLACE_COUNT)
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                every {
                    getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.TITLE))
                } returns flowOf(Result.success(titlePlaceList))
                every {
                    getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.RECENTLY_UPDATED))
                } returns flowOf(Result.success(recentlyUpdatedPlaceList))
                val pagePlaceUseCase = mockk<PagePlaceUseCase>()
                every { pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.TITLE)) } returns flowOf(Result.success(PagingData.from(titlePlaceList)))
                every {
                    pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.RECENTLY_UPDATED))
                } returns flowOf(Result.success(PagingData.from(recentlyUpdatedPlaceList)))
                val viewModel =
                    viewModel(
                        getPlaceListUseCase = getPlaceListUseCase,
                        pagePlaceUseCase = pagePlaceUseCase,
                    )

                viewModel.placeListFlow().test {
                    awaitItem() shouldBe emptyList()

                    viewModel.updateVisibleBounds(bounds)
                    awaitItem() shouldBe titlePlaceList

                    viewModel.select(sort = ListSort.RECENTLY_UPDATED)
                    awaitItem() shouldBe recentlyUpdatedPlaceList

                    cancelAndIgnoreRemainingEvents()
                }
                flowOf(viewModel.placePagingData.first()).asSnapshot() shouldBe recentlyUpdatedPlaceList
                viewModel.sortUiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
                }
            }
        }

        test("TC-f228a2a2-38b6-45a4-8bd5-68c5bf4f381e 시스템이 앱을 정리했다가 다시 만들어도 고른 정렬을 복원한다") {
            runTest(mainDispatcher) {
                val bounds = Arb.coordinateBounds().next()
                val recentlyUpdatedPlaceList = placeList(PLACE_COUNT)
                val getPlaceListUseCase = mockk<GetPlaceListUseCase>()
                every {
                    getPlaceListUseCase(parameter = GetPlaceListUseCase.Parameter(bounds = bounds, sort = ListSort.RECENTLY_UPDATED))
                } returns flowOf(Result.success(recentlyUpdatedPlaceList))
                val pagePlaceUseCase = mockk<PagePlaceUseCase>()
                every {
                    pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.RECENTLY_UPDATED))
                } returns flowOf(Result.success(PagingData.from(recentlyUpdatedPlaceList)))
                val savedStateHandle = SavedStateHandle()
                viewModel(savedStateHandle = savedStateHandle).select(sort = ListSort.RECENTLY_UPDATED)

                // 시스템이 앱을 정리하면 ViewModel은 사라지고 저장해 둔 상태만 새 ViewModel에 넘어온다.
                val restored =
                    viewModel(
                        savedStateHandle = SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }),
                        getPlaceListUseCase = getPlaceListUseCase,
                        pagePlaceUseCase = pagePlaceUseCase,
                    )

                restored.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
                restored.placeListFlow().test {
                    restored.updateVisibleBounds(bounds)
                    expectMostRecentItem()
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe recentlyUpdatedPlaceList
                    cancelAndIgnoreRemainingEvents()
                }
                flowOf(restored.placePagingData.first()).asSnapshot() shouldBe recentlyUpdatedPlaceList
            }
        }

        test("TC-d7e40664-b6aa-4505-8785-42808d9ec08f 목록 모드에서 처음 조회에 실패하면 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(placePagingFlow = flowOf(Result.failure(IllegalStateException())))

                flowOf(viewModel.placePagingData.first()).asSnapshot().shouldBeEmpty()
            }
        }

        test("TC-d7e40664-b6aa-4505-8785-42808d9ec08f 목록 모드에서 추가 조회에 실패해도 이미 표시된 장소를 유지한다") {
            runTest(mainDispatcher) {
                val placeList = placeList(PLACE_COUNT)
                val viewModel = viewModel(placePagingFlow = appendFailingPagingData(firstPage = placeList).map { pagingData -> Result.success(pagingData) })

                val itemList =
                    flowOf(viewModel.placePagingData.first()).asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }) {
                        appendScrollWhile { true }
                    }

                itemList shouldBe placeList
            }
        }

        test("TC-d7e40664-b6aa-4505-8785-42808d9ec08f 목록 모드에서 다시 조회에 실패하면 이전 장소를 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        placePagingFlow =
                            flowOf(
                                Result.success(PagingData.from(placeList(PLACE_COUNT))),
                                Result.failure(IllegalStateException()),
                            ),
                    )

                viewModel.placePagingData.test {
                    advanceUntilIdle()

                    flowOf(expectMostRecentItem()).asSnapshot().shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private companion object {
        private const val PLACE_COUNT = 3

        private fun place(): Place =
            Place(
                id = Uuid.random(),
                detail = Arb.placeDetail().next(),
                isDeleted = false,
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            )

        private fun placeList(count: Int): List<Place> = List(count) { place() }

        private fun getPlaceListUseCase(placeList: Result<List<Place>> = Result.success(emptyList())): GetPlaceListUseCase {
            val useCase = mockk<GetPlaceListUseCase>()
            every { useCase(parameter = any()) } returns flowOf(placeList)

            return useCase
        }

        private fun pagePlaceUseCase(placePagingFlow: Flow<Result<PagingData<Place>>>): PagePlaceUseCase {
            val useCase = mockk<PagePlaceUseCase>()
            every { useCase(parameter = PagePlaceUseCase.Parameter(query = "", sort = ListSort.TITLE)) } returns placePagingFlow

            return useCase
        }

        private fun viewModel(
            savedStateHandle: SavedStateHandle = SavedStateHandle(),
            getPlaceListUseCase: GetPlaceListUseCase = getPlaceListUseCase(),
            placePagingFlow: Flow<Result<PagingData<Place>>> = emptyFlow(),
            pagePlaceUseCase: PagePlaceUseCase = pagePlaceUseCase(placePagingFlow),
            deletePlaceUseCase: DeletePlaceUseCase = mockk(),
            restorePlaceUseCase: RestorePlaceUseCase = mockk(),
        ): PlaceHomePlaceListViewModel =
            PlaceHomePlaceListViewModel(
                savedStateHandle = savedStateHandle,
                getPlaceListUseCase = getPlaceListUseCase,
                pagePlaceUseCase = pagePlaceUseCase,
                deletePlaceUseCase = deletePlaceUseCase,
                restorePlaceUseCase = restorePlaceUseCase,
            )

        private fun PlaceHomePlaceListViewModel.placeListFlow(): Flow<List<Place>> =
            placeListUiState
                .map { uiState -> uiState.placeList }
                .distinctUntilChanged()
    }
}
