@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.detail.place

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import io.github.taetae98coding.diary.compose.place.PlaceListEffect
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.location.CoordinateBounds
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.model.tag.TagScope
import io.github.taetae98coding.diary.domain.place.usecase.DeletePlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.GetTagPlaceListUseCase
import io.github.taetae98coding.diary.domain.place.usecase.PageTagPlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.RestorePlaceUseCase
import io.github.taetae98coding.diary.feature.core.list.ListItemDeleteActions
import io.github.taetae98coding.diary.feature.core.list.ListSortState
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeUiState
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@AssistedInject
internal class TagDetailPlaceViewModel(
    @Assisted tagId: Uuid,
    @Assisted savedStateHandle: SavedStateHandle,
    getTagPlaceListUseCase: GetTagPlaceListUseCase,
    pageTagPlaceUseCase: PageTagPlaceUseCase,
    deletePlaceUseCase: DeletePlaceUseCase,
    restorePlaceUseCase: RestorePlaceUseCase,
) : ViewModel() {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(
            tagId: Uuid,
            savedStateHandle: SavedStateHandle,
        ): TagDetailPlaceViewModel
    }

    private val visibleBounds = MutableStateFlow<CoordinateBounds?>(null)

    private val sortState = ListSortState(savedStateHandle = savedStateHandle, initialSort = ListSort.TITLE)

    val sortUiState: StateFlow<ListSortUiState> =
        sortState.uiState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileUiSubscribed,
            initialValue = sortState.currentUiState,
        )

    val scopeUiState: StateFlow<TagDetailScopeUiState>
        field = MutableStateFlow(TagDetailScopeUiState())

    val placeListUiState: StateFlow<TagDetailPlaceListUiState> =
        combine(visibleBounds, sortState.uiState, scopeUiState) { bounds, sortUiState, scopeUiState -> Triple(bounds, sortUiState.sort, scopeUiState.scope) }
            .flatMapLatest { (bounds, sortValue, scopeValue) ->
                if (bounds == null) {
                    flowOf(TagDetailPlaceListUiState())
                } else {
                    getTagPlaceListUseCase(
                        parameter = GetTagPlaceListUseCase.Parameter(tagId = tagId, scope = scopeValue, bounds = bounds, sort = sortValue),
                    ).map { result ->
                        TagDetailPlaceListUiState(
                            isLoaded = true,
                            placeList = result.getOrDefault(emptyList()),
                        )
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = TagDetailPlaceListUiState(),
            )

    val placePagingData: Flow<PagingData<Place>> =
        combine(sortState.uiState, scopeUiState) { sortUiState, scopeUiState -> sortUiState.sort to scopeUiState.scope }
            .flatMapLatest { (sortValue, scopeValue) ->
                pageTagPlaceUseCase(parameter = PageTagPlaceUseCase.Parameter(tagId = tagId, scope = scopeValue, sort = sortValue))
                    .map { result -> result.getOrElse { PagingData.empty() } }
            }.cachedIn(viewModelScope)

    private val placeActions =
        ListItemDeleteActions<PlaceListEffect>(
            deleteUseCase = deletePlaceUseCase,
            restoreUseCase = restorePlaceUseCase,
            deletedEffect = PlaceListEffect::Deleted,
        )

    val effect: Flow<PlaceListEffect> = placeActions.effect

    fun updateVisibleBounds(bounds: CoordinateBounds?) {
        visibleBounds.value = bounds
    }

    fun select(sort: ListSort) {
        sortState.select(sort = sort)
    }

    fun select(scope: TagScope) {
        scopeUiState.value = TagDetailScopeUiState(scope = scope)
    }

    fun delete(id: Uuid) {
        viewModelScope.launch { placeActions.delete(id = id) }
    }

    fun restore(id: Uuid) {
        viewModelScope.launch { placeActions.restore(id = id) }
    }
}
