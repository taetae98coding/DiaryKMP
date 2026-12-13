package io.github.taetae98coding.diary.compose.core.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import io.github.taetae98coding.diary.compose.core.animation.DiaryCrossfade
import io.github.taetae98coding.diary.compose.core.effect.RequestFocusEffect
import io.github.taetae98coding.diary.compose.core.paging.isLoadedEmpty
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ComponentPreview
import io.github.taetae98coding.diary.compose.theme.preview.ScreenPreview
import kotlinx.coroutines.flow.flowOf

public const val DIARY_PAGING_PICKER_LIST_TEST_TAG: String = "DiaryPagingPickerList"

/**
 * @param appliedQueryProvider 목록을 가진 쪽이 지금 목록에 반영한 검색어. 입력 칸의 글자는 아직 목록에 반영되기 전일 수 있으므로 결과 없음 안내는 이 검색어로 판단한다. 목록을 가진 쪽은 목록을 만들 때 쓴 검색어를 함께 내보내 넘긴다.
 */
@Composable
public fun <T : Any> DiaryPagingPickerDialog(
    text: DiaryPagingPickerText,
    onAddClick: () -> Unit,
    onDismissRequest: () -> Unit,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    searchFieldState: DiaryPickerSearchFieldState = rememberDiaryPickerSearchFieldState(),
    // 다이얼로그 안에서 만든 저장 상태는 화면이 다시 만들어질 때 되살아나지 않으므로, 목록 상태를 다이얼로그 바깥에서 만든다.
    listState: LazyListState = rememberLazyListState(),
    pagingItems: LazyPagingItems<T> = remember { flowOf(PagingData.empty<T>()) }.collectAsLazyPagingItems(),
    appliedQueryProvider: () -> String = { "" },
    isSearchFocusRequested: Boolean = false,
    itemContent: @Composable (item: T?, modifier: Modifier) -> Unit,
) {
    DiaryPickerDialog(
        title = text.title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DiaryPagingPickerBody(
                text = text,
                itemKey = itemKey,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(weight = 1F, fill = false),
                searchFieldState = searchFieldState,
                listState = listState,
                pagingItems = pagingItems,
                appliedQueryProvider = appliedQueryProvider,
                isSearchFocusRequested = isSearchFocusRequested,
                itemContent = itemContent,
            )
            DiaryPickerAddButton(
                onClick = onAddClick,
                label = text.addLabel,
                actionLabel = text.addActionLabel,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
public fun <T : Any> DiaryPagingPickerBody(
    text: DiaryPagingPickerText,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    searchFieldState: DiaryPickerSearchFieldState = rememberDiaryPickerSearchFieldState(),
    listState: LazyListState = rememberLazyListState(),
    pagingItems: LazyPagingItems<T> = remember { flowOf(PagingData.empty<T>()) }.collectAsLazyPagingItems(),
    appliedQueryProvider: () -> String = { "" },
    isSearchFocusRequested: Boolean = false,
    itemContent: @Composable (item: T?, modifier: Modifier) -> Unit,
) {
    if (isSearchFocusRequested) {
        RequestFocusEffect(focusRequester = searchFieldState.focusRequester)
    }

    val latestAppliedQueryProvider by rememberUpdatedState(appliedQueryProvider)
    val isSearchEmpty by remember(pagingItems) {
        computedStateOf { latestAppliedQueryProvider().isNotBlank() && pagingItems.isLoadedEmpty() }
    }

    Column(modifier = modifier) {
        DiaryPickerSearchField(
            placeholder = text.searchPlaceholder,
            modifier = Modifier.fillMaxWidth(),
            state = searchFieldState,
        )
        Spacer(modifier = Modifier.height(DiaryTheme.dimens.componentSpacing))
        DiaryCrossfade(
            targetState = isSearchEmpty,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(weight = 1F, fill = false)
                    .height(DiaryTheme.dimens.pickerListHeight),
        ) { isEmpty ->
            if (isEmpty) {
                DiaryPickerEmptyBox(
                    title = text.searchEmptyTitle,
                    description = text.searchEmptyDescription,
                )
            } else {
                DiaryPagingPickerList(
                    pagingItems = pagingItems,
                    itemKey = itemKey,
                    listState = listState,
                    modifier = Modifier.fillMaxSize(),
                    itemContent = itemContent,
                )
            }
        }
    }
}

@Composable
private fun <T : Any> DiaryPagingPickerList(
    pagingItems: LazyPagingItems<T>,
    itemKey: (T) -> Any,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T?, modifier: Modifier) -> Unit,
) {
    LazyColumn(
        modifier = modifier.testTag(DIARY_PAGING_PICKER_LIST_TEST_TAG),
        state = listState,
    ) {
        items(
            count = pagingItems.itemCount,
            key = pagingItems.itemKey(itemKey),
        ) { index ->
            itemContent(
                pagingItems[index],
                Modifier
                    .animateItem()
                    .fillMaxWidth(),
            )
        }
    }
}

@ScreenPreview
@Composable
private fun DiaryPagingPickerDialogPreview() {
    val pagingData = remember { flowOf(PagingData.from(listOf("업무", "개인"))) }

    DiaryTheme {
        DiaryPagingPickerDialog(
            text =
                DiaryPagingPickerText(
                    title = "태그 선택",
                    searchPlaceholder = "태그 검색",
                    searchEmptyTitle = "검색 결과 없음",
                    searchEmptyDescription = "다른 검색어를 입력해 보세요.",
                    addLabel = "새 태그",
                    addActionLabel = "태그 추가",
                ),
            onAddClick = {},
            onDismissRequest = {},
            itemKey = { item -> item },
            pagingItems = pagingData.collectAsLazyPagingItems(),
        ) { item, itemModifier ->
            DiaryPickerRow(
                onSelectedChange = {},
                label = item.orEmpty(),
                modifier = itemModifier,
                isSelected = item == "업무",
                enabled = item != null,
            )
        }
    }
}

@ComponentPreview
@Composable
private fun DiaryPagingPickerBodyPreview() {
    val pagingData = remember { flowOf(PagingData.from(listOf("업무", "개인"))) }

    DiaryTheme {
        Surface {
            DiaryPagingPickerBody(
                text =
                    DiaryPagingPickerText(
                        title = "태그 선택",
                        searchPlaceholder = "태그 검색",
                        searchEmptyTitle = "검색 결과 없음",
                        searchEmptyDescription = "다른 검색어를 입력해 보세요.",
                        addLabel = "새 태그",
                        addActionLabel = "태그 추가",
                    ),
                itemKey = { item -> item },
                pagingItems = pagingData.collectAsLazyPagingItems(),
            ) { item, itemModifier ->
                DiaryPickerRow(
                    onSelectedChange = {},
                    label = item.orEmpty(),
                    modifier = itemModifier,
                    isSelected = item == "업무",
                    enabled = item != null,
                )
            }
        }
    }
}
