package io.github.taetae98coding.diary.feature.search.ui.home.tag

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
import io.github.taetae98coding.diary.domain.search.usecase.SearchTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.DeleteTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.FinishTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.RestartTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.RestoreTagUseCase
import io.github.taetae98coding.diary.feature.search.ui.home.SearchHomeResultState
import io.github.taetae98coding.diary.feature.search.ui.home.SearchHomeResultUiState
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@AssistedInject
internal class SearchHomeTagViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    searchTagUseCase: SearchTagUseCase,
    private val finishTagUseCase: FinishTagUseCase,
    private val restartTagUseCase: RestartTagUseCase,
    private val deleteTagUseCase: DeleteTagUseCase,
    private val restoreTagUseCase: RestoreTagUseCase,
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(SearchHomeTagViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): SearchHomeTagViewModel = create(savedStateHandle = extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): SearchHomeTagViewModel
    }

    private val resultState =
        SearchHomeResultState(
            savedStateHandle = savedStateHandle,
            search = { query, sort -> searchTagUseCase(parameter = SearchTagUseCase.Parameter(query = query, sort = sort)) },
        )

    val uiState: StateFlow<SearchHomeResultUiState> =
        resultState.uiState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileUiSubscribed,
            initialValue = resultState.currentUiState,
        )
    val pagingData: Flow<PagingData<Tag>> = resultState.pagingData.cachedIn(viewModelScope)

    private val _effect = Channel<TagListEffect>(Channel.BUFFERED)
    val effect: Flow<TagListEffect> = _effect.receiveAsFlow()

    fun updateQuery(query: String) {
        resultState.updateQuery(query = query)
    }

    fun select(sort: ListSort) {
        resultState.select(sort = sort)
    }

    fun finish(id: Uuid) {
        viewModelScope.launch {
            resultState.runOnce(id = id) {
                finishTagUseCase(parameter = id)
                    .onSuccess { _effect.send(TagListEffect.Finished(id = id)) }
            }
        }
    }

    fun restart(id: Uuid) {
        viewModelScope.launch {
            resultState.runOnce(id = id) {
                restartTagUseCase(parameter = id)
                    .onSuccess { _effect.send(TagListEffect.Restarted(id = id)) }
            }
        }
    }

    fun delete(id: Uuid) {
        viewModelScope.launch {
            resultState.runOnce(id = id) {
                deleteTagUseCase(parameter = id)
                    .onSuccess { _effect.send(TagListEffect.Deleted(id = id)) }
            }
        }
    }

    fun undo(effect: TagListEffect) {
        viewModelScope.launch {
            resultState.runOnce(id = effect.targetId()) {
                when (effect) {
                    is TagListEffect.Finished -> restartTagUseCase(parameter = effect.id)
                    is TagListEffect.Restarted -> finishTagUseCase(parameter = effect.id)
                    is TagListEffect.Deleted -> restoreTagUseCase(parameter = effect.id)
                }
            }
        }
    }

    private fun TagListEffect.targetId(): Uuid =
        when (this) {
            is TagListEffect.Finished -> id
            is TagListEffect.Restarted -> id
            is TagListEffect.Deleted -> id
        }
}
