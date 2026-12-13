package io.github.taetae98coding.diary.feature.tag.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import io.github.taetae98coding.diary.compose.core.animation.DiaryScaleVisibility
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.compose.core.snackbar.DismissUndoSnackbarEffect
import io.github.taetae98coding.diary.compose.dday.DDayListState
import io.github.taetae98coding.diary.compose.dday.UpdateDDayListTodayEffect
import io.github.taetae98coding.diary.compose.dday.rememberDDayListState
import io.github.taetae98coding.diary.compose.map.DiaryMapState
import io.github.taetae98coding.diary.compose.routine.RoutineListState
import io.github.taetae98coding.diary.compose.routine.UpdateRoutineListTodayEffect
import io.github.taetae98coding.diary.compose.routine.rememberRoutineListState
import io.github.taetae98coding.diary.core.model.location.Coordinate
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.core.model.tag.trimmed
import io.github.taetae98coding.diary.feature.tag.ui.Res
import io.github.taetae98coding.diary.feature.tag.ui.detail.checklist.TagDetailChecklistContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.contact.TagDetailContactContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.dday.TagDetailDDayContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.form.TagDetailFormContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.form.TagDetailFormFloatingActionButton
import io.github.taetae98coding.diary.feature.tag.ui.detail.memo.TagDetailMemoContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.music.TagDetailMusicContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.place.TagDetailPlaceContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.place.TagDetailPlaceMapViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.place.TagDetailPlaceState
import io.github.taetae98coding.diary.feature.tag.ui.detail.place.TagDetailPlaceTargetHost
import io.github.taetae98coding.diary.feature.tag.ui.detail.qr.TagDetailQrContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.routine.TagDetailRoutineContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.TagDetailTab
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.TagDetailTabState
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.rememberTagDetailTabState
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.tagDetailTabShortcut
import io.github.taetae98coding.diary.feature.tag.ui.detail.web.TagDetailWebContent
import io.github.taetae98coding.diary.feature.tag.ui.form.TagFormState
import io.github.taetae98coding.diary.feature.tag.ui.form.rememberTagDetailFormState
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_checklist_add_button_content_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_contact_add_button_content_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_dday_add_button_content_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_memo_add_button_content_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_music_add_button_content_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_place_add_button_content_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_qr_add_button_content_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_routine_add_button_content_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_web_add_button_content_description
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.Uuid

@Composable
internal fun TagDetailScreen(
    navigateUp: () -> Unit,
    navigateToTagAdd: () -> Unit,
    navigateToDetail: (Uuid) -> Unit,
    navigateToMemoAdd: () -> Unit,
    navigateToMemoDetail: (Uuid) -> Unit,
    navigateToMemoFinishedList: () -> Unit,
    navigateToWebAdd: () -> Unit,
    navigateToWebDetail: (Uuid) -> Unit,
    navigateToPlaceAdd: (Coordinate?) -> Unit,
    navigateToPlaceDetail: (Uuid) -> Unit,
    navigateToContactAdd: () -> Unit,
    navigateToContactDetail: (Uuid) -> Unit,
    navigateToChecklistAdd: () -> Unit,
    navigateToChecklistDetail: (Uuid) -> Unit,
    navigateToMusicAdd: () -> Unit,
    navigateToMusicDetail: (Uuid) -> Unit,
    navigateToQrAdd: () -> Unit,
    navigateToQrDetail: (Uuid) -> Unit,
    navigateToDDayAdd: () -> Unit,
    navigateToDDayDetail: (Uuid) -> Unit,
    navigateToRoutineAdd: () -> Unit,
    navigateToRoutineDetail: (Uuid) -> Unit,
    navigateToRoutineFinishedList: () -> Unit,
    id: Uuid,
    tagAddRequestKey: Uuid,
    componentVisibleProvider: () -> TagDetailScaffoldComponentVisible,
    detailViewModel: TagDetailViewModel,
    scopeViewModel: TagDetailScopeViewModel,
    placeMapViewModel: TagDetailPlaceMapViewModel,
    modifier: Modifier = Modifier,
) {
    TagDetailPlaceTargetHost(
        id = id,
        placeMapViewModel = placeMapViewModel,
    ) { placeState, placeMapState ->
        TagDetailScreenContent(
            navigation =
                TagDetailNavigation(
                    navigateUp = navigateUp,
                    navigateToTagAdd = navigateToTagAdd,
                    navigateToDetail = navigateToDetail,
                    navigateToMemoAdd = navigateToMemoAdd,
                    navigateToMemoDetail = navigateToMemoDetail,
                    navigateToMemoFinishedList = navigateToMemoFinishedList,
                    navigateToWebAdd = navigateToWebAdd,
                    navigateToWebDetail = navigateToWebDetail,
                    navigateToPlaceAdd = navigateToPlaceAdd,
                    navigateToPlaceDetail = navigateToPlaceDetail,
                    navigateToContactAdd = navigateToContactAdd,
                    navigateToContactDetail = navigateToContactDetail,
                    navigateToChecklistAdd = navigateToChecklistAdd,
                    navigateToChecklistDetail = navigateToChecklistDetail,
                    navigateToMusicAdd = navigateToMusicAdd,
                    navigateToMusicDetail = navigateToMusicDetail,
                    navigateToQrAdd = navigateToQrAdd,
                    navigateToQrDetail = navigateToQrDetail,
                    navigateToDDayAdd = navigateToDDayAdd,
                    navigateToDDayDetail = navigateToDDayDetail,
                    navigateToRoutineAdd = navigateToRoutineAdd,
                    navigateToRoutineDetail = navigateToRoutineDetail,
                    navigateToRoutineFinishedList = navigateToRoutineFinishedList,
                ),
            id = id,
            tagAddRequestKey = tagAddRequestKey,
            componentVisibleProvider = componentVisibleProvider,
            detailViewModel = detailViewModel,
            scopeViewModel = scopeViewModel,
            placeState = placeState,
            placeMapViewModel = placeMapViewModel,
            placeMapState = placeMapState,
            modifier = modifier,
        )
    }
}

@Composable
private fun TagDetailScreenContent(
    navigation: TagDetailNavigation,
    id: Uuid,
    tagAddRequestKey: Uuid,
    componentVisibleProvider: () -> TagDetailScaffoldComponentVisible,
    detailViewModel: TagDetailViewModel,
    scopeViewModel: TagDetailScopeViewModel,
    placeState: TagDetailPlaceState,
    placeMapViewModel: TagDetailPlaceMapViewModel,
    placeMapState: DiaryMapState,
    modifier: Modifier = Modifier,
) {
    val tabState = rememberTagDetailTabState()
    val scopeSheetState = rememberDialogState()
    val ddayListState = rememberDDayListState()
    val routineListState = rememberRoutineListState()
    val viewModelStoreProvider = rememberViewModelStoreProvider()
    val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
    val scopeUiState by scopeViewModel.uiState.collectAsStateWithLifecycle()
    val content = uiState as? TagDetailUiState.Content

    val scaffoldState = key(content?.id) { rememberTagDetailFormState(initialDetail = content?.detail ?: TagDetail.EMPTY) }

    val isUpdateEnabled by rememberIsUpdateEnabled(scaffoldState = scaffoldState, uiStateProvider = { uiState })

    TagDetailScreenEffect(effect = detailViewModel.effect, scaffoldState = scaffoldState, navigateUp = navigation.navigateUp)
    DismissUndoSnackbarEffect(keyProvider = { tabState.tab }, hostState = scaffoldState.snackbarHostState)
    UpdateDDayListTodayEffect(state = ddayListState)
    UpdateRoutineListTodayEffect(state = routineListState)

    TagDetailScaffold(
        onEvent = { event -> handleTagDetailScaffoldEvent(event = event, viewModel = detailViewModel, scopeViewModel = scopeViewModel, scopeSheetState = scopeSheetState, navigateUp = navigation.navigateUp) },
        modifier =
            modifier.tagDetailScreenShortcut(
                navigation = navigation,
                onUpdate = { detailViewModel.update(detail = scaffoldState.detail) },
                onPlaceAdd = { navigation.navigateToPlaceAdd(placeState.addCoordinate) },
                tabState = tabState,
                isUpdateEnabledProvider = { isUpdateEnabled },
            ),
        uiStateProvider = { uiState },
        state = scaffoldState,
        tabState = tabState,
        scopeSheetState = scopeSheetState,
        scopeUiStateProvider = { scopeUiState },
        componentVisibleProvider = componentVisibleProvider,
        tabFloatingActionButton = { tab ->
            TabFloatingActionButton(
                tab = tab,
                navigation = navigation,
                onUpdate = { detailViewModel.update(detail = scaffoldState.detail) },
                onPlaceAdd = { navigation.navigateToPlaceAdd(placeState.addCoordinate) },
                isUpdateVisible = isUpdateEnabled,
                isUpdateInProgressProvider = { content?.isInProgress == true },
            )
        },
    ) { tab ->
        TabContent(
            tab = tab,
            id = id,
            viewModelStoreProvider = viewModelStoreProvider,
            navigation = navigation,
            tagAddRequestKey = tagAddRequestKey,
            placeState = placeState,
            placeMapViewModel = placeMapViewModel,
            placeMapState = placeMapState,
            scopeUiState = scopeViewModel.uiState,
            tabState = tabState,
            ddayListState = ddayListState,
            routineListState = routineListState,
            uiStateProvider = { uiState },
            state = scaffoldState,
        )
    }
}

@Composable
private fun Modifier.tagDetailScreenShortcut(
    navigation: TagDetailNavigation,
    onUpdate: () -> Unit,
    onPlaceAdd: () -> Unit,
    tabState: TagDetailTabState,
    isUpdateEnabledProvider: () -> Boolean,
): Modifier =
    tagDetailTabShortcut(
        onUpdate = onUpdate,
        onMemoAdd = navigation.navigateToMemoAdd,
        onWebAdd = navigation.navigateToWebAdd,
        onPlaceAdd = onPlaceAdd,
        onContactAdd = navigation.navigateToContactAdd,
        onChecklistAdd = navigation.navigateToChecklistAdd,
        onMusicAdd = navigation.navigateToMusicAdd,
        onQrAdd = navigation.navigateToQrAdd,
        onDDayAdd = navigation.navigateToDDayAdd,
        onRoutineAdd = navigation.navigateToRoutineAdd,
        state = tabState,
        isUpdateEnabledProvider = isUpdateEnabledProvider,
    )

@Composable
private fun rememberIsUpdateEnabled(
    scaffoldState: TagFormState,
    uiStateProvider: () -> TagDetailUiState,
): State<Boolean> =
    remember(scaffoldState) {
        derivedStateOf {
            val loaded = uiStateProvider() as? TagDetailUiState.Content
            loaded != null && scaffoldState.detail.trimmed() != loaded.detail.trimmed()
        }
    }

@Composable
private fun TabFloatingActionButton(
    tab: TagDetailTab,
    navigation: TagDetailNavigation,
    onUpdate: () -> Unit,
    onPlaceAdd: () -> Unit,
    isUpdateVisible: Boolean = false,
    isUpdateInProgressProvider: () -> Boolean = { false },
) {
    Box {
        DiaryScaleVisibility(visible = tab == TagDetailTab.DETAIL && isUpdateVisible) {
            TagDetailFormFloatingActionButton(
                onClick = onUpdate,
                isInProgressProvider = isUpdateInProgressProvider,
            )
        }

        DiaryScaleVisibility(visible = tab != TagDetailTab.DETAIL) {
            when (tab) {
                TagDetailTab.DETAIL -> Unit
                TagDetailTab.MEMO -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_memo_add_button_content_description, onClick = navigation.navigateToMemoAdd)
                TagDetailTab.WEB -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_web_add_button_content_description, onClick = navigation.navigateToWebAdd)
                TagDetailTab.PLACE -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_place_add_button_content_description, onClick = onPlaceAdd)
                TagDetailTab.CONTACT -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_contact_add_button_content_description, onClick = navigation.navigateToContactAdd)
                TagDetailTab.CHECKLIST -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_checklist_add_button_content_description, onClick = navigation.navigateToChecklistAdd)
                TagDetailTab.MUSIC -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_music_add_button_content_description, onClick = navigation.navigateToMusicAdd)
                TagDetailTab.QR -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_qr_add_button_content_description, onClick = navigation.navigateToQrAdd)
                TagDetailTab.DDAY -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_dday_add_button_content_description, onClick = navigation.navigateToDDayAdd)
                TagDetailTab.ROUTINE -> TagDetailAddFloatingActionButton(contentDescription = Res.string.tag_detail_routine_add_button_content_description, onClick = navigation.navigateToRoutineAdd)
            }
        }
    }
}

@Composable
private fun TabContent(
    tab: TagDetailTab,
    id: Uuid,
    viewModelStoreProvider: ViewModelStoreProvider,
    navigation: TagDetailNavigation,
    tagAddRequestKey: Uuid,
    placeState: TagDetailPlaceState,
    placeMapViewModel: TagDetailPlaceMapViewModel,
    placeMapState: DiaryMapState,
    scopeUiState: StateFlow<TagDetailScopeUiState>,
    tabState: TagDetailTabState,
    ddayListState: DDayListState,
    routineListState: RoutineListState,
    uiStateProvider: () -> TagDetailUiState,
    state: TagFormState,
) {
    when (tab) {
        TagDetailTab.DETAIL ->
            TagDetailFormContent(
                id = id,
                viewModelStoreProvider = viewModelStoreProvider,
                navigateToTagAdd = navigation.navigateToTagAdd,
                navigateToDetail = navigation.navigateToDetail,
                tagAddRequestKey = tagAddRequestKey,
                modifier = Modifier.fillMaxSize(),
                uiStateProvider = uiStateProvider,
                state = state,
            )

        TagDetailTab.MEMO ->
            TagDetailMemoContent(
                id = id,
                viewModelStoreProvider = viewModelStoreProvider,
                navigateToMemoDetail = navigation.navigateToMemoDetail,
                navigateToMemoFinishedList = navigation.navigateToMemoFinishedList,
                scopeUiState = scopeUiState,
                tabState = tabState,
                modifier = Modifier.fillMaxSize(),
                snackbarHostState = state.snackbarHostState,
            )

        TagDetailTab.WEB -> TagDetailWebContent(id = id, viewModelStoreProvider = viewModelStoreProvider, navigateToWebDetail = navigation.navigateToWebDetail, scopeUiState = scopeUiState, modifier = Modifier.fillMaxSize(), snackbarHostState = state.snackbarHostState)

        TagDetailTab.PLACE ->
            TagDetailPlaceContent(
                id = id,
                viewModelStoreProvider = viewModelStoreProvider,
                navigateToPlaceDetail = navigation.navigateToPlaceDetail,
                state = placeState,
                mapViewModel = placeMapViewModel,
                mapState = placeMapState,
                scopeUiState = scopeUiState,
                modifier = Modifier.fillMaxSize(),
                snackbarHostState = state.snackbarHostState,
            )

        TagDetailTab.CONTACT -> TagDetailContactContent(id = id, viewModelStoreProvider = viewModelStoreProvider, navigateToContactDetail = navigation.navigateToContactDetail, scopeUiState = scopeUiState, modifier = Modifier.fillMaxSize(), snackbarHostState = state.snackbarHostState)

        TagDetailTab.CHECKLIST -> TagDetailChecklistContent(id = id, viewModelStoreProvider = viewModelStoreProvider, navigateToChecklistDetail = navigation.navigateToChecklistDetail, scopeUiState = scopeUiState, modifier = Modifier.fillMaxSize(), snackbarHostState = state.snackbarHostState)

        TagDetailTab.MUSIC -> TagDetailMusicContent(id = id, viewModelStoreProvider = viewModelStoreProvider, navigateToMusicDetail = navigation.navigateToMusicDetail, scopeUiState = scopeUiState, modifier = Modifier.fillMaxSize(), snackbarHostState = state.snackbarHostState)

        TagDetailTab.QR -> TagDetailQrContent(id = id, viewModelStoreProvider = viewModelStoreProvider, navigateToQrDetail = navigation.navigateToQrDetail, scopeUiState = scopeUiState, modifier = Modifier.fillMaxSize(), snackbarHostState = state.snackbarHostState)

        TagDetailTab.DDAY -> TagDetailDDayContent(id = id, viewModelStoreProvider = viewModelStoreProvider, navigateToDDayDetail = navigation.navigateToDDayDetail, scopeUiState = scopeUiState, listState = ddayListState, modifier = Modifier.fillMaxSize(), snackbarHostState = state.snackbarHostState)

        TagDetailTab.ROUTINE ->
            TagDetailRoutineContent(
                id = id,
                viewModelStoreProvider = viewModelStoreProvider,
                navigateToRoutineDetail = navigation.navigateToRoutineDetail,
                navigateToRoutineFinishedList = navigation.navigateToRoutineFinishedList,
                scopeUiState = scopeUiState,
                listState = routineListState,
                modifier = Modifier.fillMaxSize(),
                snackbarHostState = state.snackbarHostState,
            )
    }
}
