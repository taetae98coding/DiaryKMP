@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.taetae98coding.diary.feature.tag.ui.detail.scope

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ScreenPreview
import io.github.taetae98coding.diary.core.model.tag.TagScope

@Composable
internal fun TagDetailScopeBottomSheetHost(
    onSelect: (TagScope) -> Unit,
    sheetState: DialogState = rememberDialogState(),
    scopeProvider: () -> TagScope = { TagScope.SELF },
) {
    if (!sheetState.isVisible) return

    ModalBottomSheet(
        onDismissRequest = { sheetState.hide() },
        sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
    ) {
        TagDetailScopeBottomSheetContent(
            onSelect = { scope ->
                onSelect(scope)
                sheetState.hide()
            },
            scopeProvider = scopeProvider,
        )
    }
}

@ScreenPreview
@Composable
private fun TagDetailScopeBottomSheetHostPreview() {
    DiaryTheme {
        TagDetailScopeBottomSheetHost(
            onSelect = {},
            sheetState = rememberDialogState(initialVisible = true),
        )
    }
}
