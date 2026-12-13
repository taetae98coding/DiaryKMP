@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.place.ui.search

import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.location.CoordinateBounds
import io.github.taetae98coding.diary.core.model.map.MapProvider
import io.github.taetae98coding.diary.core.model.place.SearchedPlace
import io.github.taetae98coding.diary.core.testing.location.coordinateBounds
import io.github.taetae98coding.diary.core.testing.place.searchedPlace
import io.github.taetae98coding.diary.domain.place.usecase.FetchSearchedPlaceUseCase
import io.github.taetae98coding.diary.library.coroutines.flow.UI_STOP_TIMEOUT_MILLIS
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Duration.Companion.milliseconds

class PlaceSearchViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("검색에 성공하면 받은 장소 목록을 결과로 둔다") {
            runTest(mainDispatcher) {
                val placeList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val request = searchRequest()
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(request.toParameter()) } returns Result.success(placeList)
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = placeList)
                    expectNoEvents()
                }
            }
        }

        test("검색에 실패하면 실패 상태로 둔다") {
            runTest(mainDispatcher) {
                val request = searchRequest()
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(request.toParameter()) } returns
                    Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Failed
                    expectNoEvents()
                }
            }
        }

        test("검색 결과를 비우면 결과 없음 상태로 되돌린다") {
            runTest(mainDispatcher) {
                val placeList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val request = searchRequest()
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(request.toParameter()) } returns Result.success(placeList)
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    advanceUntilIdle()
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = placeList)

                    viewModel.clear()
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Idle
                    expectNoEvents()
                }
            }
        }

        test("TC-46f3162f-a7ec-4469-a5c9-78956fdf7338 다시 검색하는 동안 직전 결과를 그대로 둔다") {
            runTest(mainDispatcher) {
                val firstList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val secondList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val completion = CompletableDeferred<Result<List<SearchedPlace>>>()
                val firstRequest = searchRequest()
                val secondRequest = firstRequest.copy(query = "${firstRequest.query}-2")
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(firstRequest.toParameter()) } returns Result.success(firstList)
                coEvery { fetchSearchedPlaceUseCase(secondRequest.toParameter()) } coAnswers { completion.await() }
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = firstRequest)
                    advanceUntilIdle()
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = firstList)

                    viewModel.search(request = secondRequest)
                    runCurrent()

                    expectNoEvents()

                    completion.complete(Result.success(secondList))
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = secondList)
                }
            }
        }

        test("TC-da70eee7-60c1-4580-b906-70cc963b5d03 앞선 검색의 늦은 결과는 쓰지 않는다") {
            runTest(mainDispatcher) {
                val lateList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val latestList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val lateCompletion = CompletableDeferred<Result<List<SearchedPlace>>>()
                val firstRequest = searchRequest()
                val secondRequest = firstRequest.copy(query = "${firstRequest.query}-2")
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(firstRequest.toParameter()) } coAnswers { lateCompletion.await() }
                coEvery { fetchSearchedPlaceUseCase(secondRequest.toParameter()) } returns Result.success(latestList)
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = firstRequest)
                    runCurrent()
                    viewModel.search(request = secondRequest)
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = latestList)

                    lateCompletion.complete(Result.success(lateList))
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-f0af275c-669c-4614-89d4-fb32041377b3 제공자를 바꾸면 직전 결과를 곧바로 비운다") {
            runTest(mainDispatcher) {
                val naverList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val googleList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val completion = CompletableDeferred<Result<List<SearchedPlace>>>()
                val naverRequest = searchRequest(provider = MapProvider.NAVER)
                val googleRequest = naverRequest.copy(provider = MapProvider.GOOGLE)
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(naverRequest.toParameter()) } returns Result.success(naverList)
                coEvery { fetchSearchedPlaceUseCase(googleRequest.toParameter()) } coAnswers { completion.await() }
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = naverRequest)
                    advanceUntilIdle()
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = naverList)

                    viewModel.search(request = googleRequest)
                    runCurrent()

                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    completion.complete(Result.success(googleList))
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = googleList)
                }
            }
        }

        test("TC-0d43d4c4-6eba-4c62-b4a6-17146c51d853 한 제공자의 검색 실패는 다른 제공자로 바꾼 검색에 영향을 주지 않는다") {
            runTest(mainDispatcher) {
                val googleList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val naverRequest = searchRequest(provider = MapProvider.NAVER)
                val googleRequest = naverRequest.copy(provider = MapProvider.GOOGLE)
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(naverRequest.toParameter()) } returns
                    Result.failure(IllegalStateException(Arb.string().next()))
                coEvery { fetchSearchedPlaceUseCase(googleRequest.toParameter()) } returns Result.success(googleList)
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = naverRequest)
                    advanceUntilIdle()
                    awaitItem() shouldBe PlaceSearchUiState.Failed

                    viewModel.search(request = googleRequest)
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Idle
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = googleList)
                }
            }
        }

        test("같은 제공자로 다시 검색하면 제공자 전환으로 다루지 않는다") {
            runTest(mainDispatcher) {
                val firstList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val completion = CompletableDeferred<Result<List<SearchedPlace>>>()
                val firstRequest = searchRequest(provider = MapProvider.GOOGLE)
                val secondRequest = searchRequest(provider = MapProvider.GOOGLE, bounds = Arb.coordinateBounds().next())
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(firstRequest.toParameter()) } returns Result.success(firstList)
                coEvery { fetchSearchedPlaceUseCase(secondRequest.toParameter()) } coAnswers { completion.await() }
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = firstRequest)
                    advanceUntilIdle()
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = firstList)

                    viewModel.search(request = secondRequest)
                    runCurrent()

                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-3b1b05f4-85d3-44aa-a895-8e5562962d29 검색 중에 검색어를 비우면 늦게 도착한 결과를 쓰지 않는다") {
            runTest(mainDispatcher) {
                val lateList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val lateCompletion = CompletableDeferred<Result<List<SearchedPlace>>>()
                val request = searchRequest()
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(request.toParameter()) } coAnswers { lateCompletion.await() }
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    runCurrent()
                    viewModel.clear()
                    advanceUntilIdle()

                    lateCompletion.complete(Result.success(lateList))
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-1050b9ca-7a54-4dc6-8282-b0083ca2d111 앱이 백그라운드에 갔다가 돌아와도 결과를 유지하고 다시 검색하지 않는다") {
            runTest(mainDispatcher) {
                val placeList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val request = searchRequest()
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(request.toParameter()) } returns Result.success(placeList)
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = placeList)
                }

                // 화면이 백그라운드에 있는 동안 상태 구독이 끊기는 시간보다 오래 머문다.
                advanceTimeBy(BACKGROUND_DURATION)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = placeList)
                    advanceUntilIdle()
                    expectNoEvents()
                }

                coVerify(exactly = 1) { fetchSearchedPlaceUseCase(any()) }
            }
        }

        test("같은 검색을 다시 요청하면 받은 결과를 그대로 두고 다시 검색하지 않는다") {
            runTest(mainDispatcher) {
                val placeList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val request = searchRequest()
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(request.toParameter()) } returns Result.success(placeList)
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    advanceUntilIdle()
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = placeList)

                    viewModel.search(request = request)
                    advanceUntilIdle()
                    expectNoEvents()
                }

                coVerify(exactly = 1) { fetchSearchedPlaceUseCase(any()) }
            }
        }

        test("검색어의 앞뒤 공백만 다른 요청은 같은 검색으로 보고 다시 검색하지 않는다") {
            runTest(mainDispatcher) {
                val request = searchRequest()
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(any()) } returns Result.success(emptyList())
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.search(request = request)
                advanceUntilIdle()
                viewModel.search(request = request.copy(query = " ${request.query} "))
                advanceUntilIdle()

                coVerify(exactly = 1) { fetchSearchedPlaceUseCase(any()) }
            }
        }

        test("요청에 담는 영역만 다르고 다시 검색하는 기준이 같으면 다시 검색하지 않는다") {
            runTest(mainDispatcher) {
                val searchBounds = Arb.coordinateBounds().next()
                val request = searchRequest(provider = MapProvider.GOOGLE, bounds = searchBounds)
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(any()) } returns Result.success(emptyList())
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.search(request = request)
                advanceUntilIdle()
                viewModel.search(request = request.copy(bounds = Arb.coordinateBounds().next()))
                advanceUntilIdle()

                coVerify(exactly = 1) { fetchSearchedPlaceUseCase(any()) }
            }
        }

        test("다시 검색하는 기준 영역이 바뀐 검색을 요청하면 다시 검색한다") {
            runTest(mainDispatcher) {
                val beforePlaceList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val afterPlaceList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val request = searchRequest(provider = MapProvider.GOOGLE, bounds = Arb.coordinateBounds().next())
                val recreatedBounds = Arb.coordinateBounds().next()
                val recreatedRequest = request.copy(bounds = recreatedBounds, searchBounds = recreatedBounds)
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(request.toParameter()) } returns Result.success(beforePlaceList)
                coEvery { fetchSearchedPlaceUseCase(recreatedRequest.toParameter()) } returns Result.success(afterPlaceList)
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    advanceUntilIdle()
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = beforePlaceList)

                    viewModel.search(request = recreatedRequest)
                    advanceUntilIdle()
                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = afterPlaceList)
                }

                coVerify(exactly = 1) { fetchSearchedPlaceUseCase(recreatedRequest.toParameter()) }
            }
        }

        test("같은 조건의 검색이 진행 중이면 다시 요청하지 않고 진행 중인 결과를 쓴다") {
            runTest(mainDispatcher) {
                val placeList = List(SEARCHED_PLACE_COUNT) { Arb.searchedPlace().next() }
                val completion = CompletableDeferred<Result<List<SearchedPlace>>>()
                val request = searchRequest()
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(request.toParameter()) } coAnswers { completion.await() }
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    runCurrent()
                    viewModel.search(request = request.copy())
                    runCurrent()

                    completion.complete(Result.success(placeList))
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = placeList)
                }

                coVerify(exactly = 1) { fetchSearchedPlaceUseCase(any()) }
            }
        }

        test("검색은 입력한 검색어와 제공자와 보이는 영역을 그대로 요청한다") {
            runTest(mainDispatcher) {
                val request = searchRequest(provider = MapProvider.GOOGLE, bounds = Arb.coordinateBounds().next())
                val fetchSearchedPlaceUseCase = mockk<FetchSearchedPlaceUseCase>()
                coEvery { fetchSearchedPlaceUseCase(any()) } returns Result.success(emptyList())
                val viewModel = viewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

                viewModel.uiState.test {
                    awaitItem() shouldBe PlaceSearchUiState.Idle

                    viewModel.search(request = request)
                    advanceUntilIdle()

                    awaitItem() shouldBe PlaceSearchUiState.Content(placeList = emptyList())
                }

                coVerify(exactly = 1) {
                    fetchSearchedPlaceUseCase(
                        FetchSearchedPlaceUseCase.Parameter(
                            query = request.query,
                            provider = request.provider,
                            bounds = request.bounds,
                        ),
                    )
                }
            }
        }
    }

    private companion object {
        private const val SEARCHED_PLACE_COUNT = 3
        private val BACKGROUND_DURATION = (UI_STOP_TIMEOUT_MILLIS * 2).milliseconds

        private fun viewModel(fetchSearchedPlaceUseCase: FetchSearchedPlaceUseCase = mockk()): PlaceSearchViewModel = PlaceSearchViewModel(fetchSearchedPlaceUseCase = fetchSearchedPlaceUseCase)

        private fun searchRequest(
            query: String = "검색어-${Arb.string().next()}",
            provider: MapProvider = MapProvider.NAVER,
            bounds: CoordinateBounds? = null,
        ): PlaceSearchRequest =
            PlaceSearchRequest(
                query = query,
                provider = provider,
                bounds = bounds,
            )
    }
}
