package io.github.taetae98coding.diary.feature.contact.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.effect.RequestFocusEffect
import io.github.taetae98coding.diary.core.model.contact.ContactBirthday
import io.github.taetae98coding.diary.core.model.contact.ContactBirthdayCalendar
import io.github.taetae98coding.diary.core.model.contact.ContactDetail
import io.github.taetae98coding.diary.core.model.contact.ContactPhoneNumber
import io.github.taetae98coding.diary.feature.contact.api.ContactAddNavKey
import io.github.taetae98coding.diary.feature.contact.ui.form.rememberContactAddFormState
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.TagAddedResultEffect
import io.github.taetae98coding.diary.feature.core.tag.handleEntityTagInputEvent
import io.github.taetae98coding.diary.feature.core.tag.handleEntityTagPickerEvent
import kotlin.uuid.Uuid

@Composable
internal fun ContactAddScreen(
    navigateUp: () -> Unit,
    navigateToTagAdd: () -> Unit,
    navigateToTagDetail: (Uuid) -> Unit,
    tagAddRequestKey: Uuid,
    addedResultRequestKey: Uuid?,
    initialDetail: ContactDetail,
    componentVisibleProvider: () -> ContactAddScaffoldComponentVisible,
    isEntryFocusRequested: Boolean,
    addViewModel: ContactAddViewModel,
    tagViewModel: EntityAddTagViewModel,
    modifier: Modifier = Modifier,
) {
    val state = rememberContactAddFormState(initialDetail = initialDetail)
    val uiState by addViewModel.uiState.collectAsStateWithLifecycle()
    val tagUiState by tagViewModel.uiState.collectAsStateWithLifecycle()
    val tagPagingItems = tagViewModel.tagPagingData.collectAsLazyPagingItems()
    val selectableTagPagingItems = tagViewModel.selectableTagPagingData.collectAsLazyPagingItems()

    if (isEntryFocusRequested) {
        RequestFocusEffect(focusRequester = state.nameState.focusRequester)
    }
    TagAddedResultEffect(
        requestKey = tagAddRequestKey,
        onTagAdded = tagViewModel::add,
    )
    ContactAddScreenEffect(
        addedResultRequestKey = addedResultRequestKey,
        effect = addViewModel.effect,
        state = state,
    )

    ContactAddScaffold(
        onEvent = { event ->
            when (event) {
                is ContactAddScaffoldEvent.ClickNavigateUp -> navigateUp()

                is ContactAddScaffoldEvent.ClickAdd ->
                    addViewModel.add(
                        detail = state.detail,
                        tagIdSet = tagViewModel.selectionUiState.value.tagIdSet,
                    )
            }
        },
        onFormEvent = { event ->
            handleEntityTagInputEvent(
                event = event,
                tagPickerDialogState = state.tagPickerDialogState,
                selectableTagPagingItems = selectableTagPagingItems,
                navigateToTagAdd = navigateToTagAdd,
                navigateToTagDetail = navigateToTagDetail,
            )
        },
        onTagPickerEvent = { event -> handleEntityTagPickerEvent(event = event, tagViewModel = tagViewModel, navigateToTagAdd = navigateToTagAdd) },
        modifier = modifier,
        state = state,
        tagPagingItems = tagPagingItems,
        uiStateProvider = { uiState },
        tagUiStateProvider = { tagUiState },
        componentVisibleProvider = componentVisibleProvider,
    )
}

internal fun ContactAddNavKey.initialDetail(): ContactDetail =
    ContactDetail.EMPTY.copy(
        name = initialName,
        description = initialDescription,
        birthday = initialBirthday?.let { date -> ContactBirthday(date = date, calendar = ContactBirthdayCalendar.SOLAR) },
        birthYear = initialBirthday?.year,
        phoneNumberList = initialPhoneNumberList.map { number -> ContactPhoneNumber(number = number) },
    )
