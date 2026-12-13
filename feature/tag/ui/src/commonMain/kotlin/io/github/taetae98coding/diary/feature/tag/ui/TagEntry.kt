@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.tag.ui

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.createSavedStateHandle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.compose.core.lifecycle.dropUnlessResumedWithArg
import io.github.taetae98coding.diary.compose.core.result.rememberResultRequestKey
import io.github.taetae98coding.diary.compose.core.scene.BottomSheetSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.LIST_DETAIL_PANE_WIDTH_FRACTION
import io.github.taetae98coding.diary.compose.core.scene.ListDetailPlaceholderStateProvider
import io.github.taetae98coding.diary.compose.core.scene.isPaneVisible
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.feature.checklist.api.ChecklistDetailNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactDetailNavKey
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListDetailPlaceholder
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListScreen
import io.github.taetae98coding.diary.feature.dday.api.DDayDetailNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoDetailNavKey
import io.github.taetae98coding.diary.feature.memo.api.navigateToMemoDetail
import io.github.taetae98coding.diary.feature.place.api.PlaceDetailNavKey
import io.github.taetae98coding.diary.feature.playlist.api.MusicDetailNavKey
import io.github.taetae98coding.diary.feature.qr.api.QrDetailNavKey
import io.github.taetae98coding.diary.feature.routine.api.RoutineDetailNavKey
import io.github.taetae98coding.diary.feature.search.api.SearchHomeNavKey
import io.github.taetae98coding.diary.feature.search.api.SearchHomeType
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagFinishedListNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagHomeFilterNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagHomeNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagRoutineFinishedListNavKey
import io.github.taetae98coding.diary.feature.tag.ui.add.TagAddScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.tag.ui.add.TagAddScreen
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScreen
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.rememberTagDetailScopeViewModelKey
import io.github.taetae98coding.diary.feature.tag.ui.finished.TagFinishedListScreen
import io.github.taetae98coding.diary.feature.tag.ui.home.ScrollToFirstTagOnReselectEffect
import io.github.taetae98coding.diary.feature.tag.ui.home.TagHomeScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.tag.ui.home.TagHomeScreen
import io.github.taetae98coding.diary.feature.tag.ui.home.filter.TagHomeFilterContent
import io.github.taetae98coding.diary.feature.tag.ui.memo.finished.TagMemoFinishedListViewModel
import io.github.taetae98coding.diary.feature.web.api.WebDetailNavKey
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource

internal fun EntryProviderScope<ScreenNavKey>.tagEntry(
    backStack: NavBackStack<ScreenNavKey>,
    homeReselectEvent: Flow<Unit>,
) {
    tagHomeEntry(
        backStack = backStack,
        homeReselectEvent = homeReselectEvent,
    )
    tagHomeFilterEntry()
    tagFinishedListEntry(backStack = backStack)
    tagAddEntry(backStack = backStack)
    tagDetailEntry(backStack = backStack)
    tagMemoFinishedListEntry(backStack = backStack)
    tagRoutineFinishedListEntry(backStack = backStack)
}

private fun EntryProviderScope<ScreenNavKey>.tagHomeEntry(
    backStack: NavBackStack<ScreenNavKey>,
    homeReselectEvent: Flow<Unit>,
) {
    entry<TagHomeNavKey>(
        clazzContentKey = { TAG_HOME_CONTENT_KEY },
        metadata = tagHomeListPaneMetadata(backStack = backStack),
    ) {
        val isDetailPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.Detail)
        val gridState = rememberLazyGridState()

        ScrollToFirstTagOnReselectEffect(
            reselectEvent = homeReselectEvent,
            gridState = gridState,
        )
        TagHomeScreen(
            navigateToAdd = dropUnlessResumed { backStack.navigateToTagAdd() },
            navigateToDetail = { id -> backStack.navigateToTagDetail(id) },
            navigateToFilter =
                dropUnlessResumed {
                    backStack.add(TagHomeFilterNavKey)
                },
            navigateToFinishedList =
                dropUnlessResumed {
                    backStack.add(TagFinishedListNavKey)
                },
            navigateToSearch =
                dropUnlessResumed {
                    backStack.add(SearchHomeNavKey(initialType = SearchHomeType.TAG))
                },
            componentVisibleProvider = {
                val isAddPaneVisible = isDetailPaneVisible && !backStack.isTagDetailOnDetailPane()

                TagHomeScaffoldComponentVisible(isAddButtonVisible = !isAddPaneVisible)
            },
            gridState = gridState,
            tagViewModel = assistedMetroViewModel(),
            syncViewModel = metroViewModel(),
        )
    }
}

internal const val TAG_HOME_CONTENT_KEY: String = "TagHomeNavKey"

internal fun tagHomeListPaneMetadata(backStack: NavBackStack<ScreenNavKey>): Map<String, Any> =
    ListDetailSceneStrategy.listPane(
        sceneKey = TagHomeNavKey,
        detailPlaceholder = {
            ListDetailPlaceholderStateProvider(listContentKey = TAG_HOME_CONTENT_KEY) {
                TagAddDetailPlaceholder(backStack = backStack)
            }
        },
    ) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)

@Composable
private fun TagAddDetailPlaceholder(backStack: NavBackStack<ScreenNavKey>) {
    val tagAddRequestKey = rememberResultRequestKey()

    TagAddScreen(
        isEntryFocusRequested = false,
        navigateUp = {},
        navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
        navigateToDetail = { id -> backStack.navigateToTagDetail(id) },
        addedResultRequestKey = null,
        tagAddRequestKey = tagAddRequestKey,
        componentVisibleProvider = { TagAddScaffoldComponentVisible(isNavigateUpButtonVisible = false) },
        addViewModel = metroViewModel(),
        linkViewModel = assistedMetroViewModel(),
    )
}

private fun EntryProviderScope<ScreenNavKey>.tagHomeFilterEntry() {
    entry<TagHomeFilterNavKey>(
        metadata = BottomSheetSceneStrategy.bottomSheet(),
    ) {
        TagHomeFilterContent()
    }
}

private fun EntryProviderScope<ScreenNavKey>.tagFinishedListEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<TagFinishedListNavKey>(
        metadata = tagFinishedListPaneMetadata(),
    ) {
        TagFinishedListScreen(
            navigateUp = backStack::navigateUpFromTagFinishedList,
            navigateToDetail = { id -> backStack.navigateToTagDetail(id) },
            tagViewModel = assistedMetroViewModel(),
            syncViewModel = metroViewModel(),
        )
    }
}

private fun EntryProviderScope<ScreenNavKey>.tagAddEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<TagAddNavKey>(
        metadata = { key -> backStack.tagListDetailPaneMetadata(key) },
    ) { key ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = rememberResultRequestKey()

        TagAddScreen(
            isEntryFocusRequested = true,
            navigateUp = { backStack.removeLastOrNull() },
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id)) },
            addedResultRequestKey = key.requestKey,
            tagAddRequestKey = tagAddRequestKey,
            componentVisibleProvider = { TagAddScaffoldComponentVisible(isNavigateUpButtonVisible = !isListPaneVisible) },
            addViewModel = metroViewModel(),
            linkViewModel = assistedMetroViewModel(),
        )
    }
}

private fun EntryProviderScope<ScreenNavKey>.tagDetailEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<TagDetailNavKey>(
        clazzContentKey = { key -> backStack.tagDetailContentKey(key) },
        metadata = { key -> backStack.tagListDetailPaneMetadata(key) },
    ) { navKey ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = key(navKey.id) { rememberResultRequestKey() }

        TagDetailScreen(
            navigateUp = { backStack.removeLastOrNull() },
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id)) },
            navigateToMemoAdd = dropUnlessResumed { backStack.add(MemoAddNavKey(primaryTagId = navKey.id)) },
            navigateToMemoDetail = dropUnlessResumedWithArg { id -> backStack.add(MemoDetailNavKey(id = id)) },
            navigateToMemoFinishedList = dropUnlessResumed { backStack.add(TagMemoFinishedListNavKey(tagId = navKey.id)) },
            navigateToWebAdd = dropUnlessResumed { backStack.navigateToWebAddFromTagDetail(tagId = navKey.id) },
            navigateToWebDetail = dropUnlessResumedWithArg { id -> backStack.add(WebDetailNavKey(id = id)) },
            navigateToPlaceAdd = dropUnlessResumedWithArg { coordinate -> backStack.navigateToPlaceAddFromTagDetail(tagId = navKey.id, coordinate = coordinate) },
            navigateToPlaceDetail = dropUnlessResumedWithArg { id -> backStack.add(PlaceDetailNavKey(id = id)) },
            navigateToContactAdd = dropUnlessResumed { backStack.navigateToContactAddFromTagDetail(tagId = navKey.id) },
            navigateToContactDetail = dropUnlessResumedWithArg { id -> backStack.add(ContactDetailNavKey(id = id)) },
            navigateToChecklistAdd = dropUnlessResumed { backStack.navigateToChecklistAddFromTagDetail(tagId = navKey.id) },
            navigateToChecklistDetail = dropUnlessResumedWithArg { id -> backStack.add(ChecklistDetailNavKey(id = id)) },
            navigateToMusicAdd = dropUnlessResumed { backStack.navigateToMusicAddFromTagDetail(tagId = navKey.id) },
            navigateToMusicDetail = dropUnlessResumedWithArg { id -> backStack.add(MusicDetailNavKey(id = id)) },
            navigateToQrAdd = dropUnlessResumed { backStack.navigateToQrAddFromTagDetail(tagId = navKey.id) },
            navigateToQrDetail = dropUnlessResumedWithArg { id -> backStack.add(QrDetailNavKey(id = id)) },
            navigateToDDayAdd = dropUnlessResumed { backStack.navigateToDDayAddFromTagDetail(tagId = navKey.id) },
            navigateToDDayDetail = dropUnlessResumedWithArg { id -> backStack.add(DDayDetailNavKey(id = id)) },
            navigateToRoutineAdd = dropUnlessResumed { backStack.navigateToRoutineAddFromTagDetail(tagId = navKey.id) },
            navigateToRoutineDetail = dropUnlessResumedWithArg { id -> backStack.add(RoutineDetailNavKey(id = id, isStandalone = true)) },
            navigateToRoutineFinishedList = dropUnlessResumed { backStack.add(TagRoutineFinishedListNavKey(tagId = navKey.id)) },
            id = navKey.id,
            tagAddRequestKey = tagAddRequestKey,
            componentVisibleProvider = { backStack.tagDetailScaffoldComponentVisible(key = navKey, isListPaneVisible = isListPaneVisible) },
            // 목록에서 다른 태그를 고르면 같은 화면이 대상만 바꿔 이어지므로, 대상마다 따로 ViewModel을 둔다.
            detailViewModel = assistedMetroViewModel<TagDetailViewModel, TagDetailViewModel.Factory>(key = "TagDetailViewModel:${navKey.id}") { create(id = navKey.id) },
            scopeViewModel = assistedMetroViewModel<TagDetailScopeViewModel>(key = rememberTagDetailScopeViewModelKey(id = navKey.id)),
            placeMapViewModel = metroViewModel(),
        )
    }
}

private fun EntryProviderScope<ScreenNavKey>.tagMemoFinishedListEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<TagMemoFinishedListNavKey>(
        metadata = ::tagMemoFinishedListPaneMetadata,
    ) { key ->
        EntityMemoFinishedListScreen(
            navigateUp = backStack::navigateUpFromTagMemoFinishedList,
            navigateToMemoDetail = backStack::navigateToMemoDetail,
            emptyTitle = stringResource(Res.string.tag_memo_finished_list_empty_title),
            memoViewModel = assistedMetroViewModel<TagMemoFinishedListViewModel, TagMemoFinishedListViewModel.Factory> { extras -> create(tagId = key.tagId, savedStateHandle = extras.createSavedStateHandle()) },
            syncViewModel = metroViewModel(),
        )
    }
}

internal fun tagMemoFinishedListPaneMetadata(key: TagMemoFinishedListNavKey): Map<String, Any> =
    ListDetailSceneStrategy.listPane(
        sceneKey = key,
        detailPlaceholder = { EntityMemoFinishedListDetailPlaceholder() },
    ) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)

private fun NavBackStack<ScreenNavKey>.tagListDetailPaneMetadata(key: ScreenNavKey): Map<String, Any> {
    val sceneKey = tagDetailPaneSceneKey(key) ?: return emptyMap()

    return ListDetailSceneStrategy.detailPane(sceneKey = sceneKey) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)
}
