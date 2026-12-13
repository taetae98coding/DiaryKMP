@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.contact.ui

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
import io.github.taetae98coding.diary.core.model.contact.ContactDetail
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.domain.tag.EntityTagKind
import io.github.taetae98coding.diary.feature.contact.api.ContactAddNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactDetailNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactHomeNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.contact.api.isContactAddOnDetailPane
import io.github.taetae98coding.diary.feature.contact.api.isContactListDetailPane
import io.github.taetae98coding.diary.feature.contact.ui.add.ContactAddScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.contact.ui.add.ContactAddScreen
import io.github.taetae98coding.diary.feature.contact.ui.add.initialDetail
import io.github.taetae98coding.diary.feature.contact.ui.contact_memo_finished_list_empty_title
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailScreen
import io.github.taetae98coding.diary.feature.contact.ui.detail.ContactDetailViewModel
import io.github.taetae98coding.diary.feature.contact.ui.home.ContactHomeScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.contact.ui.home.ContactHomeScreen
import io.github.taetae98coding.diary.feature.contact.ui.home.ContactHomeViewModel
import io.github.taetae98coding.diary.feature.contact.ui.memo.finished.ContactMemoFinishedListViewModel
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListDetailPlaceholder
import io.github.taetae98coding.diary.feature.core.memo.finished.EntityMemoFinishedListScreen
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoDetailNavKey
import io.github.taetae98coding.diary.feature.memo.api.navigateToMemoDetail
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey
import org.jetbrains.compose.resources.stringResource

internal fun EntryProviderScope<ScreenNavKey>.contactEntry(
    backStack: NavBackStack<ScreenNavKey>,
    contentSharerFactory: ContentSharerFactory,
) {
    contactHomeEntry(backStack = backStack)
    contactAddEntry(backStack = backStack)
    contactDetailEntry(backStack = backStack, contentSharerFactory = contentSharerFactory)
    contactMemoFinishedListEntry(backStack = backStack)
}

internal fun EntryProviderScope<ScreenNavKey>.contactHomeEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<ContactHomeNavKey>(
        clazzContentKey = { CONTACT_HOME_CONTENT_KEY },
        metadata = contactHomeListPaneMetadata(backStack = backStack),
    ) {
        val isDetailPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.Detail)

        ContactHomeScreen(
            navigateUp = backStack::navigateUpFromContactHome,
            navigateToAdd = dropUnlessResumed(block = backStack::navigateToContactAddFromHome),
            navigateToDetail = { id -> backStack.navigateToContactDetail(id) },
            componentVisibleProvider = { ContactHomeScaffoldComponentVisible(isAddButtonVisible = !isDetailPaneVisible || !backStack.isContactAddOnDetailPane()) },
            contactViewModel = assistedMetroViewModel<ContactHomeViewModel>(),
            syncViewModel = metroViewModel(),
        )
    }
}

internal const val CONTACT_HOME_CONTENT_KEY: String = "ContactHomeNavKey"

internal fun contactHomeListPaneMetadata(backStack: NavBackStack<ScreenNavKey>): Map<String, Any> =
    ListDetailSceneStrategy.listPane(
        sceneKey = ContactHomeNavKey,
        detailPlaceholder = {
            ListDetailPlaceholderStateProvider(listContentKey = CONTACT_HOME_CONTENT_KEY) {
                val tagAddRequestKey = rememberResultRequestKey()

                ContactAddScreen(
                    navigateUp = {},
                    navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
                    navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
                    tagAddRequestKey = tagAddRequestKey,
                    addedResultRequestKey = null,
                    initialDetail = ContactDetail.EMPTY,
                    componentVisibleProvider = { ContactAddScaffoldComponentVisible(isNavigateUpButtonVisible = false) },
                    isEntryFocusRequested = false,
                    addViewModel = metroViewModel(),
                    tagViewModel = assistedMetroViewModel<EntityAddTagViewModel, EntityAddTagViewModel.Factory> { extras -> create(initialTagId = null, savedStateHandle = extras.createSavedStateHandle()) },
                )
            }
        },
    ) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)

internal fun EntryProviderScope<ScreenNavKey>.contactAddEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<ContactAddNavKey>(
        metadata = { key -> backStack.contactListDetailPaneMetadata(key) },
    ) { key ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = rememberResultRequestKey()

        ContactAddScreen(
            navigateUp = backStack::removeLastOrNull,
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
            tagAddRequestKey = tagAddRequestKey,
            addedResultRequestKey = key.requestKey,
            initialDetail = key.initialDetail(),
            componentVisibleProvider = { ContactAddScaffoldComponentVisible(isNavigateUpButtonVisible = !isListPaneVisible) },
            isEntryFocusRequested = true,
            addViewModel = metroViewModel(),
            tagViewModel = assistedMetroViewModel<EntityAddTagViewModel, EntityAddTagViewModel.Factory> { extras -> create(initialTagId = key.initialTagId, savedStateHandle = extras.createSavedStateHandle()) },
        )
    }
}

internal fun EntryProviderScope<ScreenNavKey>.contactDetailEntry(
    backStack: NavBackStack<ScreenNavKey>,
    contentSharerFactory: ContentSharerFactory,
) {
    entry<ContactDetailNavKey>(
        metadata = { key -> backStack.contactListDetailPaneMetadata(key) },
    ) { key ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = rememberResultRequestKey()

        ContactDetailScreen(
            navigateUp = backStack::removeLastOrNull,
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
            navigateToMemoAdd = dropUnlessResumed { backStack.add(MemoAddNavKey(initialContactId = key.id)) },
            navigateToMemoDetail = dropUnlessResumedWithArg { id -> backStack.add(MemoDetailNavKey(id = id)) },
            navigateToMemoFinishedList = dropUnlessResumed { backStack.add(ContactMemoFinishedListNavKey(contactId = key.id)) },
            id = key.id,
            tagAddRequestKey = tagAddRequestKey,
            componentVisibleProvider = { ContactDetailScaffoldComponentVisible(isNavigateUpButtonVisible = !isListPaneVisible) },
            contactViewModel = assistedMetroViewModel<ContactDetailViewModel, ContactDetailViewModel.Factory> { create(id = key.id) },
            tagViewModel = assistedMetroViewModel<EntityDetailTagViewModel, EntityDetailTagViewModel.Factory> { create(kind = EntityTagKind.CONTACT, entityId = key.id) },
            contentSharerFactory = contentSharerFactory,
        )
    }
}

private fun NavBackStack<ScreenNavKey>.contactListDetailPaneMetadata(key: ScreenNavKey): Map<String, Any> =
    if (isContactListDetailPane(key)) {
        ListDetailSceneStrategy.detailPane(sceneKey = ContactHomeNavKey) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)
    } else {
        emptyMap()
    }

private fun EntryProviderScope<ScreenNavKey>.contactMemoFinishedListEntry(backStack: NavBackStack<ScreenNavKey>) {
    entry<ContactMemoFinishedListNavKey>(
        metadata = ::contactMemoFinishedListPaneMetadata,
    ) { key ->
        EntityMemoFinishedListScreen(
            navigateUp = backStack::navigateUpFromContactMemoFinishedList,
            navigateToMemoDetail = backStack::navigateToMemoDetail,
            emptyTitle = stringResource(Res.string.contact_memo_finished_list_empty_title),
            memoViewModel = assistedMetroViewModel<ContactMemoFinishedListViewModel, ContactMemoFinishedListViewModel.Factory> { extras -> create(contactId = key.contactId, savedStateHandle = extras.createSavedStateHandle()) },
            syncViewModel = metroViewModel(),
        )
    }
}

internal fun contactMemoFinishedListPaneMetadata(key: ContactMemoFinishedListNavKey): Map<String, Any> =
    ListDetailSceneStrategy.listPane(
        sceneKey = key,
        detailPlaceholder = { EntityMemoFinishedListDetailPlaceholder() },
    ) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)

internal fun NavBackStack<ScreenNavKey>.navigateUpFromContactMemoFinishedList() {
    val index = indexOfLast { key -> key is ContactMemoFinishedListNavKey }
    if (index < 0) return

    while (size > index) {
        removeLastOrNull()
    }
}
