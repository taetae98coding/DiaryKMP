@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.core.tag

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
import io.github.taetae98coding.diary.compose.tag.entity.EntityTagInputUiState
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlin.uuid.Uuid

@AssistedInject
public class EntityAddTagViewModel(
    @Assisted initialTagId: Uuid?,
    @Assisted savedStateHandle: SavedStateHandle,
    pageTagUseCase: PageTagUseCase,
    getSelectedTagUseCase: GetSelectedTagUseCase,
) : ViewModel(),
    EntityTagInputController {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    public fun interface Factory : ManualViewModelAssistedFactory {
        public fun create(
            initialTagId: Uuid?,
            savedStateHandle: SavedStateHandle,
        ): EntityAddTagViewModel
    }

    private val pagingState = TagPickerPagingState(pageTag = { query -> pageTagUseCase(parameter = query) })

    public val tagPagingData: Flow<PagingData<Tag>> = pagingState.tagPagingData.cachedIn(viewModelScope)
    public val selectableTagPagingData: Flow<PagingData<Tag>> = pagingState.selectableTagPagingData.cachedIn(viewModelScope)

    private val tagIdList = savedStateHandle.getMutableStateFlow(key = KEY_TAG_ID_LIST, initialValue = listOfNotNull(initialTagId).map(Uuid::toString))

    public val selectionUiState: StateFlow<EntityAddTagSelectionUiState> =
        tagIdList
            .map { value -> value.toSelectionUiState() }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = tagIdList.value.toSelectionUiState(),
            )

    public val uiState: StateFlow<EntityTagInputUiState> =
        combine(
            selectionUiState
                .flatMapLatest { value -> getSelectedTagUseCase(parameter = value.tagIdSet) }
                .map { result -> result.getOrNull().orEmpty() },
            pagingState.appliedQuery,
        ) { tagList, appliedQuery -> EntityTagInputUiState(tagList = tagList, appliedQuery = appliedQuery) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = EntityTagInputUiState(),
            )

    override fun updateQuery(query: String) {
        pagingState.updateQuery(query = query)
    }

    override fun add(tagId: Uuid) {
        updateTagIdSet { tagIdSet -> tagIdSet + tagId }
    }

    override fun remove(tagId: Uuid) {
        updateTagIdSet { tagIdSet -> tagIdSet - tagId }
    }

    private fun updateTagIdSet(transform: (Set<Uuid>) -> Set<Uuid>) {
        tagIdList.update { value -> transform(value.map(Uuid::parse).toSet()).map(Uuid::toString) }
    }

    private companion object {
        const val KEY_TAG_ID_LIST = "tagIdList"
    }
}

private fun List<String>.toSelectionUiState(): EntityAddTagSelectionUiState = EntityAddTagSelectionUiState(tagIdSet = map(Uuid::parse).toSet())
