@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.search.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.dday.DDay
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.domain.search.usecase.SearchDDayUseCase
import io.github.taetae98coding.diary.domain.search.usecase.SearchMemoUseCase
import io.github.taetae98coding.diary.domain.search.usecase.SearchPlaceUseCase
import io.github.taetae98coding.diary.domain.search.usecase.SearchTagUseCase
import io.github.taetae98coding.diary.domain.search.usecase.SearchWebUseCase
import io.github.taetae98coding.diary.feature.search.ui.home.dday.SearchHomeDDayViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.memo.SearchHomeMemoViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.place.SearchHomePlaceViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.tag.SearchHomeTagViewModel
import io.github.taetae98coding.diary.feature.search.ui.home.web.SearchHomeWebViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class SearchHomeSortTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-325ef5d6-2f21-4e58-a256-bd4934f74028 한 유형에서 고른 정렬은 다른 유형의 결과 순서를 바꾸지 않는다") {
            runTest(mainDispatcher) {
                val searchMemoUseCase = searchMemoUseCase(successPagingDataFlowOf(emptyList<Memo>()))
                val searchTagUseCase = searchTagUseCase(successPagingDataFlowOf(emptyList<Tag>()))
                val memoViewModel =
                    SearchHomeMemoViewModel(
                        savedStateHandle = SavedStateHandle(),
                        searchMemoUseCase = searchMemoUseCase,
                        finishMemoUseCase = mockk(),
                        restartMemoUseCase = mockk(),
                        deleteMemoUseCase = mockk(),
                        restoreMemoUseCase = mockk(),
                    )
                val tagViewModel =
                    SearchHomeTagViewModel(
                        savedStateHandle = SavedStateHandle(),
                        searchTagUseCase = searchTagUseCase,
                        finishTagUseCase = mockk(),
                        restartTagUseCase = mockk(),
                        deleteTagUseCase = mockk(),
                        restoreTagUseCase = mockk(),
                    )

                memoViewModel.pagingData.test {
                    tagViewModel.pagingData.test {
                        memoViewModel.select(sort = ListSort.RECENTLY_UPDATED)
                        advanceUntilIdle()
                        cancelAndIgnoreRemainingEvents()
                    }
                    cancelAndIgnoreRemainingEvents()
                }

                currentUiState(memoViewModel.uiState).sort shouldBe ListSort.RECENTLY_UPDATED
                currentUiState(tagViewModel.uiState).sort shouldBe ListSort.TITLE
                verify(exactly = 1) { searchMemoUseCase(parameter = SearchMemoUseCase.Parameter(query = "", sort = ListSort.RECENTLY_UPDATED)) }
                verify(exactly = 0) { searchTagUseCase(parameter = SearchTagUseCase.Parameter(query = "", sort = ListSort.RECENTLY_UPDATED)) }
            }
        }

        test("TC-325ef5d6-2f21-4e58-a256-bd4934f74028 디데이에서 고른 정렬은 메모 결과 순서를 바꾸지 않는다") {
            runTest(mainDispatcher) {
                val searchDDayUseCase = searchDDayUseCase(successPagingDataFlowOf(emptyList<DDay>()))
                val searchMemoUseCase = searchMemoUseCase(successPagingDataFlowOf(emptyList<Memo>()))
                val ddayViewModel =
                    SearchHomeDDayViewModel(
                        savedStateHandle = SavedStateHandle(),
                        searchDDayUseCase = searchDDayUseCase,
                        deleteDDayUseCase = mockk(),
                        restoreDDayUseCase = mockk(),
                    )
                val memoViewModel = SearchHomeMemoViewModel(savedStateHandle = SavedStateHandle(), searchMemoUseCase, mockk(), mockk(), mockk(), mockk())

                ddayViewModel.pagingData.test {
                    memoViewModel.pagingData.test {
                        ddayViewModel.select(sort = ListSort.RECENTLY_UPDATED)
                        advanceUntilIdle()
                        cancelAndIgnoreRemainingEvents()
                    }
                    cancelAndIgnoreRemainingEvents()
                }

                currentUiState(ddayViewModel.uiState).sort shouldBe ListSort.RECENTLY_UPDATED
                currentUiState(memoViewModel.uiState).sort shouldBe ListSort.TITLE
                verify(exactly = 1) { searchDDayUseCase(parameter = SearchDDayUseCase.Parameter(query = "", sort = ListSort.RECENTLY_UPDATED)) }
                verify(exactly = 0) { searchMemoUseCase(parameter = SearchMemoUseCase.Parameter(query = "", sort = ListSort.RECENTLY_UPDATED)) }
            }
        }

        test("TC-00c63399-518d-4371-92df-785cfb4c8183 질의를 바꿔도 그 유형에서 고른 정렬이 유지된다") {
            runTest(mainDispatcher) {
                val searchMemoUseCase = searchMemoUseCase(successPagingDataFlowOf(emptyList<Memo>()))
                val viewModel =
                    SearchHomeMemoViewModel(
                        savedStateHandle = SavedStateHandle(),
                        searchMemoUseCase = searchMemoUseCase,
                        finishMemoUseCase = mockk(),
                        restartMemoUseCase = mockk(),
                        deleteMemoUseCase = mockk(),
                        restoreMemoUseCase = mockk(),
                    )

                viewModel.pagingData.test {
                    viewModel.select(sort = ListSort.RECENTLY_UPDATED)
                    advanceUntilIdle()

                    viewModel.updateQuery(QUERY)
                    advanceUntilIdle()

                    viewModel.updateQuery(OTHER_QUERY)
                    advanceUntilIdle()
                    cancelAndIgnoreRemainingEvents()
                }

                currentUiState(viewModel.uiState).sort shouldBe ListSort.RECENTLY_UPDATED
                verify(exactly = 1) { searchMemoUseCase(parameter = SearchMemoUseCase.Parameter(query = QUERY, sort = ListSort.RECENTLY_UPDATED)) }
                verify(exactly = 1) { searchMemoUseCase(parameter = SearchMemoUseCase.Parameter(query = OTHER_QUERY, sort = ListSort.RECENTLY_UPDATED)) }
                verify(exactly = 0) { searchMemoUseCase(parameter = SearchMemoUseCase.Parameter(query = OTHER_QUERY, sort = ListSort.TITLE)) }
            }
        }

        test("TC-e735aeb6-7d91-4a34-b8e7-4c837f2eeb93 메모리 정리 뒤 새로 만든 유형 결과는 고른 정렬을 복원해 복원한 질의를 조회한다") {
            runTest(mainDispatcher) {
                val searchMemoUseCase = searchMemoUseCase(successPagingDataFlowOf(emptyList<Memo>()))
                val searchTagUseCase = searchTagUseCase(successPagingDataFlowOf(emptyList<Tag>()))
                val searchPlaceUseCase = searchPlaceUseCase(successPagingDataFlowOf(emptyList<Place>()))
                val searchWebUseCase = searchWebUseCase(successPagingDataFlowOf(emptyList<Web>()))
                val searchDDayUseCase = searchDDayUseCase(successPagingDataFlowOf(emptyList<DDay>()))
                val targetFactoryList: List<(SavedStateHandle) -> SortTarget> =
                    listOf(
                        { savedStateHandle ->
                            SearchHomeMemoViewModel(savedStateHandle = savedStateHandle, searchMemoUseCase, mockk(), mockk(), mockk(), mockk()).let { viewModel ->
                                SortTarget(viewModel.uiState, viewModel::select, viewModel::updateQuery, viewModel.pagingData)
                            }
                        },
                        { savedStateHandle ->
                            SearchHomeTagViewModel(savedStateHandle = savedStateHandle, searchTagUseCase, mockk(), mockk(), mockk(), mockk()).let { viewModel ->
                                SortTarget(viewModel.uiState, viewModel::select, viewModel::updateQuery, viewModel.pagingData)
                            }
                        },
                        { savedStateHandle ->
                            SearchHomePlaceViewModel(savedStateHandle = savedStateHandle, searchPlaceUseCase, mockk(), mockk()).let { viewModel ->
                                SortTarget(viewModel.uiState, viewModel::select, viewModel::updateQuery, viewModel.pagingData)
                            }
                        },
                        { savedStateHandle ->
                            SearchHomeWebViewModel(savedStateHandle = savedStateHandle, searchWebUseCase, mockk(), mockk()).let { viewModel ->
                                SortTarget(viewModel.uiState, viewModel::select, viewModel::updateQuery, viewModel.pagingData)
                            }
                        },
                        { savedStateHandle ->
                            SearchHomeDDayViewModel(savedStateHandle = savedStateHandle, searchDDayUseCase, mockk(), mockk()).let { viewModel ->
                                SortTarget(viewModel.uiState, viewModel::select, viewModel::updateQuery, viewModel.pagingData)
                            }
                        },
                    )

                targetFactoryList.forEach { createTarget ->
                    val savedStateHandle = SavedStateHandle()
                    val beforeRestore = createTarget(savedStateHandle)
                    beforeRestore.updateQuery(QUERY)
                    beforeRestore.pagingData.test {
                        advanceUntilIdle()
                        beforeRestore.select(ListSort.RECENTLY_UPDATED)
                        advanceUntilIdle()
                        cancelAndIgnoreRemainingEvents()
                    }
                    currentUiState(beforeRestore.uiState).sort shouldBe ListSort.RECENTLY_UPDATED

                    // 시스템이 앱을 정리하면 SavedStateHandle도 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
                    val restored = createTarget(SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }))
                    restored.updateQuery(QUERY)
                    restored.pagingData.test {
                        advanceUntilIdle()
                        cancelAndIgnoreRemainingEvents()
                    }

                    currentUiState(restored.uiState).sort shouldBe ListSort.RECENTLY_UPDATED
                }

                verify(exactly = 1) { searchMemoUseCase(parameter = SearchMemoUseCase.Parameter(query = QUERY, sort = ListSort.TITLE)) }
                verify(exactly = 2) { searchMemoUseCase(parameter = SearchMemoUseCase.Parameter(query = QUERY, sort = ListSort.RECENTLY_UPDATED)) }
                verify(exactly = 1) { searchTagUseCase(parameter = SearchTagUseCase.Parameter(query = QUERY, sort = ListSort.TITLE)) }
                verify(exactly = 2) { searchTagUseCase(parameter = SearchTagUseCase.Parameter(query = QUERY, sort = ListSort.RECENTLY_UPDATED)) }
                verify(exactly = 1) { searchPlaceUseCase(parameter = SearchPlaceUseCase.Parameter(query = QUERY, sort = ListSort.TITLE)) }
                verify(exactly = 2) { searchPlaceUseCase(parameter = SearchPlaceUseCase.Parameter(query = QUERY, sort = ListSort.RECENTLY_UPDATED)) }
                verify(exactly = 1) { searchWebUseCase(parameter = SearchWebUseCase.Parameter(query = QUERY, sort = ListSort.TITLE)) }
                verify(exactly = 2) { searchWebUseCase(parameter = SearchWebUseCase.Parameter(query = QUERY, sort = ListSort.RECENTLY_UPDATED)) }
                verify(exactly = 1) { searchDDayUseCase(parameter = SearchDDayUseCase.Parameter(query = QUERY, sort = ListSort.TITLE)) }
                verify(exactly = 2) { searchDDayUseCase(parameter = SearchDDayUseCase.Parameter(query = QUERY, sort = ListSort.RECENTLY_UPDATED)) }
            }
        }
    }

    private class SortTarget(
        val uiState: StateFlow<SearchHomeResultUiState>,
        val select: (ListSort) -> Unit,
        val updateQuery: (String) -> Unit,
        val pagingData: Flow<PagingData<*>>,
    )

    private companion object {
        fun searchMemoUseCase(flow: Flow<Result<PagingData<Memo>>>): SearchMemoUseCase =
            mockk<SearchMemoUseCase>().apply {
                every { this@apply(any()) } returns flow
            }

        fun searchTagUseCase(flow: Flow<Result<PagingData<Tag>>>): SearchTagUseCase =
            mockk<SearchTagUseCase>().apply {
                every { this@apply(any()) } returns flow
            }

        fun searchPlaceUseCase(flow: Flow<Result<PagingData<Place>>>): SearchPlaceUseCase =
            mockk<SearchPlaceUseCase>().apply {
                every { this@apply(any()) } returns flow
            }

        fun searchDDayUseCase(flow: Flow<Result<PagingData<DDay>>>): SearchDDayUseCase =
            mockk<SearchDDayUseCase>().apply {
                every { this@apply(any()) } returns flow
            }

        fun searchWebUseCase(flow: Flow<Result<PagingData<Web>>>): SearchWebUseCase =
            mockk<SearchWebUseCase>().apply {
                every { this@apply(any()) } returns flow
            }
    }
}
