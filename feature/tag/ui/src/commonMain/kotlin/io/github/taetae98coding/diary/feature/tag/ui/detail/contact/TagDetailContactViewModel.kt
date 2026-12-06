@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.detail.contact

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
import io.github.taetae98coding.diary.compose.contact.ContactListEffect
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.tag.TagScope
import io.github.taetae98coding.diary.domain.contact.usecase.DeleteContactUseCase
import io.github.taetae98coding.diary.domain.contact.usecase.PageTagContactUseCase
import io.github.taetae98coding.diary.domain.contact.usecase.RestoreContactUseCase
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@AssistedInject
internal class TagDetailContactViewModel(
    @Assisted tagId: Uuid,
    @Assisted savedStateHandle: SavedStateHandle,
    pageContactUseCase: PageTagContactUseCase,
    deleteContactUseCase: DeleteContactUseCase,
    restoreContactUseCase: RestoreContactUseCase,
) : ViewModel() {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(
            tagId: Uuid,
            savedStateHandle: SavedStateHandle,
        ): TagDetailContactViewModel
    }

    private val sortState = ListSortState(savedStateHandle = savedStateHandle, initialSort = ListSort.NAME)

    val sortUiState: StateFlow<ListSortUiState> =
        sortState.uiState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileUiSubscribed,
            initialValue = sortState.currentUiState,
        )

    val scopeUiState: StateFlow<TagDetailScopeUiState>
        field = MutableStateFlow(TagDetailScopeUiState())

    val contactPagingData: Flow<PagingData<ContactListItem>> =
        combine(sortState.uiState, scopeUiState) { sortUiState, scopeUiState -> sortUiState.sort to scopeUiState.scope }
            .flatMapLatest { (sortValue, scopeValue) ->
                pageContactUseCase(parameter = PageTagContactUseCase.Parameter(tagId = tagId, scope = scopeValue, sort = sortValue))
                    .map { result -> result.getOrElse { PagingData.empty() } }
            }.cachedIn(viewModelScope)

    private val contactActions =
        ListItemDeleteActions<ContactListEffect>(
            deleteUseCase = deleteContactUseCase,
            restoreUseCase = restoreContactUseCase,
            deletedEffect = ContactListEffect::Deleted,
        )

    val effect: Flow<ContactListEffect> = contactActions.effect

    fun select(sort: ListSort) {
        sortState.select(sort = sort)
    }

    fun select(scope: TagScope) {
        scopeUiState.value = TagDetailScopeUiState(scope = scope)
    }

    fun delete(id: Uuid) {
        viewModelScope.launch { contactActions.delete(id = id) }
    }

    fun restore(id: Uuid) {
        viewModelScope.launch { contactActions.restore(id = id) }
    }
}
