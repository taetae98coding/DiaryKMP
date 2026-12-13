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
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.domain.contact.usecase.GetSelectedContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableContactUseCase
import io.github.taetae98coding.diary.feature.memo.ui.contact.MemoContactInputController
import io.github.taetae98coding.diary.feature.memo.ui.contact.MemoContactInputUiState
import io.github.taetae98coding.diary.feature.memo.ui.picker.MemoSelectablePaging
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
internal class MemoAddContactViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    @Assisted initialContactId: Uuid?,
    pageMemoSelectableContactUseCase: PageMemoSelectableContactUseCase,
    getSelectedContactUseCase: GetSelectedContactUseCase,
) : ViewModel(),
    MemoContactInputController {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(
            savedStateHandle: SavedStateHandle,
            initialContactId: Uuid?,
        ): MemoAddContactViewModel
    }

    private val selectedContactIdSet = MemoAddSelectedIdSet(savedStateHandle = savedStateHandle, key = KEY_CONTACT_ID_LIST, initialId = initialContactId)

    private val selectablePaging =
        MemoSelectablePaging { query -> pageMemoSelectableContactUseCase(parameter = query) }

    val uiState: StateFlow<MemoContactInputUiState> =
        selectedContactIdSet.flow
            .flatMapLatest { value -> getSelectedContactUseCase(parameter = value) }
            .map { result -> MemoContactInputUiState(selectedContactList = result.getOrNull().orEmpty()) }
            .combine(selectablePaging.appliedQuery) { uiState, appliedQuery -> uiState.copy(appliedQuery = appliedQuery) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = MemoContactInputUiState(),
            )

    val contactPagingData: Flow<PagingData<ContactListItem>> = selectablePaging.pagingData.cachedIn(viewModelScope)

    val selectableContactPagingData: Flow<PagingData<ContactListItem>> = selectablePaging.selectablePagingData.cachedIn(viewModelScope)

    fun currentSelection(): MemoAddContactSelectionUiState = MemoAddContactSelectionUiState(contactIdSet = selectedContactIdSet.value)

    override fun updateQuery(query: String) {
        selectablePaging.updateQuery(query)
    }

    override fun selectContact(contactId: Uuid) {
        selectedContactIdSet.add(id = contactId)
    }

    override fun unselectContact(contactId: Uuid) {
        selectedContactIdSet.remove(id = contactId)
    }

    private companion object {
        const val KEY_CONTACT_ID_LIST = "memoAdd.contactIdList"
    }
}
