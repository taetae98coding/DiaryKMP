package io.github.taetae98coding.diary.feature.tag.ui.detail

import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeViewModel

internal fun handleTagDetailScaffoldEvent(
    event: TagDetailScaffoldEvent,
    viewModel: TagDetailViewModel,
    scopeViewModel: TagDetailScopeViewModel,
    scopeSheetState: DialogState,
    navigateUp: () -> Unit,
) {
    when (event) {
        is TagDetailScaffoldEvent.ClickNavigateUp -> navigateUp()
        is TagDetailScaffoldEvent.ClickFinish -> viewModel.finish()
        is TagDetailScaffoldEvent.ClickRestart -> viewModel.restart()
        is TagDetailScaffoldEvent.ClickDelete -> viewModel.delete()
        is TagDetailScaffoldEvent.ClickScope -> scopeSheetState.show()
        is TagDetailScaffoldEvent.SelectScope -> scopeViewModel.select(scope = event.scope)
    }
}
