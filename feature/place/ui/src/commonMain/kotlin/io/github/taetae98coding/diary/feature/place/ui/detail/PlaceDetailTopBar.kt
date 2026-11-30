package io.github.taetae98coding.diary.feature.place.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.taetae98coding.diary.compose.core.appbar.DiaryTopBar
import io.github.taetae98coding.diary.compose.core.appbar.DiaryTopBarMenuItem
import io.github.taetae98coding.diary.compose.core.share.ShareAction
import io.github.taetae98coding.diary.compose.icon.Delete
import io.github.taetae98coding.diary.compose.icon.DiaryIcons
import io.github.taetae98coding.diary.compose.icon.OpenInNew
import io.github.taetae98coding.diary.compose.icon.Search
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProvider
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ComponentPreview
import io.github.taetae98coding.diary.feature.place.ui.PREVIEW_PLACE_DETAIL
import io.github.taetae98coding.diary.feature.place.ui.Res
import io.github.taetae98coding.diary.feature.place.ui.place_detail_delete_button_content_description
import io.github.taetae98coding.diary.feature.place.ui.place_detail_open_google_map_button_content_description
import io.github.taetae98coding.diary.feature.place.ui.place_detail_open_naver_map_button_content_description
import io.github.taetae98coding.diary.feature.place.ui.place_navigate_up_button_content_description
import io.github.taetae98coding.diary.feature.place.ui.place_search_button_content_description
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun PlaceDetailTopBar(
    onEvent: (PlaceDetailScaffoldEvent) -> Unit,
    modifier: Modifier = Modifier,
    uiStateProvider: () -> PlaceDetailUiState = { PlaceDetailUiState.Loading },
    mapProviderProvider: () -> DiaryMapProvider = { DiaryMapProvider.NAVER },
) {
    val uiState = uiStateProvider()
    val navigateUpContentDescription = stringResource(Res.string.place_navigate_up_button_content_description)
    val openExternalMapContentDescription = mapProviderProvider().openExternalMapContentDescription()
    val searchContentDescription = stringResource(Res.string.place_search_button_content_description)
    val deleteContentDescription = stringResource(Res.string.place_detail_delete_button_content_description)

    DiaryTopBar(
        title = {
            if (uiState is PlaceDetailUiState.Content) {
                Title(text = uiState.detail.title, isMarquee = true)
            }
        },
        modifier = modifier,
        navigationIcon = {
            NavigateUp(
                onClick = { onEvent(PlaceDetailScaffoldEvent.ClickNavigateUp) },
                contentDescription = navigateUpContentDescription,
            )
        },
        actions = {
            if (uiState is PlaceDetailUiState.Content) {
                IconAction(
                    icon = DiaryIcons.OpenInNew,
                    contentDescription = openExternalMapContentDescription,
                    onClick = { onEvent(PlaceDetailScaffoldEvent.ClickOpenExternalMap) },
                )
                ShareAction(onClick = { onEvent(PlaceDetailScaffoldEvent.ClickShare) })
                MoreAction(
                    items =
                        buildList {
                            if (uiState.isMapDisplayed) {
                                add(
                                    DiaryTopBarMenuItem(
                                        icon = DiaryIcons.Search,
                                        text = searchContentDescription,
                                        onClick = { onEvent(PlaceDetailScaffoldEvent.ClickSearch) },
                                    ),
                                )
                            }
                            add(
                                DiaryTopBarMenuItem(
                                    icon = DiaryIcons.Delete,
                                    text = deleteContentDescription,
                                    onClick = { onEvent(PlaceDetailScaffoldEvent.ClickDelete) },
                                    isInProgress = uiState.isDeleteInProgress,
                                    isDestructive = true,
                                ),
                            )
                        },
                )
            }
        },
    )
}

@Composable
private fun DiaryMapProvider.openExternalMapContentDescription(): String =
    when (this) {
        DiaryMapProvider.NAVER -> stringResource(Res.string.place_detail_open_naver_map_button_content_description)
        DiaryMapProvider.GOOGLE -> stringResource(Res.string.place_detail_open_google_map_button_content_description)
    }

@ComponentPreview
@Composable
private fun PlaceDetailTopBarPreview() {
    DiaryTheme {
        PlaceDetailTopBar(
            onEvent = {},
            uiStateProvider = {
                PlaceDetailUiState.Content(
                    id = Uuid.NIL,
                    detail = PREVIEW_PLACE_DETAIL,
                )
            },
        )
    }
}
