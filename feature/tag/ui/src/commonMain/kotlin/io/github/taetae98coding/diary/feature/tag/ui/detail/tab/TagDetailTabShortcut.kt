package io.github.taetae98coding.diary.feature.tag.ui.detail.tab

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import io.github.taetae98coding.diary.compose.core.shortcut.isAddShortcut
import io.github.taetae98coding.diary.compose.core.shortcut.isSubmitShortcut
import io.github.taetae98coding.diary.compose.core.shortcut.keyShortcut

@Composable
internal fun Modifier.tagDetailTabShortcut(
    onUpdate: () -> Unit,
    onMemoAdd: () -> Unit,
    onWebAdd: () -> Unit,
    onPlaceAdd: () -> Unit,
    onContactAdd: () -> Unit,
    onChecklistAdd: () -> Unit,
    onMusicAdd: () -> Unit,
    onQrAdd: () -> Unit,
    onDDayAdd: () -> Unit,
    onRoutineAdd: () -> Unit,
    state: TagDetailTabState = rememberTagDetailTabState(),
    isUpdateEnabledProvider: () -> Boolean = { false },
): Modifier =
    keyShortcut { keyEvent ->
        when (state.tab) {
            TagDetailTab.DETAIL -> {
                if (isUpdateEnabledProvider() && keyEvent.isSubmitShortcut()) {
                    onUpdate()
                    true
                } else {
                    false
                }
            }

            TagDetailTab.MEMO -> keyEvent.handleAddShortcut(onAdd = onMemoAdd)

            TagDetailTab.WEB -> keyEvent.handleAddShortcut(onAdd = onWebAdd)

            TagDetailTab.PLACE -> keyEvent.handleAddShortcut(onAdd = onPlaceAdd)

            TagDetailTab.CONTACT -> keyEvent.handleAddShortcut(onAdd = onContactAdd)

            TagDetailTab.CHECKLIST -> keyEvent.handleAddShortcut(onAdd = onChecklistAdd)

            TagDetailTab.MUSIC -> keyEvent.handleAddShortcut(onAdd = onMusicAdd)

            TagDetailTab.QR -> keyEvent.handleAddShortcut(onAdd = onQrAdd)

            TagDetailTab.DDAY -> keyEvent.handleAddShortcut(onAdd = onDDayAdd)

            TagDetailTab.ROUTINE -> keyEvent.handleAddShortcut(onAdd = onRoutineAdd)
        }
    }

private fun KeyEvent.handleAddShortcut(onAdd: () -> Unit): Boolean =
    if (isAddShortcut()) {
        onAdd()
        true
    } else {
        false
    }
