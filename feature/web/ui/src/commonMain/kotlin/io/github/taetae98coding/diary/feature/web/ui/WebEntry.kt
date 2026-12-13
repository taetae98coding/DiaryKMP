@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.web.ui

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.createSavedStateHandle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.compose.core.lifecycle.dropUnlessResumedWithArg
import io.github.taetae98coding.diary.compose.core.result.rememberResultRequestKey
import io.github.taetae98coding.diary.compose.core.scene.LIST_DETAIL_PANE_WIDTH_FRACTION
import io.github.taetae98coding.diary.compose.core.scene.ListDetailPlaceholderStateProvider
import io.github.taetae98coding.diary.compose.core.scene.isPaneVisible
import io.github.taetae98coding.diary.compose.core.share.ContentSharerFactory
import io.github.taetae98coding.diary.core.model.web.WebDetail
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.domain.tag.EntityTagKind
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListDetailPlaceholder
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListScreen
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoDetailNavKey
import io.github.taetae98coding.diary.feature.memo.api.navigateToMemoDetail
import io.github.taetae98coding.diary.feature.search.api.SearchHomeNavKey
import io.github.taetae98coding.diary.feature.search.api.SearchHomeType
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey
import io.github.taetae98coding.diary.feature.web.api.WebAddNavKey
import io.github.taetae98coding.diary.feature.web.api.WebDetailNavKey
import io.github.taetae98coding.diary.feature.web.api.WebHomeNavKey
import io.github.taetae98coding.diary.feature.web.api.WebMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.web.api.isWebListDetailPane
import io.github.taetae98coding.diary.feature.web.ui.add.WebAddScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.web.ui.add.WebAddScreen
import io.github.taetae98coding.diary.feature.web.ui.add.initialDetail
import io.github.taetae98coding.diary.feature.web.ui.detail.WebDetailScreen
import io.github.taetae98coding.diary.feature.web.ui.detail.WebDetailViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebDetailPageViewModel
import io.github.taetae98coding.diary.feature.web.ui.detail.page.WebViewContent
import io.github.taetae98coding.diary.feature.web.ui.home.WebHomeScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.web.ui.home.WebHomeScreen
import io.github.taetae98coding.diary.feature.web.ui.memo.finished.WebMemoFinishedListViewModel
import io.github.taetae98coding.diary.feature.web.ui.web_memo_finished_list_empty_title
import org.jetbrains.compose.resources.stringResource

internal fun EntryProviderScope<ScreenNavKey>.webEntry(
    backStack: NavBackStack<ScreenNavKey>,
    contentSharerFactory: ContentSharerFactory,
    webViewContent: WebViewContent,
) {
    webHomeEntry(backStack = backStack)
    webAddEntry(backStack = backStack)
    webDetailEntry(backStack = backStack, contentSharerFactory = contentSharerFactory, webViewContent = webViewContent)
    webMemoFinishedListEntry(backStack = backStack)
}

private fun EntryProviderScope<ScreenNavKey>.webHomeEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<WebHomeNavKey>(
        clazzContentKey = { WEB_HOME_CONTENT_KEY },
        metadata = webHomeListPaneMetadata(backStack = backStack),
    ) {
        val isDetailPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.Detail)

        WebHomeScreen(
            navigateUp = backStack::removeLastOrNull,
            navigateToSearch = dropUnlessResumed { backStack.add(SearchHomeNavKey(initialType = SearchHomeType.WEB)) },
            navigateToAdd = dropUnlessResumed(block = backStack::navigateToWebAddFromHome),
            navigateToDetail = dropUnlessResumedWithArg { id -> backStack.add(WebDetailNavKey(id = id)) },
            componentVisibleProvider = { WebHomeScaffoldComponentVisible(isAddButtonVisible = !isDetailPaneVisible) },
            webViewModel = assistedMetroViewModel(),
            syncViewModel = metroViewModel(),
        )
    }
}

internal const val WEB_HOME_CONTENT_KEY: String = "WebHomeNavKey"

internal fun webHomeListPaneMetadata(backStack: NavBackStack<ScreenNavKey>): Map<String, Any> =
    ListDetailSceneStrategy.listPane(
        sceneKey = WebHomeNavKey,
        detailPlaceholder = {
            ListDetailPlaceholderStateProvider(listContentKey = WEB_HOME_CONTENT_KEY) {
                val tagAddRequestKey = rememberResultRequestKey()

                WebAddScreen(
                    navigateUp = {},
                    navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
                    navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
                    tagAddRequestKey = tagAddRequestKey,
                    addedResultRequestKey = null,
                    initialDetail = WebDetail.EMPTY,
                    componentVisibleProvider = { WebAddScaffoldComponentVisible(isNavigateUpButtonVisible = false) },
                    isEntryFocusRequested = false,
                    addViewModel = metroViewModel(),
                    tagViewModel = assistedMetroViewModel<EntityAddTagViewModel, EntityAddTagViewModel.Factory> { extras -> create(initialTagId = null, savedStateHandle = extras.createSavedStateHandle()) },
                )
            }
        },
    ) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)

private fun EntryProviderScope<ScreenNavKey>.webAddEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<WebAddNavKey>(
        metadata = { key -> backStack.webListDetailPaneMetadata(key) },
    ) { key ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = rememberResultRequestKey()

        WebAddScreen(
            navigateUp = backStack::removeLastOrNull,
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
            tagAddRequestKey = tagAddRequestKey,
            addedResultRequestKey = key.requestKey,
            initialDetail = key.initialDetail(),
            componentVisibleProvider = { WebAddScaffoldComponentVisible(isNavigateUpButtonVisible = !isListPaneVisible) },
            isEntryFocusRequested = true,
            addViewModel = metroViewModel(),
            tagViewModel = assistedMetroViewModel<EntityAddTagViewModel, EntityAddTagViewModel.Factory> { extras -> create(initialTagId = key.initialTagId, savedStateHandle = extras.createSavedStateHandle()) },
        )
    }
}

private fun EntryProviderScope<ScreenNavKey>.webDetailEntry(
    backStack: NavBackStack<ScreenNavKey>,
    contentSharerFactory: ContentSharerFactory,
    webViewContent: WebViewContent,
) {
    entry<WebDetailNavKey> { key ->
        val tagAddRequestKey = rememberResultRequestKey()

        WebDetailScreen(
            navigateUp = backStack::removeLastOrNull,
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
            navigateToMemoAdd = dropUnlessResumed { backStack.add(MemoAddNavKey(initialWebId = key.id)) },
            navigateToMemoDetail = dropUnlessResumedWithArg { id -> backStack.add(MemoDetailNavKey(id = id)) },
            navigateToMemoFinishedList = dropUnlessResumed { backStack.add(WebMemoFinishedListNavKey(webId = key.id)) },
            id = key.id,
            tagAddRequestKey = tagAddRequestKey,
            webViewModel = assistedMetroViewModel<WebDetailViewModel, WebDetailViewModel.Factory> { create(id = key.id) },
            pageViewModel = assistedMetroViewModel<WebDetailPageViewModel, WebDetailPageViewModel.Factory> { create(id = key.id) },
            tagViewModel = assistedMetroViewModel<EntityDetailTagViewModel, EntityDetailTagViewModel.Factory> { create(kind = EntityTagKind.WEB, entityId = key.id) },
            contentSharerFactory = contentSharerFactory,
            webViewContent = webViewContent,
        )
    }
}

private fun NavBackStack<ScreenNavKey>.webListDetailPaneMetadata(key: ScreenNavKey): Map<String, Any> =
    if (isWebListDetailPane(key)) {
        ListDetailSceneStrategy.detailPane(sceneKey = WebHomeNavKey) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)
    } else {
        emptyMap()
    }

private fun EntryProviderScope<ScreenNavKey>.webMemoFinishedListEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<WebMemoFinishedListNavKey>(
        metadata = ::webMemoFinishedListPaneMetadata,
    ) { key ->
        EntityMemoFinishedListScreen(
            navigateUp = backStack::navigateUpFromWebMemoFinishedList,
            navigateToMemoDetail = backStack::navigateToMemoDetail,
            emptyTitle = stringResource(Res.string.web_memo_finished_list_empty_title),
            memoViewModel = assistedMetroViewModel<WebMemoFinishedListViewModel, WebMemoFinishedListViewModel.Factory> { extras -> create(webId = key.webId, savedStateHandle = extras.createSavedStateHandle()) },
            syncViewModel = metroViewModel(),
        )
    }
}

internal fun webMemoFinishedListPaneMetadata(key: WebMemoFinishedListNavKey): Map<String, Any> =
    ListDetailSceneStrategy.listPane(
        sceneKey = key,
        detailPlaceholder = { EntityMemoFinishedListDetailPlaceholder() },
    ) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)

internal fun NavBackStack<ScreenNavKey>.navigateUpFromWebMemoFinishedList() {
    val index = indexOfLast { key -> key is WebMemoFinishedListNavKey }
    if (index < 0) return

    while (size > index) {
        removeLastOrNull()
    }
}
