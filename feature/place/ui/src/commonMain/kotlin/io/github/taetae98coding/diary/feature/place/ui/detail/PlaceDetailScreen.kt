package io.github.taetae98coding.diary.feature.place.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.animation.DiaryScaleVisibility
import io.github.taetae98coding.diary.compose.core.share.ContentSharer
import io.github.taetae98coding.diary.compose.core.share.ContentSharerFactory
import io.github.taetae98coding.diary.compose.core.share.rememberShareResultMessage
import io.github.taetae98coding.diary.compose.core.share.showShareResult
import io.github.taetae98coding.diary.compose.core.snackbar.DismissUndoSnackbarEffect
import io.github.taetae98coding.diary.compose.core.snackbar.showImmediate
import io.github.taetae98coding.diary.compose.tag.entity.EntityTagInputUiState
import io.github.taetae98coding.diary.core.model.place.PlaceDetail
import io.github.taetae98coding.diary.core.model.place.toPlacePrecision
import io.github.taetae98coding.diary.core.model.place.trimmed
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.TagAddedResultEffect
import io.github.taetae98coding.diary.feature.core.tag.handleEntityTagInputEvent
import io.github.taetae98coding.diary.feature.core.tag.handleEntityTagPickerEvent
import io.github.taetae98coding.diary.feature.place.ui.Res
import io.github.taetae98coding.diary.feature.place.ui.detail.memo.PlaceDetailMemoContent
import io.github.taetae98coding.diary.feature.place.ui.detail.memo.PlaceDetailMemoFloatingActionButton
import io.github.taetae98coding.diary.feature.place.ui.detail.tab.PlaceDetailTab
import io.github.taetae98coding.diary.feature.place.ui.detail.tab.placeDetailTabShortcut
import io.github.taetae98coding.diary.feature.place.ui.detail.tab.rememberPlaceDetailTabState
import io.github.taetae98coding.diary.feature.place.ui.form.PlaceFormState
import io.github.taetae98coding.diary.feature.place.ui.form.rememberPlaceDetailFormState
import io.github.taetae98coding.diary.feature.place.ui.place_coordinate_invalid_message
import io.github.taetae98coding.diary.feature.place.ui.place_detail_open_external_map_failed_message
import io.github.taetae98coding.diary.feature.place.ui.search.PlaceSearchViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun PlaceDetailScreen(
    navigateUp: () -> Unit,
    navigateToTagAdd: () -> Unit,
    navigateToTagDetail: (Uuid) -> Unit,
    navigateToMemoAdd: () -> Unit,
    navigateToMemoDetail: (Uuid) -> Unit,
    navigateToMemoFinishedList: () -> Unit,
    id: Uuid,
    tagAddRequestKey: Uuid,
    detailViewModel: PlaceDetailViewModel,
    searchViewModel: PlaceSearchViewModel,
    tagViewModel: EntityDetailTagViewModel,
    contentSharerFactory: ContentSharerFactory,
    modifier: Modifier = Modifier,
) {
    val tabState = key(id) { rememberPlaceDetailTabState() }
    val viewModelStoreProvider = rememberViewModelStoreProvider()
    val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
    val searchUiState by searchViewModel.uiState.collectAsStateWithLifecycle()
    val tagUiState by tagViewModel.uiState.collectAsStateWithLifecycle()
    val tagPagingItems = tagViewModel.tagPagingData.collectAsLazyPagingItems()
    val selectableTagPagingItems = tagViewModel.selectableTagPagingData.collectAsLazyPagingItems()
    val content = uiState as? PlaceDetailUiState.Content
    val scaffoldState = key(content?.id) { rememberPlaceDetailFormState(initialDetail = content?.detail ?: PlaceDetail.EMPTY, defaultProvider = content?.defaultProvider) }
    val isUpdateEnabled by rememberIsUpdateEnabled(scaffoldState = scaffoldState, uiStateProvider = { uiState })
    val openExternalMap = rememberOpenExternalMap(scaffoldState = scaffoldState, savedTitleProvider = { content?.detail?.title.orEmpty() })
    val contentSharer = contentSharerFactory.rememberContentSharer()
    val share = rememberSharePlace(scaffoldState = scaffoldState, contentSharer = contentSharer, savedTitleProvider = { content?.detail?.title.orEmpty() })

    TagAddedResultEffect(requestKey = tagAddRequestKey, onTagAdded = tagViewModel::add)
    PlaceDetailScreenEffect(effect = detailViewModel.effect, scaffoldState = scaffoldState, navigateUp = navigateUp)
    DismissUndoSnackbarEffect(keyProvider = { tabState.tab }, hostState = scaffoldState.snackbarHostState)

    PlaceDetailScaffold(
        state = scaffoldState,
        onEvent = { event -> handlePlaceDetailScaffoldEvent(event = event, detailViewModel = detailViewModel, scaffoldState = scaffoldState, openExternalMap = openExternalMap, share = share, navigateUp = navigateUp) },
        onSearchEvent = { event -> searchViewModel.handleSearchEvent(event = event, scaffoldState = scaffoldState) },
        onTagPickerEvent = { event -> handleEntityTagPickerEvent(event = event, tagViewModel = tagViewModel, navigateToTagAdd = navigateToTagAdd) },
        modifier =
            modifier.placeDetailTabShortcut(
                onUpdate = { detailViewModel.update(detail = scaffoldState.detail) },
                onMemoAdd = navigateToMemoAdd,
                state = tabState,
                isUpdateEnabledProvider = { isUpdateEnabled },
            ),
        tabState = tabState,
        tagPagingItems = tagPagingItems,
        uiStateProvider = { uiState },
        searchUiStateProvider = { searchUiState },
        tagUiStateProvider = { tagUiState },
        tabFloatingActionButton = { tab ->
            TabFloatingActionButton(
                tab = tab,
                onUpdate = { detailViewModel.update(detail = scaffoldState.detail) },
                onMemoAdd = navigateToMemoAdd,
                isUpdateVisible = isUpdateEnabled,
                isUpdateInProgressProvider = { content?.isUpdateInProgress == true },
            )
        },
    ) { tab ->
        TabContent(
            tab = tab,
            id = id,
            viewModelStoreProvider = viewModelStoreProvider,
            navigateToTagAdd = navigateToTagAdd,
            navigateToTagDetail = navigateToTagDetail,
            navigateToMemoDetail = navigateToMemoDetail,
            navigateToMemoFinishedList = navigateToMemoFinishedList,
            state = scaffoldState,
            selectableTagPagingItems = selectableTagPagingItems,
            uiStateProvider = { uiState },
            tagUiStateProvider = { tagUiState },
        )
    }
}

@Composable
private fun rememberIsUpdateEnabled(
    scaffoldState: PlaceFormState,
    uiStateProvider: () -> PlaceDetailUiState,
): State<Boolean> =
    remember(scaffoldState) {
        derivedStateOf {
            val loaded = uiStateProvider() as? PlaceDetailUiState.Content
            loaded != null && scaffoldState.detail.trimmed() != loaded.detail.copy(coordinate = loaded.detail.coordinate.toPlacePrecision()).trimmed()
        }
    }

@Composable
private fun TabFloatingActionButton(
    tab: PlaceDetailTab,
    onUpdate: () -> Unit,
    onMemoAdd: () -> Unit,
    isUpdateVisible: Boolean = false,
    isUpdateInProgressProvider: () -> Boolean = { false },
) {
    Box {
        DiaryScaleVisibility(visible = tab == PlaceDetailTab.DETAIL && isUpdateVisible) {
            PlaceDetailUpdateFloatingActionButton(
                onClick = onUpdate,
                isInProgressProvider = isUpdateInProgressProvider,
            )
        }

        DiaryScaleVisibility(visible = tab == PlaceDetailTab.MEMO) {
            PlaceDetailMemoFloatingActionButton(onClick = onMemoAdd)
        }
    }
}

@Composable
private fun TabContent(
    tab: PlaceDetailTab,
    id: Uuid,
    viewModelStoreProvider: ViewModelStoreProvider,
    navigateToTagAdd: () -> Unit,
    navigateToTagDetail: (Uuid) -> Unit,
    navigateToMemoDetail: (Uuid) -> Unit,
    navigateToMemoFinishedList: () -> Unit,
    state: PlaceFormState,
    selectableTagPagingItems: LazyPagingItems<Tag>,
    uiStateProvider: () -> PlaceDetailUiState = { PlaceDetailUiState.Loading },
    tagUiStateProvider: () -> EntityTagInputUiState = { EntityTagInputUiState() },
) {
    when (tab) {
        PlaceDetailTab.DETAIL ->
            PlaceDetailScaffoldContent(
                onFormEvent = { event ->
                    handleEntityTagInputEvent(
                        event = event,
                        tagPickerDialogState = state.tagPickerDialogState,
                        selectableTagPagingItems = selectableTagPagingItems,
                        navigateToTagAdd = navigateToTagAdd,
                        navigateToTagDetail = navigateToTagDetail,
                    )
                },
                state = state,
                modifier = Modifier.fillMaxSize(),
                uiStateProvider = uiStateProvider,
                tagUiStateProvider = tagUiStateProvider,
            )

        PlaceDetailTab.MEMO ->
            PlaceDetailMemoContent(
                id = id,
                viewModelStoreProvider = viewModelStoreProvider,
                navigateToMemoDetail = navigateToMemoDetail,
                navigateToMemoFinishedList = navigateToMemoFinishedList,
                modifier = Modifier.fillMaxSize(),
                snackbarHostState = state.snackbarHostState,
            )
    }
}

@Composable
private fun rememberOpenExternalMap(
    scaffoldState: PlaceFormState,
    savedTitleProvider: () -> String,
): () -> Unit {
    val externalMapOpener = rememberExternalMapOpener()
    val coroutineScope = rememberCoroutineScope()
    val coordinateInvalidMessage = stringResource(Res.string.place_coordinate_invalid_message)
    val openFailedMessage = stringResource(Res.string.place_detail_open_external_map_failed_message)
    val latestSavedTitleProvider by rememberUpdatedState(savedTitleProvider)

    return remember(scaffoldState, externalMapOpener, coroutineScope, coordinateInvalidMessage, openFailedMessage) {
        {
            val coordinate = scaffoldState.spot

            if (coordinate == null) {
                coroutineScope.launch { scaffoldState.snackbarHostState.showImmediate(message = coordinateInvalidMessage) }
            } else {
                coroutineScope.launch {
                    val isOpened =
                        externalMapOpener.open(
                            provider = scaffoldState.mapState.provider,
                            coordinate = coordinate,
                            title = externalMapTitle(inputTitle = scaffoldState.detail.title, savedTitle = latestSavedTitleProvider()),
                            address = externalMapAddress(inputAddress = scaffoldState.detail.address),
                        )

                    if (!isOpened) scaffoldState.snackbarHostState.showImmediate(message = openFailedMessage)
                }
            }
        }
    }
}

@Composable
private fun rememberSharePlace(
    scaffoldState: PlaceFormState,
    contentSharer: ContentSharer,
    savedTitleProvider: () -> String,
): () -> Unit {
    val coroutineScope = rememberCoroutineScope()
    val coordinateInvalidMessage = stringResource(Res.string.place_coordinate_invalid_message)
    val shareResultMessage = rememberShareResultMessage()
    val latestSavedTitleProvider by rememberUpdatedState(savedTitleProvider)

    return remember(scaffoldState, contentSharer, coroutineScope, coordinateInvalidMessage, shareResultMessage) {
        {
            val coordinate = scaffoldState.spot

            if (coordinate == null) {
                coroutineScope.launch { scaffoldState.snackbarHostState.showImmediate(message = coordinateInvalidMessage) }
            } else {
                val content =
                    placeShareContent(
                        provider = scaffoldState.mapState.provider,
                        coordinate = coordinate,
                        inputTitle = scaffoldState.detail.title,
                        savedTitle = latestSavedTitleProvider(),
                        address = scaffoldState.detail.address,
                    )

                coroutineScope.launch {
                    scaffoldState.snackbarHostState.showShareResult(result = contentSharer.share(content = content), message = shareResultMessage)
                }
            }
        }
    }
}
