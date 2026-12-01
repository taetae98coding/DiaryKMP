package io.github.taetae98coding.diary.feature.checklist.ui.detail

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.compose.core.input.DiaryDescriptionInputState
import io.github.taetae98coding.diary.compose.core.input.DiaryTitleInputState
import io.github.taetae98coding.diary.compose.core.input.rememberDiaryDescriptionInputState
import io.github.taetae98coding.diary.compose.core.input.rememberDiaryTitleInputState
import io.github.taetae98coding.diary.core.model.checklist.ChecklistDetail
import io.github.taetae98coding.diary.feature.checklist.ui.item.ChecklistItemInputState
import io.github.taetae98coding.diary.feature.checklist.ui.item.rememberChecklistItemInputState

@Stable
internal class ChecklistDetailFormState(
    val titleState: DiaryTitleInputState,
    val descriptionState: DiaryDescriptionInputState,
    val itemInputState: ChecklistItemInputState,
    val listState: LazyListState,
    val snackbarHostState: SnackbarHostState,
    val sortSheetState: DialogState,
    val resetDialogState: DialogState,
    val tagPickerDialogState: DialogState,
) {
    val detail: ChecklistDetail
        get() =
            ChecklistDetail(
                title = titleState.text.toString(),
                description = descriptionState.text.toString(),
            )

    suspend fun scrollToItemList() {
        listState.scrollToItem(index = ITEM_LIST_INDEX)
    }

    private companion object {
        // 제목, 설명과 태그 입력 뒤에 정렬 줄과 체크 항목이 놓인다.
        const val ITEM_LIST_INDEX = 3
    }
}

@Composable
internal fun rememberChecklistDetailFormState(initialDetail: ChecklistDetail = ChecklistDetail.EMPTY): ChecklistDetailFormState {
    val titleState = rememberDiaryTitleInputState(initialText = initialDetail.title)
    val descriptionState = rememberDiaryDescriptionInputState(initialText = initialDetail.description)
    val itemInputState = rememberChecklistItemInputState()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val sortSheetState = rememberDialogState()
    val resetDialogState = rememberDialogState()
    val tagPickerDialogState = rememberDialogState()

    return remember(titleState, descriptionState, itemInputState, listState, snackbarHostState, sortSheetState, resetDialogState, tagPickerDialogState) {
        ChecklistDetailFormState(
            titleState = titleState,
            descriptionState = descriptionState,
            itemInputState = itemInputState,
            listState = listState,
            snackbarHostState = snackbarHostState,
            sortSheetState = sortSheetState,
            resetDialogState = resetDialogState,
            tagPickerDialogState = tagPickerDialogState,
        )
    }
}
