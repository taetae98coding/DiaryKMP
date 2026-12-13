package io.github.taetae98coding.diary.feature.web.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.input.DiaryTitleInputFocusEffect
import io.github.taetae98coding.diary.core.model.web.WebDetail
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.TagAddedResultEffect
import io.github.taetae98coding.diary.feature.core.tag.handleEntityTagInputEvent
import io.github.taetae98coding.diary.feature.core.tag.handleEntityTagPickerEvent
import io.github.taetae98coding.diary.feature.web.api.WebAddNavKey
import io.github.taetae98coding.diary.feature.web.ui.form.rememberWebAddFormState
import kotlin.uuid.Uuid

@Composable
internal fun WebAddScreen(
    navigateUp: () -> Unit,
    navigateToTagAdd: () -> Unit,
    navigateToTagDetail: (Uuid) -> Unit,
    tagAddRequestKey: Uuid,
    addedResultRequestKey: Uuid?,
    initialDetail: WebDetail,
    componentVisibleProvider: () -> WebAddScaffoldComponentVisible,
    isEntryFocusRequested: Boolean,
    addViewModel: WebAddViewModel,
    tagViewModel: EntityAddTagViewModel,
    modifier: Modifier = Modifier,
) {
    val state = rememberWebAddFormState(initialDetail = initialDetail)
    val uiState by addViewModel.uiState.collectAsStateWithLifecycle()
    val tagUiState by tagViewModel.uiState.collectAsStateWithLifecycle()
    val tagPagingItems = tagViewModel.tagPagingData.collectAsLazyPagingItems()
    val selectableTagPagingItems = tagViewModel.selectableTagPagingData.collectAsLazyPagingItems()

    if (isEntryFocusRequested) {
        DiaryTitleInputFocusEffect(state = state.titleState)
    }
    TagAddedResultEffect(
        requestKey = tagAddRequestKey,
        onTagAdded = tagViewModel::add,
    )
    WebAddScreenEffect(
        addedResultRequestKey = addedResultRequestKey,
        effect = addViewModel.effect,
        state = state,
    )

    WebAddScaffold(
        onEvent = { event ->
            when (event) {
                is WebAddScaffoldEvent.ClickNavigateUp -> navigateUp()

                is WebAddScaffoldEvent.ClickAdd ->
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

internal fun WebAddNavKey.initialDetail(): WebDetail = WebDetail.EMPTY.copy(title = initialTitle, url = initialUrl)
