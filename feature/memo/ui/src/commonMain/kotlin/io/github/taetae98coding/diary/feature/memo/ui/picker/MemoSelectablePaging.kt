@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.picker

import androidx.paging.PagingData
import io.github.taetae98coding.diary.feature.core.paging.refreshFailedPagingData
import io.github.taetae98coding.diary.library.coroutines.flow.debounceSearchQuery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

internal class MemoSelectablePaging<T : Any>(
    page: (query: String) -> Flow<Result<PagingData<T>>>,
) {
    private val query = MutableStateFlow("")

    val appliedQuery: Flow<String> = query.debounceSearchQuery()

    val pagingData: Flow<PagingData<T>> =
        appliedQuery
            .flatMapLatest { value -> page(value) }
            .map { result -> result.getOrElse { PagingData.empty() } }

    val selectablePagingData: Flow<PagingData<T>> =
        page("").map { result -> result.getOrElse { throwable -> refreshFailedPagingData(throwable) } }

    fun updateQuery(query: String) {
        this.query.value = query
    }
}
