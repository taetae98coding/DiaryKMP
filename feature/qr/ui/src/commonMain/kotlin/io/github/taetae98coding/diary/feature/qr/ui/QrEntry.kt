@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.qr.ui

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.createSavedStateHandle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.result.LocalResultEventBus
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.compose.core.lifecycle.dropUnlessResumedWithArg
import io.github.taetae98coding.diary.compose.core.result.rememberResultRequestKey
import io.github.taetae98coding.diary.compose.core.scene.LIST_DETAIL_PANE_WIDTH_FRACTION
import io.github.taetae98coding.diary.compose.core.scene.ListDetailPlaceholderStateProvider
import io.github.taetae98coding.diary.compose.core.scene.isPaneVisible
import io.github.taetae98coding.diary.compose.core.share.ContentSharerFactory
import io.github.taetae98coding.diary.compose.permission.rememberPermissionManager
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.domain.tag.EntityTagKind
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.qr.api.QrAddNavKey
import io.github.taetae98coding.diary.feature.qr.api.QrDetailNavKey
import io.github.taetae98coding.diary.feature.qr.api.QrHomeNavKey
import io.github.taetae98coding.diary.feature.qr.api.QrScanNavKey
import io.github.taetae98coding.diary.feature.qr.api.isQrAddOnDetailPane
import io.github.taetae98coding.diary.feature.qr.api.isQrListDetailPane
import io.github.taetae98coding.diary.feature.qr.ui.add.QrAddScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.qr.ui.add.QrAddScreen
import io.github.taetae98coding.diary.feature.qr.ui.detail.QrDetailScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.qr.ui.detail.QrDetailScreen
import io.github.taetae98coding.diary.feature.qr.ui.detail.QrDetailViewModel
import io.github.taetae98coding.diary.feature.qr.ui.detail.action.QrActionLauncherFactory
import io.github.taetae98coding.diary.feature.qr.ui.detail.share.QrCodePngEncoder
import io.github.taetae98coding.diary.feature.qr.ui.home.QrHomeScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.qr.ui.home.QrHomeScreen
import io.github.taetae98coding.diary.feature.qr.ui.scan.QrScanCameraPreviewContent
import io.github.taetae98coding.diary.feature.qr.ui.scan.QrScanScreen
import io.github.taetae98coding.diary.feature.qr.ui.scan.QrScannedResult
import io.github.taetae98coding.diary.feature.qr.ui.scan.QrScanner
import io.github.taetae98coding.diary.feature.qr.ui.scan.QrScannerFactory
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey

internal fun EntryProviderScope<ScreenNavKey>.qrEntry(
    backStack: NavBackStack<ScreenNavKey>,
    cameraPreviewContent: QrScanCameraPreviewContent,
    qrScannerFactory: QrScannerFactory,
    qrActionLauncherFactory: QrActionLauncherFactory,
    contentSharerFactory: ContentSharerFactory,
    qrCodePngEncoder: QrCodePngEncoder,
) {
    qrHomeEntry(backStack = backStack, qrScannerFactory = qrScannerFactory)
    qrAddEntry(backStack = backStack, qrScannerFactory = qrScannerFactory)
    qrDetailEntry(
        backStack = backStack,
        qrScannerFactory = qrScannerFactory,
        qrActionLauncherFactory = qrActionLauncherFactory,
        contentSharerFactory = contentSharerFactory,
        qrCodePngEncoder = qrCodePngEncoder,
    )
    qrScanEntry(backStack = backStack, cameraPreviewContent = cameraPreviewContent)
}

private fun EntryProviderScope<ScreenNavKey>.qrHomeEntry(
    backStack: NavBackStack<ScreenNavKey>,
    qrScannerFactory: QrScannerFactory,
) {
    entry<QrHomeNavKey>(
        clazzContentKey = { QR_HOME_CONTENT_KEY },
        metadata = qrHomeListPaneMetadata(backStack = backStack, qrScannerFactory = qrScannerFactory),
    ) {
        val isDetailPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.Detail)

        QrHomeScreen(
            navigateUp = backStack::navigateUpFromQrHome,
            navigateToAdd = dropUnlessResumed(block = backStack::navigateToQrAddFromHome),
            navigateToDetail = { id -> backStack.navigateToQrDetail(id = id) },
            componentVisibleProvider = { QrHomeScaffoldComponentVisible(isAddButtonVisible = !isDetailPaneVisible || !backStack.isQrAddOnDetailPane()) },
            qrViewModel = metroViewModel(),
            syncViewModel = metroViewModel(),
        )
    }
}

internal const val QR_HOME_CONTENT_KEY: String = "QrHomeNavKey"

internal fun qrHomeListPaneMetadata(
    backStack: NavBackStack<ScreenNavKey>,
    qrScannerFactory: QrScannerFactory,
): Map<String, Any> =
    ListDetailSceneStrategy.listPane(
        sceneKey = QrHomeNavKey,
        detailPlaceholder = {
            ListDetailPlaceholderStateProvider(listContentKey = QR_HOME_CONTENT_KEY) {
                val tagAddRequestKey = rememberResultRequestKey()

                QrAddScreen(
                    isEntryFocusRequested = false,
                    navigateUp = {},
                    scanner = rememberQrScanner(backStack = backStack, qrScannerFactory = qrScannerFactory),
                    navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
                    navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
                    tagAddRequestKey = tagAddRequestKey,
                    permissionManager = rememberPermissionManager(),
                    resultEventBus = LocalResultEventBus.current,
                    componentVisibleProvider = { QrAddScaffoldComponentVisible(isNavigateUpButtonVisible = false) },
                    addViewModel = metroViewModel(),
                    tagViewModel = assistedMetroViewModel<EntityAddTagViewModel, EntityAddTagViewModel.Factory> { extras -> create(initialTagId = null, savedStateHandle = extras.createSavedStateHandle()) },
                )
            }
        },
    ) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)

private fun EntryProviderScope<ScreenNavKey>.qrAddEntry(
    backStack: NavBackStack<ScreenNavKey>,
    qrScannerFactory: QrScannerFactory,
) {
    entry<QrAddNavKey>(
        metadata = { key -> backStack.qrListDetailPaneMetadata(key) },
    ) { key ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = rememberResultRequestKey()

        QrAddScreen(
            isEntryFocusRequested = true,
            navigateUp = backStack::removeLastOrNull,
            scanner = rememberQrScanner(backStack = backStack, qrScannerFactory = qrScannerFactory),
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
            tagAddRequestKey = tagAddRequestKey,
            permissionManager = rememberPermissionManager(),
            resultEventBus = LocalResultEventBus.current,
            componentVisibleProvider = { QrAddScaffoldComponentVisible(isNavigateUpButtonVisible = !isListPaneVisible) },
            addViewModel = metroViewModel(),
            tagViewModel = assistedMetroViewModel<EntityAddTagViewModel, EntityAddTagViewModel.Factory> { extras -> create(initialTagId = key.initialTagId, savedStateHandle = extras.createSavedStateHandle()) },
        )
    }
}

private fun EntryProviderScope<ScreenNavKey>.qrDetailEntry(
    backStack: NavBackStack<ScreenNavKey>,
    qrScannerFactory: QrScannerFactory,
    qrActionLauncherFactory: QrActionLauncherFactory,
    contentSharerFactory: ContentSharerFactory,
    qrCodePngEncoder: QrCodePngEncoder,
) {
    entry<QrDetailNavKey>(
        metadata = { key -> backStack.qrListDetailPaneMetadata(key) },
    ) { key ->
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)
        val tagAddRequestKey = rememberResultRequestKey()

        QrDetailScreen(
            navigateUp = backStack::removeLastOrNull,
            scanner = rememberQrScanner(backStack = backStack, qrScannerFactory = qrScannerFactory),
            navigateToTagAdd = dropUnlessResumed { backStack.add(TagAddNavKey(requestKey = tagAddRequestKey)) },
            navigateToTagDetail = dropUnlessResumedWithArg { id -> backStack.add(TagDetailNavKey(id = id)) },
            tagAddRequestKey = tagAddRequestKey,
            permissionManager = rememberPermissionManager(),
            qrActionLauncherFactory = qrActionLauncherFactory,
            contentSharerFactory = contentSharerFactory,
            qrCodePngEncoder = qrCodePngEncoder,
            resultEventBus = LocalResultEventBus.current,
            componentVisibleProvider = { QrDetailScaffoldComponentVisible(isNavigateUpButtonVisible = !isListPaneVisible) },
            qrViewModel = assistedMetroViewModel<QrDetailViewModel, QrDetailViewModel.Factory> { create(id = key.id) },
            tagViewModel = assistedMetroViewModel<EntityDetailTagViewModel, EntityDetailTagViewModel.Factory> { create(kind = EntityTagKind.QR, entityId = key.id) },
        )
    }
}

private fun EntryProviderScope<ScreenNavKey>.qrScanEntry(
    backStack: NavBackStack<ScreenNavKey>,
    cameraPreviewContent: QrScanCameraPreviewContent,
) {
    entry<QrScanNavKey> {
        val resultEventBus = LocalResultEventBus.current

        QrScanScreen(
            navigateUp = backStack::removeLastOrNull,
            navigateUpWithValue = { value ->
                backStack.navigateUpWithQrScannedValue(
                    resultEventBus = resultEventBus,
                    value = value,
                )
            },
            cameraPreviewContent = cameraPreviewContent,
        )
    }
}

private fun NavBackStack<ScreenNavKey>.qrListDetailPaneMetadata(key: ScreenNavKey): Map<String, Any> =
    if (isQrListDetailPane(key)) {
        ListDetailSceneStrategy.detailPane(sceneKey = QrHomeNavKey) + ListDetailSceneStrategy.preferredPaneSize(width = LIST_DETAIL_PANE_WIDTH_FRACTION)
    } else {
        emptyMap()
    }

@Composable
private fun rememberQrScanner(
    backStack: NavBackStack<ScreenNavKey>,
    qrScannerFactory: QrScannerFactory,
): QrScanner {
    val resultEventBus = LocalResultEventBus.current

    return qrScannerFactory.rememberQrScanner(
        onScanned = { value -> resultEventBus.sendResult(result = QrScannedResult(value = value)) },
        openScanScreen = { backStack.add(QrScanNavKey) },
    )
}
