package io.github.taetae98coding.diary.core.data.testing.paging

import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

public suspend fun <T : Any> PagingData<T>.items(): List<T> =
    coroutineScope {
        val presenter =
            object : PagingDataPresenter<T>(mainContext = coroutineContext) {
                override suspend fun presentPagingDataEvent(event: PagingDataEvent<T>) = Unit
            }
        val collection = launch { presenter.collectFrom(this@items) }

        presenter.loadStateFlow
            .filterNotNull()
            .first { loadStates -> loadStates.refresh is LoadState.NotLoading }
        val result = presenter.snapshot().items

        collection.cancelAndJoin()
        result
    }
