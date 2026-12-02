package io.github.taetae98coding.diary.feature.setting.ui.holiday

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.filter

@Stable
internal class SettingHolidayScaffoldState(
    val queryState: TextFieldState,
    initialIsBulkActionExpanded: Boolean = false,
) {
    var isBulkActionExpanded: Boolean by mutableStateOf(initialIsBulkActionExpanded)
        private set

    val query: String
        get() = queryState.text.toString()

    val isFiltering: Boolean by computedStateOf { query.isNotBlank() }

    fun expandBulkAction() {
        isBulkActionExpanded = true
    }

    fun collapseBulkAction() {
        isBulkActionExpanded = false
    }
}

@Composable
internal fun rememberSettingHolidayScaffoldState(queryState: TextFieldState = rememberTextFieldState()): SettingHolidayScaffoldState {
    val state =
        rememberSaveable(
            queryState,
            saver =
                Saver(
                    save = { state -> state.isBulkActionExpanded },
                    restore = { isBulkActionExpanded -> SettingHolidayScaffoldState(queryState = queryState, initialIsBulkActionExpanded = isBulkActionExpanded) },
                ),
        ) { SettingHolidayScaffoldState(queryState = queryState) }

    LaunchedEffect(state) {
        snapshotFlow { state.isFiltering }
            .filter { isFiltering -> isFiltering }
            .collect { state.collapseBulkAction() }
    }

    return state
}
