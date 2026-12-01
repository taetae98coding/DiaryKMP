@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.contact.ui.home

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
import io.github.taetae98coding.diary.compose.contact.ContactListEffect
import io.github.taetae98coding.diary.core.model.contact.ContactFilter
import io.github.taetae98coding.diary.core.model.contact.ContactFilterExistence
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.domain.contact.usecase.DeleteContactUseCase
import io.github.taetae98coding.diary.domain.contact.usecase.PageContactUseCase
import io.github.taetae98coding.diary.domain.contact.usecase.RestoreContactUseCase
import io.github.taetae98coding.diary.feature.core.list.ListItemDeleteActions
import io.github.taetae98coding.diary.feature.core.list.ListSortState
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@AssistedInject
internal class ContactHomeViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    pageContactUseCase: PageContactUseCase,
    deleteContactUseCase: DeleteContactUseCase,
    restoreContactUseCase: RestoreContactUseCase,
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(ContactHomeViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): ContactHomeViewModel = create(savedStateHandle = extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): ContactHomeViewModel
    }

    private val sortState = ListSortState(savedStateHandle = savedStateHandle, initialSort = ListSort.NAME, key = KEY_SORT)
    private val birthdayExistence = savedStateHandle.getMutableStateFlow(key = KEY_BIRTHDAY, initialValue = ContactFilterExistence.ALL.name)
    private val birthYearExistence = savedStateHandle.getMutableStateFlow(key = KEY_BIRTH_YEAR, initialValue = ContactFilterExistence.ALL.name)
    private val phoneNumberExistence = savedStateHandle.getMutableStateFlow(key = KEY_PHONE_NUMBER, initialValue = ContactFilterExistence.ALL.name)

    private val filter: Flow<ContactFilter> =
        combine(birthdayExistence, birthYearExistence, phoneNumberExistence) { birthday, birthYear, phoneNumber ->
            contactFilterOf(birthday = birthday, birthYear = birthYear, phoneNumber = phoneNumber)
        }

    val sortUiState: StateFlow<ListSortUiState> =
        sortState.uiState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileUiSubscribed,
            initialValue = sortState.currentUiState,
        )

    val filterUiState: StateFlow<ContactHomeFilterUiState> =
        filter
            .map { value -> ContactHomeFilterUiState(filter = value) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue =
                    ContactHomeFilterUiState(
                        filter =
                            contactFilterOf(
                                birthday = birthdayExistence.value,
                                birthYear = birthYearExistence.value,
                                phoneNumber = phoneNumberExistence.value,
                            ),
                    ),
            )

    val contactPagingData: Flow<PagingData<ContactListItem>> =
        combine(sortState.sort, filter) { sort, filter ->
            PageContactUseCase.Parameter(sort = sort, filter = filter)
        }.flatMapLatest { parameter -> pageContactUseCase(parameter = parameter) }
            .map { result -> result.getOrElse { PagingData.empty() } }
            .cachedIn(viewModelScope)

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

    fun setBirthdayExistence(existence: ContactFilterExistence) {
        birthdayExistence.value = existence.name
    }

    fun setBirthYearExistence(existence: ContactFilterExistence) {
        birthYearExistence.value = existence.name
    }

    fun setPhoneNumberExistence(existence: ContactFilterExistence) {
        phoneNumberExistence.value = existence.name
    }

    fun delete(id: Uuid) {
        viewModelScope.launch { contactActions.delete(id = id) }
    }

    fun restore(id: Uuid) {
        viewModelScope.launch { contactActions.restore(id = id) }
    }

    private companion object {
        const val KEY_SORT = "sort"
        const val KEY_BIRTHDAY = "birthdayExistence"
        const val KEY_BIRTH_YEAR = "birthYearExistence"
        const val KEY_PHONE_NUMBER = "phoneNumberExistence"

        fun contactFilterOf(
            birthday: String,
            birthYear: String,
            phoneNumber: String,
        ): ContactFilter =
            ContactFilter(
                birthday = birthday.toContactFilterExistence(),
                birthYear = birthYear.toContactFilterExistence(),
                phoneNumber = phoneNumber.toContactFilterExistence(),
            )

        fun String.toContactFilterExistence(): ContactFilterExistence = ContactFilterExistence.entries.firstOrNull { existence -> existence.name == this } ?: ContactFilterExistence.ALL
    }
}
