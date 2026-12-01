package io.github.taetae98coding.diary.feature.memo.ui.add

import io.github.taetae98coding.diary.feature.memo.ui.form.MemoFormState
import io.github.taetae98coding.diary.feature.memo.ui.gemini.MemoGeminiViewModel

internal fun handleMemoAddEvent(
    event: MemoAddScaffoldEvent,
    addViewModel: MemoAddViewModel,
    tagViewModel: MemoAddTagViewModel,
    webViewModel: MemoAddWebViewModel,
    contactViewModel: MemoAddContactViewModel,
    placeViewModel: MemoAddPlaceViewModel,
    geminiViewModel: MemoGeminiViewModel,
    scaffoldState: MemoFormState,
    navigateUp: () -> Unit,
) {
    when (event) {
        is MemoAddScaffoldEvent.ClickNavigateUp -> navigateUp()

        is MemoAddScaffoldEvent.ClickAdd ->
            addViewModel.add(
                detail = scaffoldState.detail,
                tagSelection = tagViewModel.currentSelection(),
                webIdSet = webViewModel.currentSelection().webIdSet,
                contactIdSet = contactViewModel.currentSelection().contactIdSet,
                placeIdSet = placeViewModel.currentSelection().placeIdSet,
            )

        is MemoAddScaffoldEvent.ClickGemini -> geminiViewModel.open()
    }
}
