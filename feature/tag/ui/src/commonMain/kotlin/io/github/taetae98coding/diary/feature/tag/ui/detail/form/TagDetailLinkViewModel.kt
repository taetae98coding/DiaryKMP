@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.detail.form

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
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.domain.tag.usecase.AddTagLinkUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.GetLinkedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagLinkSelectableTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.RemoveTagLinkUseCase
import io.github.taetae98coding.diary.feature.core.paging.refreshFailedPagingData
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
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@AssistedInject
internal class TagDetailLinkViewModel(
    @Assisted private val id: Uuid,
    pageTagLinkSelectableTagUseCase: PageTagLinkSelectableTagUseCase,
    getLinkedTagUseCase: GetLinkedTagUseCase,
    private val addTagLinkUseCase: AddTagLinkUseCase,
    private val removeTagLinkUseCase: RemoveTagLinkUseCase,
) : ViewModel() {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(id: Uuid): TagDetailLinkViewModel
    }

    private val query = MutableStateFlow("")

    private val appliedQuery: Flow<String> = query.debounceSearchQuery()

    val tagPagingData: Flow<PagingData<Tag>> =
        appliedQuery
            .flatMapLatest { value ->
                pageTagLinkSelectableTagUseCase(parameter = PageTagLinkSelectableTagUseCase.Parameter(fromTagId = id, query = value))
            }.map { result -> result.getOrElse { PagingData.empty() } }
            .cachedIn(viewModelScope)

    val selectableTagPagingData: Flow<PagingData<Tag>> =
        flowOf("")
            .flatMapLatest { value ->
                pageTagLinkSelectableTagUseCase(parameter = PageTagLinkSelectableTagUseCase.Parameter(fromTagId = id, query = value))
            }.map { result -> result.getOrElse { throwable -> refreshFailedPagingData(throwable) } }
            .cachedIn(viewModelScope)

    val uiState: StateFlow<TagLinkInputUiState> =
        getLinkedTagUseCase(parameter = id)
            .map { result -> TagLinkInputUiState(linkedTagList = result.getOrNull().orEmpty()) }
            .combine(appliedQuery) { uiState, appliedQuery -> uiState.copy(appliedQuery = appliedQuery) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = TagLinkInputUiState(),
            )

    private val inProgressLinkSet = mutableSetOf<Uuid>()
    private val inProgressUnlinkSet = mutableSetOf<Uuid>()

    fun updateQuery(query: String) {
        this.query.value = query
    }

    fun link(tagId: Uuid) {
        if (!inProgressLinkSet.add(tagId)) return

        viewModelScope.launch {
            try {
                addTagLinkUseCase(parameter = AddTagLinkUseCase.Parameter(fromTagId = id, toTagId = tagId))
            } finally {
                inProgressLinkSet.remove(tagId)
            }
        }
    }

    fun unlink(tagId: Uuid) {
        if (!inProgressUnlinkSet.add(tagId)) return

        viewModelScope.launch {
            try {
                removeTagLinkUseCase(parameter = RemoveTagLinkUseCase.Parameter(fromTagId = id, toTagId = tagId))
            } finally {
                inProgressUnlinkSet.remove(tagId)
            }
        }
    }
}
