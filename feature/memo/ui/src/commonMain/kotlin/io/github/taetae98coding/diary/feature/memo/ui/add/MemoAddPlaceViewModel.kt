@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.add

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
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.domain.place.usecase.GetSelectedPlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.PagePlaceUseCase
import io.github.taetae98coding.diary.feature.memo.ui.picker.MemoSelectablePaging
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlaceInputController
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlaceInputUiState
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.uuid.Uuid

@AssistedInject
internal class MemoAddPlaceViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    @Assisted initialPlaceId: Uuid?,
    pagePlaceUseCase: PagePlaceUseCase,
    getSelectedPlaceUseCase: GetSelectedPlaceUseCase,
) : ViewModel(),
    MemoPlaceInputController {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(
            savedStateHandle: SavedStateHandle,
            initialPlaceId: Uuid?,
        ): MemoAddPlaceViewModel
    }

    private val selectedPlaceIdSet = MemoAddSelectedIdSet(savedStateHandle = savedStateHandle, key = KEY_PLACE_ID_LIST, initialId = initialPlaceId)

    private val selectablePaging =
        MemoSelectablePaging { query -> pagePlaceUseCase(parameter = PagePlaceUseCase.Parameter(query = query, sort = ListSort.DEFAULT)) }

    val uiState: StateFlow<MemoPlaceInputUiState> =
        selectedPlaceIdSet.flow
            .flatMapLatest { value -> getSelectedPlaceUseCase(parameter = value) }
            .map { result ->
                MemoPlaceInputUiState(
                    isSelectedPlaceLoaded = result.isSuccess,
                    selectedPlaceList = result.getOrNull().orEmpty(),
                )
            }.combine(selectablePaging.appliedQuery) { uiState, appliedQuery -> uiState.copy(appliedQuery = appliedQuery) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = MemoPlaceInputUiState(),
            )

    val placePagingData: Flow<PagingData<Place>> = selectablePaging.pagingData.cachedIn(viewModelScope)

    val selectablePlacePagingData: Flow<PagingData<Place>> = selectablePaging.selectablePagingData.cachedIn(viewModelScope)

    fun currentSelection(): MemoAddPlaceSelectionUiState = MemoAddPlaceSelectionUiState(placeIdSet = selectedPlaceIdSet.value)

    override fun updateQuery(query: String) {
        selectablePaging.updateQuery(query)
    }

    override fun selectPlace(placeId: Uuid) {
        selectedPlaceIdSet.add(id = placeId)
    }

    override fun unselectPlace(placeId: Uuid) {
        selectedPlaceIdSet.remove(id = placeId)
    }

    private companion object {
        const val KEY_PLACE_ID_LIST = "memoAdd.placeIdList"
    }
}
