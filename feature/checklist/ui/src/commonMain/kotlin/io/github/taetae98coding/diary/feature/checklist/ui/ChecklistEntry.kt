@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.checklist.ui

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
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.domain.tag.EntityTagKind
import io.github.taetae98coding.diary.feature.checklist.api.ChecklistAddNavKey
import io.github.taetae98coding.diary.feature.checklist.api.ChecklistDetailNavKey
import io.github.taetae98coding.diary.feature.checklist.api.ChecklistHomeNavKey
import io.github.taetae98coding.diary.feature.checklist.api.isChecklistAddOnDetailPane
import io.github.taetae98coding.diary.feature.checklist.api.isChecklistListDetailPane
import io.github.taetae98coding.diary.feature.checklist.ui.add.ChecklistAddScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.checklist.ui.add.ChecklistAddScreen
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailItemViewModel
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailScreen
import io.github.taetae98coding.diary.feature.checklist.ui.detail.ChecklistDetailViewModel
import io.github.taetae98coding.diary.feature.checklist.ui.home.ChecklistHomeScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.checklist.ui.home.ChecklistHomeScreen
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey

internal fun EntryProviderScope<ScreenNavKey>.checklistEntry(backStack: NavBackStack<ScreenNavKey>) {
    checklistHomeEntry(backStack = backStack)
    checklistAddEntry(backStack = backStack)
    checklistDetailEntry(backStack = backStack)
}

private fun EntryProviderScope<ScreenNavKey>.checklistHomeEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<ChecklistHomeNavKey>(
        clazzContentKey = { CHECKLIST_HOME_CONTENT_KEY },
        metadata = checklistHomeListPaneMetadata(backStack = backStack),
    ) {
        val isDetailPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.Detail)

        ChecklistHomeScreen(
            navigateUp = backStack::navigateUpFromChecklistHome,
            navigateToAdd = dropUnlessResumed(block = backStack::navigateToChecklistAddFromHome),
            navigateToDetail = { id -> backStack.navigateToChecklistDetail(id = id) },
            componentVisibleProvider = { ChecklistHomeScaffoldComponentVisible(isAddButtonVisible = !isDetailPaneVisible || !backStack.isChecklistAddOnDetailPane()) },
            checklistViewModel = metroViewModel(),
            syncViewModel = metroViewModel(),
        )
    }
}

internal const val CHECKLIST_HOME_CONTENT_KEY: String = "ChecklistHomeNavKey"

internal fun checklistHomeListPaneMetadata(backStack: NavBackStack<ScreenNavKey>): Map<String, Any> =
    ListDetailSceneStrategy.listPane(
        sceneKey = ChecklistHomeNavKey,
        detailPlaceholder = {
            ListDetailPlaceholderStateProvider(listContentKey = CHECKLIST_HOME_CONTENT_KEY) {
                val tagAddRequestKey = rememberResultRequestKey()

                ChecklistAddScreen(
                    isEntryFocusRequested = false,
                    navigateUp = {},
                    navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
                    navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
                    tagAddRequestKey = tagAddRequestKey,
                    componentVisibleProvider = { ChecklistAddScaffoldComponentVisible(isNavigateUpButtonVisible = false) },
                    addViewModel = metroViewModel(),
                    tagViewModel = assistedMetroViewModel<EntityAddTagViewModel, EntityAddTagViewModel.Factory> { extras -> create(initialTagId = null, savedStateHandle = extras.createSavedStateHandle()) },
                )
            }
        },
    ) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)

private fun EntryProviderScope<ScreenNavKey>.checklistAddEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<ChecklistAddNavKey>(
        metadata = { key -> backStack.checklistListDetailPaneMetadata(key) },
    ) { key ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = rememberResultRequestKey()

        ChecklistAddScreen(
            isEntryFocusRequested = true,
            navigateUp = backStack::removeLastOrNull,
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
            tagAddRequestKey = tagAddRequestKey,
            componentVisibleProvider = { ChecklistAddScaffoldComponentVisible(isNavigateUpButtonVisible = !isListPaneVisible) },
            addViewModel = metroViewModel(),
            tagViewModel = assistedMetroViewModel<EntityAddTagViewModel, EntityAddTagViewModel.Factory> { extras -> create(initialTagId = key.initialTagId, savedStateHandle = extras.createSavedStateHandle()) },
        )
    }
}

private fun EntryProviderScope<ScreenNavKey>.checklistDetailEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<ChecklistDetailNavKey>(
        metadata = { key -> backStack.checklistListDetailPaneMetadata(key) },
    ) { key ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = rememberResultRequestKey()

        ChecklistDetailScreen(
            navigateUp = backStack::removeLastOrNull,
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
            tagAddRequestKey = tagAddRequestKey,
            componentVisibleProvider = { ChecklistDetailScaffoldComponentVisible(isNavigateUpButtonVisible = !isListPaneVisible) },
            checklistViewModel = assistedMetroViewModel<ChecklistDetailViewModel, ChecklistDetailViewModel.Factory> { create(id = key.id) },
            itemViewModel = assistedMetroViewModel<ChecklistDetailItemViewModel, ChecklistDetailItemViewModel.Factory> { extras -> create(checklistId = key.id, savedStateHandle = extras.createSavedStateHandle()) },
            tagViewModel = assistedMetroViewModel<EntityDetailTagViewModel, EntityDetailTagViewModel.Factory> { create(kind = EntityTagKind.CHECKLIST, entityId = key.id) },
        )
    }
}

private fun NavBackStack<ScreenNavKey>.checklistListDetailPaneMetadata(key: ScreenNavKey): Map<String, Any> =
    if (isChecklistListDetailPane(key)) {
        ListDetailSceneStrategy.detailPane(sceneKey = ChecklistHomeNavKey) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)
    } else {
        emptyMap()
    }
