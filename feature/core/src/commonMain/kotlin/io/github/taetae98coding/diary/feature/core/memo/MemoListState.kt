@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.core.memo

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.memo.list.toMemoListItem
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.feature.core.list.ListSortState
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

public class MemoListState(
    savedStateHandle: SavedStateHandle,
    pageMemo: (sort: ListSort) -> Flow<Result<PagingData<Memo>>>,
) {
    private val sortState = ListSortState(savedStateHandle = savedStateHandle)

    public val sortUiState: Flow<ListSortUiState> = sortState.uiState

    public val currentSortUiState: ListSortUiState
        get() = sortState.currentUiState

    public val memoPagingData: Flow<PagingData<MemoListItem>> =
        sortState.sort.flatMapLatest { sort ->
            pageMemo(sort)
                .map { result -> result.getOrElse { PagingData.empty() } }
                .map { pagingData -> pagingData.toMemoListItem(sort = sort) }
        }

    public fun select(sort: ListSort) {
        sortState.select(sort = sort)
    }
}
