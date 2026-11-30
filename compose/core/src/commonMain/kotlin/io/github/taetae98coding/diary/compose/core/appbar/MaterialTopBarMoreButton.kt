package io.github.taetae98coding.diary.compose.core.appbar

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import io.github.taetae98coding.diary.compose.core.tooltip.DiaryTooltipBox
import io.github.taetae98coding.diary.compose.icon.Delete
import io.github.taetae98coding.diary.compose.icon.DiaryIcons
import io.github.taetae98coding.diary.compose.icon.MoreVert
import io.github.taetae98coding.diary.compose.icon.Undo
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.BooleanPreviewParameter
import io.github.taetae98coding.diary.compose.theme.preview.ComponentPreview

@Composable
internal fun MaterialTopBarMoreButton(action: DiaryTopBarAction.More) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box {
        DiaryTooltipBox(text = action.contentDescription) {
            IconButton(
                onClick = { isExpanded = true },
                modifier =
                    Modifier.semantics {
                        contentDescription = action.contentDescription
                        if (isExpanded) {
                            collapse {
                                isExpanded = false
                                true
                            }
                        } else {
                            expand {
                                isExpanded = true
                                true
                            }
                        }
                    },
            ) {
                MaterialTopBarActionIcon(icon = DiaryIcons.MoreVert, actionKey = MORE_ACTION_KEY, isInProgress = action.isInProgress)
            }
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            action.items.forEachIndexed { index, item ->
                key(item.key) {
                    if (item.isDestructive && index > 0 && !action.items[index - 1].isDestructive) {
                        HorizontalDivider()
                    }
                    MaterialTopBarMenuItem(
                        item = item,
                        onClick = {
                            isExpanded = false
                            item.onClick()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MaterialTopBarMenuItem(
    item: DiaryTopBarMenuItem,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text = item.text) },
        onClick = onClick,
        leadingIcon = { Icon(imageVector = item.icon, contentDescription = null) },
        enabled = item.isEnabled && !item.isInProgress,
        colors =
            if (item.isDestructive) {
                MenuDefaults.itemColors(
                    textColor = DiaryTheme.colorScheme.error,
                    leadingIconColor = DiaryTheme.colorScheme.error,
                )
            } else {
                MenuDefaults.itemColors()
            },
    )
}

private const val MORE_ACTION_KEY = "more"

@ComponentPreview
@Composable
private fun MaterialTopBarMoreButtonPreview(
    @PreviewParameter(BooleanPreviewParameter::class) isInProgress: Boolean,
) {
    DiaryTheme {
        MaterialTopBarMoreButton(
            action =
                DiaryTopBarAction.More(
                    contentDescription = "더보기",
                    items =
                        listOf(
                            DiaryTopBarMenuItem(icon = DiaryIcons.Undo, text = "되돌리기", onClick = {}),
                            DiaryTopBarMenuItem(
                                icon = DiaryIcons.Delete,
                                text = "삭제",
                                onClick = {},
                                isInProgress = isInProgress,
                                isDestructive = true,
                            ),
                        ),
                ),
        )
    }
}
