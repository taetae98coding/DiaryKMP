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
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableWebUseCase
import io.github.taetae98coding.diary.domain.web.usecase.GetSelectedWebUseCase
import io.github.taetae98coding.diary.feature.memo.ui.picker.MemoSelectablePaging
import io.github.taetae98coding.diary.feature.memo.ui.web.MemoWebInputController
import io.github.taetae98coding.diary.feature.memo.ui.web.MemoWebInputUiState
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
internal class MemoAddWebViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    @Assisted initialWebId: Uuid?,
    pageMemoSelectableWebUseCase: PageMemoSelectableWebUseCase,
    getSelectedWebUseCase: GetSelectedWebUseCase,
) : ViewModel(),
    MemoWebInputController {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(
            savedStateHandle: SavedStateHandle,
            initialWebId: Uuid?,
        ): MemoAddWebViewModel
    }

    private val selectedWebIdSet = MemoAddSelectedIdSet(savedStateHandle = savedStateHandle, key = KEY_WEB_ID_LIST, initialId = initialWebId)

    private val selectablePaging =
        MemoSelectablePaging { query -> pageMemoSelectableWebUseCase(parameter = query) }

    val uiState: StateFlow<MemoWebInputUiState> =
        selectedWebIdSet.flow
            .flatMapLatest { value -> getSelectedWebUseCase(parameter = value) }
            .map { result -> MemoWebInputUiState(selectedWebList = result.getOrNull().orEmpty()) }
            .combine(selectablePaging.appliedQuery) { uiState, appliedQuery -> uiState.copy(appliedQuery = appliedQuery) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = MemoWebInputUiState(),
            )

    val webPagingData: Flow<PagingData<Web>> = selectablePaging.pagingData.cachedIn(viewModelScope)

    val selectableWebPagingData: Flow<PagingData<Web>> = selectablePaging.selectablePagingData.cachedIn(viewModelScope)

    fun currentSelection(): MemoAddWebSelectionUiState = MemoAddWebSelectionUiState(webIdSet = selectedWebIdSet.value)

    override fun updateQuery(query: String) {
        selectablePaging.updateQuery(query)
    }

    override fun selectWeb(webId: Uuid) {
        selectedWebIdSet.add(id = webId)
    }

    override fun unselectWeb(webId: Uuid) {
        selectedWebIdSet.remove(id = webId)
    }

    private companion object {
        const val KEY_WEB_ID_LIST = "memoAdd.webIdList"
    }
}
