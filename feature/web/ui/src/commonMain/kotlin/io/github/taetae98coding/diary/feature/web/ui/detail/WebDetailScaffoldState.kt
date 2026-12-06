package io.github.taetae98coding.diary.feature.web.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.feature.web.ui.detail.tab.WebDetailTab
import io.github.taetae98coding.diary.feature.web.ui.detail.viewmode.WebDetailViewMode

private const val TAB_INDEX = 0
private const val VIEW_MODE_INDEX = 1

@Stable
internal class WebDetailScaffoldState(
    val viewModeSheetState: DialogState,
    initialTab: WebDetailTab,
    initialViewMode: WebDetailViewMode,
) {
    var tab: WebDetailTab by mutableStateOf(initialTab)
        private set

    var viewMode: WebDetailViewMode by mutableStateOf(initialViewMode)
        private set

    val startTab: WebDetailTab
        get() = if (tab == WebDetailTab.MEMO) WebDetailTab.MEMO else WebDetailTab.FORM

    fun isFormVisible(isCompactWidth: Boolean): Boolean =
        if (isCompactWidth) {
            tab == WebDetailTab.FORM
        } else {
            startTab == WebDetailTab.FORM
        }

    fun select(tab: WebDetailTab) {
        this.tab = tab
    }

    fun select(viewMode: WebDetailViewMode) {
        this.viewMode = viewMode
    }

    companion object {
        fun saver(viewModeSheetState: DialogState): Saver<WebDetailScaffoldState, Any> =
            listSaver(
                save = { state ->
                    listOf(
                        state.tab.name,
                        state.viewMode.name,
                    )
                },
                restore = { value ->
                    WebDetailScaffoldState(
                        viewModeSheetState = viewModeSheetState,
                        initialTab = WebDetailTab.valueOf(value[TAB_INDEX]),
                        initialViewMode = WebDetailViewMode.valueOf(value[VIEW_MODE_INDEX]),
                    )
                },
            )
    }
}

@Composable
internal fun rememberWebDetailScaffoldState(
    initialTab: WebDetailTab = WebDetailTab.PAGE,
    initialViewMode: WebDetailViewMode = WebDetailViewMode.URL,
): WebDetailScaffoldState {
    val viewModeSheetState = rememberDialogState()

    return rememberSaveable(viewModeSheetState, saver = WebDetailScaffoldState.saver(viewModeSheetState = viewModeSheetState)) {
        WebDetailScaffoldState(viewModeSheetState = viewModeSheetState, initialTab = initialTab, initialViewMode = initialViewMode)
    }
}
