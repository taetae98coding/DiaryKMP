@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.calendar.ui.home.weather

import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.weather.CalendarWeatherReport
import io.github.taetae98coding.diary.core.model.weather.CalendarWeatherTemperature
import io.github.taetae98coding.diary.core.testing.weather.calendarWeather
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.weather.usecase.FetchCurrentWeatherUseCase
import io.github.taetae98coding.diary.domain.weather.usecase.GetCurrentCalendarWeatherUseCase
import io.github.taetae98coding.diary.domain.weather.usecase.RefreshCurrentWeatherUseCase
import io.github.taetae98coding.diary.library.fixture.kotlinxLocalDate
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.numericDouble
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class CalendarHomeWeatherViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("저장된 날씨를 읽기 전에는 읽지 않은 상태로, 읽은 뒤에는 읽은 상태로 알린다") {
            runTest(mainDispatcher) {
                val viewModel = weatherViewModel()

                viewModel.uiState.test {
                    awaitItem().isWeatherLoaded shouldBe false
                    awaitItem().isWeatherLoaded shouldBe true
                }
            }
        }

        test("TC-b42c8d89-6747-4104-a560-b1d2ea5f6a8f 동기화를 시작하면 현재 위치의 날씨 동기화를 한 번 요청한다") {
            runTest(mainDispatcher) {
                val useCase = successfulFetchCurrentWeatherUseCase()
                val viewModel = weatherViewModel(fetchCurrentWeatherUseCase = useCase)

                viewModel.fetch()
                advanceUntilIdle()

                coVerify(exactly = 1) { useCase() }
            }
        }

        test("TC-69660e5e-fee8-4287-935a-ba292b18c4f6 날씨 동기화가 진행 중이면 새 동기화를 시작하지 않는다") {
            runTest(mainDispatcher) {
                val completion = CompletableDeferred<Result<Unit>>()
                val useCase = mockk<FetchCurrentWeatherUseCase>()
                coEvery { useCase() } coAnswers { completion.await() }
                val viewModel = weatherViewModel(fetchCurrentWeatherUseCase = useCase)
                backgroundScope.launch { viewModel.uiState.collect {} }

                viewModel.fetch()
                runCurrent()
                viewModel.fetch()
                runCurrent()

                viewModel.uiState.value.isLoading shouldBe true
                coVerify(exactly = 1) { useCase() }

                completion.complete(Result.success(Unit))
                advanceUntilIdle()

                coVerify(exactly = 1) { useCase() }
            }
        }

        test("TC-791d3475-68f2-4124-ba31-1ac6ff05de62 위치 권한 허용 계기는 간격과 무관한 동기화를 요청한다") {
            runTest(mainDispatcher) {
                val fetchCurrentWeatherUseCase = successfulFetchCurrentWeatherUseCase()
                val useCase = successfulRefreshCurrentWeatherUseCase()
                val viewModel =
                    weatherViewModel(
                        fetchCurrentWeatherUseCase = fetchCurrentWeatherUseCase,
                        refreshCurrentWeatherUseCase = useCase,
                    )

                viewModel.refreshOnLocationPermissionGranted()
                advanceUntilIdle()

                coVerify(exactly = 1) { useCase() }
                coVerify(exactly = 0) { fetchCurrentWeatherUseCase() }
            }
        }

        test("TC-a8603e91-fddb-42e4-bc82-3b2aee66db3e 동기화가 진행 중에 위치 권한을 허용하면 진행 중이던 동기화를 멈추고 다시 동기화한다") {
            runTest(mainDispatcher) {
                var isFetchCancelled = false
                val fetchCurrentWeatherUseCase = mockk<FetchCurrentWeatherUseCase>()
                coEvery { fetchCurrentWeatherUseCase() } coAnswers {
                    try {
                        awaitCancellation()
                    } finally {
                        isFetchCancelled = true
                    }
                }
                val useCase = successfulRefreshCurrentWeatherUseCase()
                val viewModel =
                    weatherViewModel(
                        fetchCurrentWeatherUseCase = fetchCurrentWeatherUseCase,
                        refreshCurrentWeatherUseCase = useCase,
                    )

                viewModel.fetch()
                advanceUntilIdle()
                viewModel.refreshOnLocationPermissionGranted()
                advanceUntilIdle()

                isFetchCancelled shouldBe true
                coVerify(exactly = 1) { useCase() }
                coVerify(exactly = 1) { fetchCurrentWeatherUseCase() }
                backgroundScope.launch { viewModel.uiState.collect {} }
                runCurrent()
                viewModel.uiState.value.isLoading shouldBe false
            }
        }

        test("TC-9cdd82dd-35eb-4ac9-92a9-d63369e3f466 새로 허용해 다시 받는 동기화가 진행 중이면 다시 허용해도 이어 간다") {
            runTest(mainDispatcher) {
                var isRefreshCancelled = false
                val refreshCompletion = CompletableDeferred<Result<Unit>>()
                val useCase = mockk<RefreshCurrentWeatherUseCase>()
                coEvery { useCase() } coAnswers {
                    try {
                        refreshCompletion.await()
                    } catch (exception: CancellationException) {
                        isRefreshCancelled = true
                        throw exception
                    }
                }
                val viewModel = weatherViewModel(refreshCurrentWeatherUseCase = useCase)

                viewModel.refreshOnLocationPermissionGranted()
                advanceUntilIdle()
                viewModel.refreshOnLocationPermissionGranted()
                advanceUntilIdle()

                isRefreshCancelled shouldBe false
                coVerify(exactly = 1) { useCase() }

                refreshCompletion.complete(Result.success(Unit))
                advanceUntilIdle()
                viewModel.refreshOnLocationPermissionGranted()
                advanceUntilIdle()

                coVerify(exactly = 2) { useCase() }
            }
        }

        test("TC-254dd50d-aa6f-4461-9e67-9f4882d82f0d 멈추고 다시 받는 동안 이미 표시하던 날씨를 계속 표시한다") {
            runTest(mainDispatcher) {
                val calendarWeather = Arb.calendarWeather(date = Arb.kotlinxLocalDate().next(), temperature = CalendarWeatherTemperature.Current(value = Arb.numericDouble().next()), descriptionList = emptyList()).next()
                val fetchCurrentWeatherUseCase = mockk<FetchCurrentWeatherUseCase>()
                coEvery { fetchCurrentWeatherUseCase() } coAnswers { awaitCancellation() }
                val refreshCompletion = CompletableDeferred<Result<Unit>>()
                val refreshCurrentWeatherUseCase = mockk<RefreshCurrentWeatherUseCase>()
                coEvery { refreshCurrentWeatherUseCase() } coAnswers { refreshCompletion.await() }
                val viewModel =
                    weatherViewModel(
                        fetchCurrentWeatherUseCase = fetchCurrentWeatherUseCase,
                        refreshCurrentWeatherUseCase = refreshCurrentWeatherUseCase,
                        getCurrentCalendarWeatherUseCase =
                            getCurrentCalendarWeatherUseCase(Result.success(CalendarWeatherReport(weatherList = listOf(calendarWeather)))),
                    )
                backgroundScope.launch { viewModel.uiState.collect {} }
                viewModel.fetch()
                advanceUntilIdle()

                viewModel.refreshOnLocationPermissionGranted()
                advanceUntilIdle()

                viewModel.uiState.value.weatherReport.weatherList shouldBe listOf(calendarWeather)

                refreshCompletion.complete(Result.success(Unit))
                advanceUntilIdle()
            }
        }

        test("TC-cfac82d4-8af3-4b80-ab6b-ca2c2b56fde5 진행 중인 날씨 동기화가 없을 때 위치 권한을 허용하면 그 동기화가 끝날 때까지 진행 중임을 알린다") {
            runTest(mainDispatcher) {
                val completion = CompletableDeferred<Result<Unit>>()
                val useCase = mockk<RefreshCurrentWeatherUseCase>()
                coEvery { useCase() } coAnswers { completion.await() }
                val viewModel = weatherViewModel(refreshCurrentWeatherUseCase = useCase)

                viewModel.refreshOnLocationPermissionGranted()
                advanceUntilIdle()
                backgroundScope.launch { viewModel.uiState.collect {} }
                runCurrent()
                viewModel.uiState.value.isLoading shouldBe true

                completion.complete(Result.success(Unit))
                advanceUntilIdle()

                viewModel.uiState.value.isLoading shouldBe false
            }
        }

        test("TC-cfac82d4-8af3-4b80-ab6b-ca2c2b56fde5 날씨 동기화 중에 위치 권한을 허용하면 다시 받는 동기화가 끝날 때까지 진행 중임을 알린다") {
            runTest(mainDispatcher) {
                val fetchCurrentWeatherUseCase = mockk<FetchCurrentWeatherUseCase>()
                coEvery { fetchCurrentWeatherUseCase() } coAnswers { awaitCancellation() }
                val refreshCompletion = CompletableDeferred<Result<Unit>>()
                val refreshCurrentWeatherUseCase = mockk<RefreshCurrentWeatherUseCase>()
                coEvery { refreshCurrentWeatherUseCase() } coAnswers { refreshCompletion.await() }
                val viewModel =
                    weatherViewModel(
                        fetchCurrentWeatherUseCase = fetchCurrentWeatherUseCase,
                        refreshCurrentWeatherUseCase = refreshCurrentWeatherUseCase,
                    )

                viewModel.fetch()
                advanceUntilIdle()
                viewModel.refreshOnLocationPermissionGranted()
                advanceUntilIdle()
                coVerify(exactly = 1) { refreshCurrentWeatherUseCase() }
                backgroundScope.launch { viewModel.uiState.collect {} }
                runCurrent()
                viewModel.uiState.value.isLoading shouldBe true

                refreshCompletion.complete(Result.success(Unit))
                advanceUntilIdle()

                viewModel.uiState.value.isLoading shouldBe false
            }
        }

        test("동기화가 실행되는 동안 진행 중임을 알린다") {
            runTest(mainDispatcher) {
                val completion = CompletableDeferred<Result<Unit>>()
                val useCase = mockk<FetchCurrentWeatherUseCase>()
                coEvery { useCase() } coAnswers { completion.await() }
                val viewModel = weatherViewModel(fetchCurrentWeatherUseCase = useCase)
                backgroundScope.launch { viewModel.uiState.collect {} }
                runCurrent()
                viewModel.uiState.value.isLoading shouldBe false

                viewModel.fetch()
                advanceUntilIdle()
                viewModel.uiState.value.isLoading shouldBe true

                completion.complete(Result.success(Unit))
                advanceUntilIdle()

                viewModel.uiState.value.isLoading shouldBe false
            }
        }

        test("동기화가 끝난 뒤 발생한 새 동기화 조건은 처리한다") {
            runTest(mainDispatcher) {
                val useCase = successfulFetchCurrentWeatherUseCase()
                val viewModel = weatherViewModel(fetchCurrentWeatherUseCase = useCase)

                viewModel.fetch()
                advanceUntilIdle()
                viewModel.fetch()
                advanceUntilIdle()

                coVerify(exactly = 2) { useCase() }
            }
        }

        test("동기화가 실패로 끝난 뒤 발생한 새 동기화 조건은 처리한다") {
            runTest(mainDispatcher) {
                val useCase = mockk<FetchCurrentWeatherUseCase>()
                coEvery { useCase() } returns
                    Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel = weatherViewModel(fetchCurrentWeatherUseCase = useCase)

                viewModel.fetch()
                advanceUntilIdle()
                viewModel.fetch()
                advanceUntilIdle()

                coVerify(exactly = 2) { useCase() }
            }
        }

        test("날짜별 날씨가 조회되면 캘린더에 표시할 날씨로 제공한다") {
            runTest(mainDispatcher) {
                val calendarWeather = Arb.calendarWeather(date = Arb.kotlinxLocalDate().next(), temperature = CalendarWeatherTemperature.Current(value = Arb.numericDouble().next()), descriptionList = emptyList()).next()
                val viewModel =
                    weatherViewModel(
                        getCurrentCalendarWeatherUseCase =
                            getCurrentCalendarWeatherUseCase(Result.success(CalendarWeatherReport(weatherList = listOf(calendarWeather)))),
                    )

                viewModel.uiState.test {
                    awaitItem().weatherReport.weatherList shouldBe emptyList()
                    awaitItem().weatherReport.weatherList shouldBe listOf(calendarWeather)
                }
            }
        }

        test("TC-3b7754d1-86a7-48b8-837a-fef0f73c0d18 날짜별 날씨가 없거나 조회에 실패하면 날씨 없이 표시한다") {
            runTest(mainDispatcher) {
                val results =
                    listOf(
                        Result.success(CalendarWeatherReport()),
                        Result.failure(IllegalStateException(Arb.string().next())),
                    )

                results.forEach { result ->
                    val viewModel = weatherViewModel(getCurrentCalendarWeatherUseCase = getCurrentCalendarWeatherUseCase(result))

                    viewModel.uiState.test {
                        awaitItem().weatherReport shouldBe CalendarWeatherReport()
                        advanceUntilIdle()
                        val loadedUiState = awaitItem()
                        loadedUiState.isWeatherLoaded shouldBe true
                        loadedUiState.weatherReport shouldBe CalendarWeatherReport()
                        expectNoEvents()
                    }
                }
            }
        }

        test("지역명이 조회되면 날씨 검색에 사용할 지역명으로 제공한다") {
            runTest(mainDispatcher) {
                val locationName = Arb.nonBlankString().next()
                val viewModel =
                    weatherViewModel(
                        getCurrentCalendarWeatherUseCase =
                            getCurrentCalendarWeatherUseCase(Result.success(CalendarWeatherReport(locationName = locationName))),
                    )

                viewModel.uiState.test {
                    awaitItem().weatherReport.locationName shouldBe ""
                    awaitItem().weatherReport.locationName shouldBe locationName
                }
            }
        }
    }
}

private fun weatherViewModel(
    fetchCurrentWeatherUseCase: FetchCurrentWeatherUseCase = successfulFetchCurrentWeatherUseCase(),
    refreshCurrentWeatherUseCase: RefreshCurrentWeatherUseCase =
        successfulRefreshCurrentWeatherUseCase(),
    getCurrentCalendarWeatherUseCase: GetCurrentCalendarWeatherUseCase =
        getCurrentCalendarWeatherUseCase(Result.success(CalendarWeatherReport())),
): CalendarHomeWeatherViewModel =
    CalendarHomeWeatherViewModel(
        fetchCurrentWeatherUseCase = fetchCurrentWeatherUseCase,
        refreshCurrentWeatherUseCase = refreshCurrentWeatherUseCase,
        getCurrentCalendarWeatherUseCase = getCurrentCalendarWeatherUseCase,
    )

private fun successfulFetchCurrentWeatherUseCase(): FetchCurrentWeatherUseCase =
    mockk<FetchCurrentWeatherUseCase>().also { useCase ->
        coEvery { useCase() } returns Result.success(Unit)
    }

private fun successfulRefreshCurrentWeatherUseCase(): RefreshCurrentWeatherUseCase =
    mockk<RefreshCurrentWeatherUseCase>().also { useCase ->
        coEvery { useCase() } returns Result.success(Unit)
    }

private fun getCurrentCalendarWeatherUseCase(result: Result<CalendarWeatherReport>): GetCurrentCalendarWeatherUseCase =
    mockk<GetCurrentCalendarWeatherUseCase>().also { useCase ->
        every { useCase() } returns flowOf(result)
    }
