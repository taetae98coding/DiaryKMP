package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.input.DiaryDateTimeInputValue
import io.github.taetae98coding.diary.compose.core.input.DiaryTitleInputFocusEffect
import io.github.taetae98coding.diary.core.model.location.Coordinate
import io.github.taetae98coding.diary.feature.core.tag.TagAddedResultEffect
import io.github.taetae98coding.diary.feature.core.tag.handlePrimaryTagPickerEvent
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.ui.contact.MemoContactAddedResultEffect
import io.github.taetae98coding.diary.feature.memo.ui.contact.handleMemoContactPickerEvent
import io.github.taetae98coding.diary.feature.memo.ui.form.MemoFormState
import io.github.taetae98coding.diary.feature.memo.ui.form.collectMemoFormSelectablePagingItems
import io.github.taetae98coding.diary.feature.memo.ui.form.handleMemoFormEvent
import io.github.taetae98coding.diary.feature.memo.ui.form.rememberMemoAddFormState
import io.github.taetae98coding.diary.feature.memo.ui.gemini.MemoGeminiSettingRequiredEffect
import io.github.taetae98coding.diary.feature.memo.ui.gemini.MemoGeminiViewModel
import io.github.taetae98coding.diary.feature.memo.ui.gemini.handleMemoGeminiEvent
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlaceAddedResultEffect
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlaceCardUiState
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlacePickerMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.handleMemoPlacePickerEvent
import io.github.taetae98coding.diary.feature.memo.ui.web.MemoWebAddedResultEffect
import io.github.taetae98coding.diary.feature.memo.ui.web.handleMemoWebPickerEvent
import kotlin.uuid.Uuid

@Composable
internal fun MemoAddScreen(
    navigateUp: () -> Unit,
    navigateToTagAdd: () -> Unit,
    navigateToTagDetail: (Uuid) -> Unit,
    navigateToWebAdd: () -> Unit,
    navigateToWebDetail: (Uuid) -> Unit,
    navigateToContactAdd: () -> Unit,
    navigateToContactDetail: (Uuid) -> Unit,
    navigateToPlaceAdd: (Coordinate?) -> Unit,
    navigateToPlaceDetail: (Uuid) -> Unit,
    navigateToGeminiSetting: () -> Unit,
    initialTitle: String,
    initialDescription: String,
    initialDateTime: DiaryDateTimeInputValue?,
    addRequestKey: Uuid,
    componentVisibleProvider: () -> MemoAddScaffoldComponentVisible,
    isStandalone: Boolean,
    isEntryFocusRequested: Boolean,
    addViewModel: MemoAddViewModel,
    tagViewModel: MemoAddTagViewModel,
    webViewModel: MemoAddWebViewModel,
    contactViewModel: MemoAddContactViewModel,
    placeViewModel: MemoAddPlaceViewModel,
    placeMapViewModel: MemoPlaceMapViewModel,
    placePickerMapViewModel: MemoPlacePickerMapViewModel,
    geminiViewModel: MemoGeminiViewModel,
    modifier: Modifier = Modifier,
) {
    val scaffoldState = rememberMemoAddFormState(initialTitle = initialTitle, initialDescription = initialDescription, initialDateTime = initialDateTime)
    val uiState by addViewModel.uiState.collectAsStateWithLifecycle()
    val tagUiState by tagViewModel.uiState.collectAsStateWithLifecycle()
    val webUiState by webViewModel.uiState.collectAsStateWithLifecycle()
    val contactUiState by contactViewModel.uiState.collectAsStateWithLifecycle()
    val placeUiState by placeViewModel.uiState.collectAsStateWithLifecycle()
    val placeMapUiState by placeMapViewModel.uiState.collectAsStateWithLifecycle()
    val placePickerMapUiState by placePickerMapViewModel.uiState.collectAsStateWithLifecycle()
    val geminiUiState by geminiViewModel.uiState.collectAsStateWithLifecycle()
    val tagPagingItems = tagViewModel.tagPagingData.collectAsLazyPagingItems()
    val webPagingItems = webViewModel.webPagingData.collectAsLazyPagingItems()
    val contactPagingItems = contactViewModel.contactPagingData.collectAsLazyPagingItems()
    val placePagingItems = placeViewModel.placePagingData.collectAsLazyPagingItems()
    val selectablePagingItems = collectMemoFormSelectablePagingItems(tag = tagViewModel.selectableTagPagingData, web = webViewModel.selectableWebPagingData, contact = contactViewModel.selectableContactPagingData, place = placeViewModel.selectablePlacePagingData)

    MemoAddEnterEffect(addRequestKey = addRequestKey, tagViewModel = tagViewModel, webViewModel = webViewModel, contactViewModel = contactViewModel, placeViewModel = placeViewModel, placeMapViewModel = placeMapViewModel)
    MemoAddFormEffect(scaffoldState = scaffoldState, isEntryFocusRequested = isEntryFocusRequested, addViewModel = addViewModel, geminiViewModel = geminiViewModel, navigateToGeminiSetting = navigateToGeminiSetting)

    MemoAddScaffold(
        state = scaffoldState,
        tagPagingItems = tagPagingItems,
        uiStateProvider = { uiState },
        onEvent = { event ->
            handleMemoAddEvent(event = event, addViewModel = addViewModel, tagViewModel = tagViewModel, webViewModel = webViewModel, contactViewModel = contactViewModel, placeViewModel = placeViewModel, geminiViewModel = geminiViewModel, scaffoldState = scaffoldState, navigateUp = navigateUp)
        },
        onFormEvent = { event ->
            handleMemoFormEvent(
                event = event,
                state = scaffoldState,
                selectablePagingItems = selectablePagingItems,
                navigateToTagAdd = navigateToTagAdd,
                navigateToTagDetail = navigateToTagDetail,
                navigateToWebAdd = navigateToWebAdd,
                navigateToWebDetail = navigateToWebDetail,
                navigateToContactAdd = navigateToContactAdd,
                navigateToContactDetail = navigateToContactDetail,
                navigateToPlaceAdd = navigateToPlaceAdd,
                navigateToPlaceDetail = navigateToPlaceDetail,
            )
        },
        onTagPickerEvent = { event -> handlePrimaryTagPickerEvent(event = event, tagViewModel = tagViewModel, navigateToTagAdd = navigateToTagAdd) },
        onWebPickerEvent = { event -> handleMemoWebPickerEvent(event = event, webViewModel = webViewModel, navigateToWebAdd = navigateToWebAdd) },
        onContactPickerEvent = { event -> handleMemoContactPickerEvent(event = event, contactViewModel = contactViewModel, navigateToContactAdd = navigateToContactAdd) },
        onPlacePickerEvent = { event -> handleMemoPlacePickerEvent(event = event, placeViewModel = placeViewModel, placePickerMapViewModel = placePickerMapViewModel, navigateToPlaceAdd = navigateToPlaceAdd) },
        onGeminiEvent = { event -> handleMemoGeminiEvent(event = event, geminiViewModel = geminiViewModel, state = scaffoldState) },
        onGeminiDismissRequest = geminiViewModel::close,
        modifier = modifier,
        tagUiStateProvider = { tagUiState },
        webUiStateProvider = { webUiState },
        webPagingItems = webPagingItems,
        contactUiStateProvider = { contactUiState },
        contactPagingItems = contactPagingItems,
        placeCardUiStateProvider = { MemoPlaceCardUiState(mapUiState = placeMapUiState, placeUiState = placeUiState, pickerMapUiState = placePickerMapUiState) },
        placePagingItems = placePagingItems,
        geminiUiStateProvider = { geminiUiState },
        componentVisibleProvider = componentVisibleProvider,
        isStandalone = isStandalone,
    )
}

@Composable
private fun MemoAddEnterEffect(
    addRequestKey: Uuid,
    tagViewModel: MemoAddTagViewModel,
    webViewModel: MemoAddWebViewModel,
    contactViewModel: MemoAddContactViewModel,
    placeViewModel: MemoAddPlaceViewModel,
    placeMapViewModel: MemoPlaceMapViewModel,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        placeMapViewModel.fetchCurrentLocation()
    }

    TagAddedResultEffect(requestKey = addRequestKey, onTagAdded = tagViewModel::selectTag)
    MemoWebAddedResultEffect(requestKey = addRequestKey, onWebAdded = webViewModel::selectWeb)
    MemoContactAddedResultEffect(requestKey = addRequestKey, onContactAdded = contactViewModel::selectContact)
    MemoPlaceAddedResultEffect(requestKey = addRequestKey, onPlaceAdded = placeViewModel::selectPlace)
}

@Composable
private fun MemoAddFormEffect(
    scaffoldState: MemoFormState,
    isEntryFocusRequested: Boolean,
    addViewModel: MemoAddViewModel,
    geminiViewModel: MemoGeminiViewModel,
    navigateToGeminiSetting: () -> Unit,
) {
    if (isEntryFocusRequested) {
        DiaryTitleInputFocusEffect(state = scaffoldState.titleState)
    }
    MemoAddScreenEffect(effect = addViewModel.effect, scaffoldState = scaffoldState)
    MemoGeminiSettingRequiredEffect(navigateToGeminiSetting = navigateToGeminiSetting, effect = geminiViewModel.effect)
}

internal fun MemoAddNavKey.initialDateTime(): DiaryDateTimeInputValue? =
    initialDateTimeRange?.let { range -> DiaryDateTimeInputValue.DateTime(start = range.start, endInclusive = range.endInclusive) }
        ?: initialDateRange?.let { range -> DiaryDateTimeInputValue.AllDay(dateRange = range.start..range.endInclusive) }
