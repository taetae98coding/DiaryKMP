@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import io.github.taetae98coding.diary.compose.tag.list.TagListEffect
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.tag.usecase.DeleteTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.FinishTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.GetTopLevelTagFilterUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageFilteredTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.RestartTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.RestoreTagUseCase
import io.github.taetae98coding.diary.feature.core.list.ListItemActions
import io.github.taetae98coding.diary.feature.core.list.ListSortState
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@AssistedInject
internal class TagHomeViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    getTopLevelTagFilterUseCase: GetTopLevelTagFilterUseCase,
    pageFilteredTagUseCase: PageFilteredTagUseCase,
    finishTagUseCase: FinishTagUseCase,
    restartTagUseCase: RestartTagUseCase,
    deleteTagUseCase: DeleteTagUseCase,
    restoreTagUseCase: RestoreTagUseCase,
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(TagHomeViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): TagHomeViewModel = create(savedStateHandle = extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): TagHomeViewModel
    }

    private val tagActions =
        ListItemActions(
            finishUseCase = finishTagUseCase,
            restartUseCase = restartTagUseCase,
            deleteUseCase = deleteTagUseCase,
            restoreUseCase = restoreTagUseCase,
            finishedEffect = TagListEffect::Finished,
            deletedEffect = TagListEffect::Deleted,
        )

    val effect: Flow<TagListEffect> = tagActions.effect

    val filterUiState: StateFlow<TagHomeScaffoldFilterUiState> =
        getTopLevelTagFilterUseCase()
            .map { result -> TagHomeScaffoldFilterUiState(isLoaded = true, isApplied = result.getOrDefault(false)) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = TagHomeScaffoldFilterUiState(),
            )

    private val sortState = ListSortState(savedStateHandle = savedStateHandle, initialSort = ListSort.TITLE)

    val sortUiState: StateFlow<ListSortUiState> =
        sortState.uiState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileUiSubscribed,
            initialValue = sortState.currentUiState,
        )

    val tagPagingData: Flow<PagingData<Tag>> =
        sortState.uiState
            .flatMapLatest { uiState ->
                pageFilteredTagUseCase(parameter = uiState.sort).map { result -> result.getOrElse { PagingData.empty() } }
            }.cachedIn(viewModelScope)

    fun select(sort: ListSort) {
        sortState.select(sort = sort)
    }

    fun finish(id: Uuid) {
        viewModelScope.launch { tagActions.finish(id = id) }
    }

    fun restart(id: Uuid) {
        viewModelScope.launch { tagActions.restart(id = id) }
    }

    fun delete(id: Uuid) {
        viewModelScope.launch { tagActions.delete(id = id) }
    }

    fun restore(id: Uuid) {
        viewModelScope.launch { tagActions.restore(id = id) }
    }
}
