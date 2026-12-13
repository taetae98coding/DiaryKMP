@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.add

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
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.core.paging.refreshFailedPagingData
import io.github.taetae98coding.diary.feature.core.saved.SavedUuidSet
import io.github.taetae98coding.diary.feature.tag.ui.link.TagLinkInputUiState
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import io.github.taetae98coding.diary.library.coroutines.flow.debounceSearchQuery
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
import kotlin.uuid.Uuid

@AssistedInject
internal class TagAddLinkViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    pageTagUseCase: PageTagUseCase,
    getSelectedTagUseCase: GetSelectedTagUseCase,
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(TagAddLinkViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): TagAddLinkViewModel = create(savedStateHandle = extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): TagAddLinkViewModel
    }

    private val linkedTagIdSavedSet = SavedUuidSet(savedStateHandle = savedStateHandle, key = KEY_LINKED_TAG_ID_SET)

    val selectionUiState: StateFlow<TagAddLinkSelectionUiState> =
        linkedTagIdSavedSet.flow
            .map { value -> TagAddLinkSelectionUiState(linkedTagIdSet = value) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = TagAddLinkSelectionUiState(linkedTagIdSet = linkedTagIdSavedSet.value),
            )

    private val query = MutableStateFlow("")

    private val appliedQuery: Flow<String> = query.debounceSearchQuery()

    val tagPagingData: Flow<PagingData<Tag>> =
        appliedQuery
            .flatMapLatest { value -> pageTagUseCase(parameter = value) }
            .map { result -> result.getOrElse { PagingData.empty() } }
            .cachedIn(viewModelScope)

    val selectableTagPagingData: Flow<PagingData<Tag>> =
        flowOf("")
            .flatMapLatest { value -> pageTagUseCase(parameter = value) }
            .map { result -> result.getOrElse { throwable -> refreshFailedPagingData(throwable) } }
            .cachedIn(viewModelScope)

    val uiState: StateFlow<TagLinkInputUiState> =
        linkedTagIdSavedSet.flow
            .flatMapLatest { value -> getSelectedTagUseCase(parameter = value) }
            .map { result -> TagLinkInputUiState(linkedTagList = result.getOrNull().orEmpty()) }
            .combine(appliedQuery) { uiState, appliedQuery -> uiState.copy(appliedQuery = appliedQuery) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = TagLinkInputUiState(),
            )

    fun updateQuery(query: String) {
        this.query.value = query
    }

    fun link(id: Uuid) {
        linkedTagIdSavedSet.update { value -> value + id }
    }

    fun unlink(id: Uuid) {
        linkedTagIdSavedSet.update { value -> value - id }
    }

    private companion object {
        const val KEY_LINKED_TAG_ID_SET = "linkedTagIdSet"
    }
}
