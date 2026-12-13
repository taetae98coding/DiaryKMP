package io.github.taetae98coding.diary.feature.core.paging

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData

public fun <T : Any> refreshFailedPagingData(throwable: Throwable): PagingData<T> =
    PagingData.empty(
        sourceLoadStates =
            LoadStates(
                refresh = LoadState.Error(throwable),
                prepend = LoadState.NotLoading(endOfPaginationReached = false),
                append = LoadState.NotLoading(endOfPaginationReached = false),
            ),
    )
