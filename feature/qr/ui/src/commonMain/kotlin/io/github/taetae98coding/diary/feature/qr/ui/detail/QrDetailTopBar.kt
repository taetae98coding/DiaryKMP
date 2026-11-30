package io.github.taetae98coding.diary.feature.qr.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import io.github.taetae98coding.diary.compose.core.appbar.DiaryTopBar
import io.github.taetae98coding.diary.compose.core.appbar.DiaryTopBarMenuItem
import io.github.taetae98coding.diary.compose.core.share.shareMenuItem
import io.github.taetae98coding.diary.compose.icon.Delete
import io.github.taetae98coding.diary.compose.icon.DiaryIcons
import io.github.taetae98coding.diary.compose.icon.QrCodeScanner
import io.github.taetae98coding.diary.compose.icon.Undo
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ComponentPreview
import io.github.taetae98coding.diary.domain.qr.content.QrAction
import io.github.taetae98coding.diary.feature.qr.ui.Res
import io.github.taetae98coding.diary.feature.qr.ui.add.form.QrAddFormState
import io.github.taetae98coding.diary.feature.qr.ui.add.form.rememberQrAddFormState
import io.github.taetae98coding.diary.feature.qr.ui.detail.action.contentDescription
import io.github.taetae98coding.diary.feature.qr.ui.detail.action.topBarIcon
import io.github.taetae98coding.diary.feature.qr.ui.previewQr
import io.github.taetae98coding.diary.feature.qr.ui.previewQrActionList
import io.github.taetae98coding.diary.feature.qr.ui.qr_detail_delete_button_content_description
import io.github.taetae98coding.diary.feature.qr.ui.qr_navigate_up_button_content_description
import io.github.taetae98coding.diary.feature.qr.ui.qr_scan_button_content_description
import io.github.taetae98coding.diary.feature.qr.ui.qr_undo_button_content_description
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun QrDetailTopBar(
    onEvent: (QrDetailScaffoldEvent) -> Unit,
    modifier: Modifier = Modifier,
    state: QrAddFormState = rememberQrAddFormState(),
    uiStateProvider: () -> QrDetailUiState = { QrDetailUiState.Loading },
    actionProvider: () -> QrAction? = { null },
    componentVisibleProvider: () -> QrDetailScaffoldComponentVisible = { QrDetailScaffoldComponentVisible() },
) {
    val uiState = uiStateProvider()
    val componentVisible = componentVisibleProvider()
    val navigateUpContentDescription = stringResource(Res.string.qr_navigate_up_button_content_description)
    val scanContentDescription = stringResource(Res.string.qr_scan_button_content_description)
    val action = actionProvider()
    val actionContentDescription = action?.let { stringResource(it.contentDescription) }

    DiaryTopBar(
        title = {
            if (uiState is QrDetailUiState.Content) {
                Title(text = uiState.detail.title, isMarquee = true)
            }
        },
        modifier = modifier,
        navigationIcon = {
            if (componentVisible.isNavigateUpButtonVisible) {
                NavigateUp(
                    onClick = { onEvent(QrDetailScaffoldEvent.ClickNavigateUp) },
                    contentDescription = navigateUpContentDescription,
                )
            }
        },
        actions = {
            if (uiState is QrDetailUiState.Content) {
                IconAction(
                    icon = DiaryIcons.QrCodeScanner,
                    contentDescription = scanContentDescription,
                    onClick = { onEvent(QrDetailScaffoldEvent.ClickScan) },
                )
                if (action != null && actionContentDescription != null) {
                    IconAction(
                        icon = action.topBarIcon,
                        contentDescription = actionContentDescription,
                        onClick = { onEvent(QrDetailScaffoldEvent.ClickAction(action = action)) },
                    )
                }
                MoreAction(
                    items =
                        qrDetailMenuItemList(
                            content = uiState,
                            isShareVisible = componentVisible.isShareButtonVisible,
                            canUndo = state.contentState.canUndo,
                            onEvent = onEvent,
                        ),
                )
            }
        },
    )
}

@Composable
private fun qrDetailMenuItemList(
    content: QrDetailUiState.Content,
    isShareVisible: Boolean,
    canUndo: Boolean,
    onEvent: (QrDetailScaffoldEvent) -> Unit,
): List<DiaryTopBarMenuItem> {
    val shareMenuItem = shareMenuItem(onClick = { onEvent(QrDetailScaffoldEvent.ClickShare) })
    val undoContentDescription = stringResource(Res.string.qr_undo_button_content_description)
    val deleteContentDescription = stringResource(Res.string.qr_detail_delete_button_content_description)

    return buildList {
        if (isShareVisible) {
            add(shareMenuItem)
        }
        add(
            DiaryTopBarMenuItem(
                icon = DiaryIcons.Undo,
                text = undoContentDescription,
                onClick = { onEvent(QrDetailScaffoldEvent.ClickUndo) },
                isEnabled = canUndo,
            ),
        )
        add(
            DiaryTopBarMenuItem(
                icon = DiaryIcons.Delete,
                text = deleteContentDescription,
                onClick = { onEvent(QrDetailScaffoldEvent.ClickDelete) },
                isInProgress = content.isDeleteInProgress,
                isDestructive = true,
            ),
        )
    }
}

private class QrActionPreviewParameter : PreviewParameterProvider<QrAction> {
    override val values: Sequence<QrAction> = previewQrActionList().asSequence()
}

@ComponentPreview
@Composable
private fun QrDetailTopBarPreview(
    @PreviewParameter(QrActionPreviewParameter::class) action: QrAction,
) {
    DiaryTheme {
        QrDetailTopBar(
            onEvent = {},
            uiStateProvider = { QrDetailUiState.Content(id = Uuid.NIL, detail = previewQr(title = "회사 출입").detail) },
            actionProvider = { action },
            componentVisibleProvider = { QrDetailScaffoldComponentVisible(isShareButtonVisible = true) },
        )
    }
}
