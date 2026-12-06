package io.github.taetae98coding.diary.feature.core.list

import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.core.model.list.ListSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// SavedStateHandle은 iOS·JVM에서 enum을 받지 않으므로 상수 이름으로 저장한다.
public class ListSortState(
    savedStateHandle: SavedStateHandle,
    private val initialSort: ListSort = ListSort.DEFAULT,
    key: String = KEY_SORT,
) {
    private val sortName: MutableStateFlow<String> = savedStateHandle.getMutableStateFlow(key = key, initialValue = initialSort.name)

    public val sort: Flow<ListSort> = sortName.map { name -> name.toListSort() }

    public val uiState: Flow<ListSortUiState> = sort.map { value -> ListSortUiState(sort = value) }

    public val currentUiState: ListSortUiState
        get() = ListSortUiState(sort = sortName.value.toListSort())

    public fun select(sort: ListSort) {
        sortName.value = sort.name
    }

    private fun String.toListSort(): ListSort = ListSort.entries.firstOrNull { sort -> sort.name == this } ?: initialSort

    private companion object {
        const val KEY_SORT = "listSort"
    }
}
