package io.github.taetae98coding.diary.feature.web.ui.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.interop.nativeViewInputOverlay
import io.github.taetae98coding.diary.compose.core.layout.isCompactWidth
import io.github.taetae98coding.diary.compose.core.scaffold.DiaryScaffoldDefaults
import io.github.taetae98coding.diary.compose.core.shortcut.addShortcut
import io.github.taetae98coding.diary.compose.core.shortcut.submitShortcut
import io.github.taetae98coding.diary.compose.tag.entity.EntityTagInputUiState
import io.github.taetae98coding.diary.compose.tag.entity.EntityTagPickerDialogHost
import io.github.taetae98coding.diary.compose.tag.entity.EntityTagPickerEvent
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ScreenPreview
import io.github.taetae98coding.diary.compose.web.previewWebPage
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.web.trimmed
import io.github.taetae98coding.diary.feature.core.memo.EntityDetailMemoTab
import io.github.taetae98coding.diary.feature.core.tag.EntityTagInputEvent
import io.github.taetae98coding.diary.feature.web.ui.Res
import io.github.taetae98coding.diary.feature.web.ui.detail.page.PreviewWebViewContent
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebDetailPageUiState
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebViewContent
import io.github.taetae98coding.diary.feature.web.ui.detail.tab.WebDetailTab
import io.github.taetae98coding.diary.feature.web.ui.detail.viewmode.WebDetailViewModeBottomSheetHost
import io.github.taetae98coding.diary.feature.web.ui.form.WebFormState
import io.github.taetae98coding.diary.feature.web.ui.form.rememberWebDetailFormState
import io.github.taetae98coding.diary.feature.web.ui.previewWebDetail
import io.github.taetae98coding.diary.feature.web.ui.web_detail_memo_empty_description
import io.github.taetae98coding.diary.feature.web.ui.web_detail_memo_empty_title
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun WebDetailScaffold(
    onEvent: (WebDetailScaffoldEvent) -> Unit,
    onFormEvent: (EntityTagInputEvent) -> Unit,
    onTagPickerEvent: (EntityTagPickerEvent) -> Unit,
    webViewContent: WebViewContent,
    modifier: Modifier = Modifier,
    state: WebDetailScaffoldState = rememberWebDetailScaffoldState(),
    formState: WebFormState = rememberWebDetailFormState(),
    tagPagingItems: LazyPagingItems<Tag> = remember { flowOf(PagingData.empty<Tag>()) }.collectAsLazyPagingItems(),
    uiStateProvider: () -> WebDetailUiState = { WebDetailUiState.Loading },
    pageUiStateProvider: () -> WebDetailPageUiState = { WebDetailPageUiState.Loading },
    tagUiStateProvider: () -> EntityTagInputUiState = { EntityTagInputUiState() },
    memoContent: @Composable () -> Unit,
) {
    val isChanged by remember(formState) {
        derivedStateOf {
            val content = uiStateProvider() as? WebDetailUiState.Content
            content != null && formState.detail.trimmed() != content.detail.trimmed()
        }
    }

    val isCompactWidth = isCompactWidth()

    Scaffold(
        modifier =
            modifier
                .submitShortcut(isEnabledProvider = { isChanged && state.isFormVisible(isCompactWidth) }) { onEvent(WebDetailScaffoldEvent.ClickUpdate) }
                .addShortcut(isEnabledProvider = { state.tab == WebDetailTab.MEMO }) { onEvent(WebDetailScaffoldEvent.ClickMemoAdd) },
        topBar = {
            WebDetailTopBar(
                onEvent = onEvent,
                uiStateProvider = uiStateProvider,
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = formState.snackbarHostState,
                modifier = Modifier.nativeViewInputOverlay(),
            )
        },
        contentWindowInsets = DiaryScaffoldDefaults.contentWindowInsets,
    ) { paddingValues ->
        WebDetailScaffoldContent(
            onEvent = onEvent,
            onFormEvent = onFormEvent,
            webViewContent = webViewContent,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            state = state,
            formState = formState,
            isChangedProvider = { isChanged },
            uiStateProvider = uiStateProvider,
            pageUiStateProvider = pageUiStateProvider,
            tagUiStateProvider = tagUiStateProvider,
            memoContent = memoContent,
        )
    }

    WebDetailViewModeBottomSheetHost(
        onEvent = onEvent,
        state = state,
    )

    EntityTagPickerDialogHost(
        dialogState = formState.tagPickerDialogState,
        onEvent = onTagPickerEvent,
        tagPagingItems = tagPagingItems,
        uiStateProvider = tagUiStateProvider,
    )
}

@ScreenPreview
@Composable
private fun WebDetailScaffoldPreview() {
    DiaryTheme {
        WebDetailScaffold(
            onEvent = {},
            onFormEvent = {},
            onTagPickerEvent = {},
            webViewContent = PreviewWebViewContent,
            formState = rememberWebDetailFormState(initialDetail = previewWebDetail()),
            uiStateProvider = { WebDetailUiState.Content(id = Uuid.NIL, detail = previewWebDetail()) },
            pageUiStateProvider = { WebDetailPageUiState.Content(page = previewWebPage()) },
        ) {
            EntityDetailMemoTab(emptyTitle = stringResource(Res.string.web_detail_memo_empty_title), emptyDescription = stringResource(Res.string.web_detail_memo_empty_description), onEvent = {}, onMemoListEvent = {}, modifier = Modifier.fillMaxSize())
        }
    }
}
