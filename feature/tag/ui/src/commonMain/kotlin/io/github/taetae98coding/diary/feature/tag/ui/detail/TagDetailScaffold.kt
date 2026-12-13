package io.github.taetae98coding.diary.feature.tag.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.compose.core.scaffold.DiaryScaffoldDefaults
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ScreenPreview
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.feature.tag.ui.detail.form.TagDetailFormFloatingActionButton
import io.github.taetae98coding.diary.feature.tag.ui.detail.form.TagDetailFormTab
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeBottomSheetHost
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.TagDetailTab
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.TagDetailTabRow
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.TagDetailTabState
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.rememberTagDetailTabState
import io.github.taetae98coding.diary.feature.tag.ui.form.TagFormState
import io.github.taetae98coding.diary.feature.tag.ui.form.rememberTagDetailFormState
import kotlin.uuid.Uuid

@Composable
internal fun TagDetailScaffold(
    onEvent: (TagDetailScaffoldEvent) -> Unit,
    modifier: Modifier = Modifier,
    uiStateProvider: () -> TagDetailUiState = { TagDetailUiState.Loading },
    state: TagFormState = rememberTagDetailFormState(initialDetail = TagDetail.EMPTY),
    tabState: TagDetailTabState = rememberTagDetailTabState(),
    scopeSheetState: DialogState = rememberDialogState(),
    scopeUiStateProvider: () -> TagDetailScopeUiState = { TagDetailScopeUiState() },
    componentVisibleProvider: () -> TagDetailScaffoldComponentVisible = { TagDetailScaffoldComponentVisible() },
    tabFloatingActionButton: @Composable (TagDetailTab) -> Unit,
    tabContent: @Composable (TagDetailTab) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TagDetailTopBar(
                uiStateProvider = uiStateProvider,
                onEvent = onEvent,
                componentVisibleProvider = componentVisibleProvider,
                isScopeAppliedProvider = { scopeUiStateProvider().isApplied },
            )
        },
        snackbarHost = { SnackbarHost(hostState = state.snackbarHostState) },
        floatingActionButton = { tabFloatingActionButton(tabState.tab) },
        contentWindowInsets = DiaryScaffoldDefaults.contentWindowInsets,
    ) { paddingValues ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            TagDetailTabRow(
                modifier = Modifier.fillMaxWidth(),
                state = tabState,
            )
            TagDetailPager(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1F),
                state = tabState,
                tabContent = tabContent,
            )
        }
    }

    TagDetailScopeBottomSheetHost(
        onSelect = { scope -> onEvent(TagDetailScaffoldEvent.SelectScope(scope = scope)) },
        sheetState = scopeSheetState,
        scopeProvider = { scopeUiStateProvider().scope },
    )
}

private class TagDetailUiStatePreviewParameter : PreviewParameterProvider<TagDetailUiState> {
    override val values: Sequence<TagDetailUiState> =
        sequenceOf(
            TagDetailUiState.Loading,
            TagDetailUiState.Content(
                id = Uuid.NIL,
                detail = TagDetail.EMPTY.copy(title = "태그 제목"),
                isFinished = false,
            ),
        )
}

@ScreenPreview
@Composable
private fun TagDetailScaffoldPreview(
    @PreviewParameter(TagDetailUiStatePreviewParameter::class) uiState: TagDetailUiState,
) {
    val detail = (uiState as? TagDetailUiState.Content)?.detail ?: TagDetail.EMPTY
    val state = rememberTagDetailFormState(initialDetail = detail)

    DiaryTheme {
        TagDetailScaffold(
            onEvent = {},
            uiStateProvider = { uiState },
            state = state,
            tabFloatingActionButton = { TagDetailFormFloatingActionButton(onClick = {}) },
        ) { tab ->
            if (tab == TagDetailTab.DETAIL) {
                TagDetailFormTab(
                    onEvent = {},
                    modifier = Modifier.fillMaxSize(),
                    uiStateProvider = { uiState },
                    state = state,
                )
            }
        }
    }
}
