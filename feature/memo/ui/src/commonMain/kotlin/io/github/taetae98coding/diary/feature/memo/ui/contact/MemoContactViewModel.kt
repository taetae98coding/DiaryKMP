@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.contact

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
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RemoveMemoContactUseCase
import io.github.taetae98coding.diary.feature.memo.ui.picker.MemoSelectablePaging
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@AssistedInject
internal class MemoContactViewModel(
    @Assisted private val id: Uuid,
    pageMemoSelectableContactUseCase: PageMemoSelectableContactUseCase,
    getMemoContactUseCase: GetMemoContactUseCase,
    private val addMemoContactUseCase: AddMemoContactUseCase,
    private val removeMemoContactUseCase: RemoveMemoContactUseCase,
) : ViewModel(),
    MemoContactInputController {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(id: Uuid): MemoContactViewModel
    }

    private val selectablePaging =
        MemoSelectablePaging { query -> pageMemoSelectableContactUseCase(parameter = query) }

    val contactPagingData: Flow<PagingData<ContactListItem>> = selectablePaging.pagingData.cachedIn(viewModelScope)

    val selectableContactPagingData: Flow<PagingData<ContactListItem>> = selectablePaging.selectablePagingData.cachedIn(viewModelScope)

    val uiState: StateFlow<MemoContactInputUiState> =
        getMemoContactUseCase(parameter = id)
            .map { result -> MemoContactInputUiState(selectedContactList = result.getOrNull().orEmpty()) }
            .combine(selectablePaging.appliedQuery) { uiState, appliedQuery -> uiState.copy(appliedQuery = appliedQuery) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = MemoContactInputUiState(),
            )

    private val inProgressSelectContactSet = mutableSetOf<Uuid>()
    private val inProgressUnselectContactSet = mutableSetOf<Uuid>()

    override fun updateQuery(query: String) {
        selectablePaging.updateQuery(query)
    }

    override fun selectContact(contactId: Uuid) {
        if (!inProgressSelectContactSet.add(contactId)) return

        viewModelScope.launch {
            try {
                addMemoContactUseCase(parameter = AddMemoContactUseCase.Parameter(memoId = id, contactId = contactId))
            } finally {
                inProgressSelectContactSet.remove(contactId)
            }
        }
    }

    override fun unselectContact(contactId: Uuid) {
        if (!inProgressUnselectContactSet.add(contactId)) return

        viewModelScope.launch {
            try {
                removeMemoContactUseCase(parameter = RemoveMemoContactUseCase.Parameter(memoId = id, contactId = contactId))
            } finally {
                inProgressUnselectContactSet.remove(contactId)
            }
        }
    }
}
