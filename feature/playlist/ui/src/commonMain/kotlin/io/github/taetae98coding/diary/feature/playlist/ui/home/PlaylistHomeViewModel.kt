@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.playlist.ui.home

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
import io.github.taetae98coding.diary.compose.music.MusicListEffect
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.playlist.Music
import io.github.taetae98coding.diary.domain.playlist.usecase.DeleteMusicUseCase
import io.github.taetae98coding.diary.domain.playlist.usecase.PageMusicUseCase
import io.github.taetae98coding.diary.domain.playlist.usecase.RestoreMusicUseCase
import io.github.taetae98coding.diary.feature.core.list.ListItemDeleteActions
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
internal class PlaylistHomeViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    pageMusicUseCase: PageMusicUseCase,
    deleteMusicUseCase: DeleteMusicUseCase,
    restoreMusicUseCase: RestoreMusicUseCase,
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(PlaylistHomeViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): PlaylistHomeViewModel = create(savedStateHandle = extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): PlaylistHomeViewModel
    }

    private val sortState = ListSortState(savedStateHandle = savedStateHandle, initialSort = ListSort.TITLE)

    val sortUiState: StateFlow<ListSortUiState> =
        sortState.uiState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileUiSubscribed,
            initialValue = sortState.currentUiState,
        )

    val musicPagingData: Flow<PagingData<Music>> =
        sortState.uiState
            .flatMapLatest { uiState -> pageMusicUseCase(parameter = uiState.sort) }
            .map { result -> result.getOrElse { PagingData.empty() } }
            .cachedIn(viewModelScope)

    private val musicActions =
        ListItemDeleteActions<MusicListEffect>(
            deleteUseCase = deleteMusicUseCase,
            restoreUseCase = restoreMusicUseCase,
            deletedEffect = MusicListEffect::Deleted,
        )

    val effect: Flow<MusicListEffect> = musicActions.effect

    fun select(sort: ListSort) {
        sortState.select(sort = sort)
    }

    fun delete(id: Uuid) {
        viewModelScope.launch { musicActions.delete(id = id) }
    }

    fun restore(id: Uuid) {
        viewModelScope.launch { musicActions.restore(id = id) }
    }
}
