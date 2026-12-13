package io.github.taetae98coding.diary.compose.core.shortcut

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import io.github.taetae98coding.diary.compose.core.effect.RequestFocusOnCompositionEffect
import io.github.taetae98coding.diary.compose.core.scene.LocalPaneShortcutFocus
import io.github.taetae98coding.diary.compose.core.scene.PaneShortcutFocusEffect

@Composable
public fun Modifier.keyShortcut(
    isEnableProvider: () -> Boolean = { true },
    onKeyEvent: (KeyEvent) -> Boolean,
): Modifier {
    val focusRequester = remember { FocusRequester() }
    val latestIsEnableProvider by rememberUpdatedState(isEnableProvider)

    val paneShortcutFocus = LocalPaneShortcutFocus.current

    RequestFocusOnCompositionEffect(
        focusRequester = focusRequester,
        isRequestAllowedProvider = { paneShortcutFocus?.isCompositionFocusRequestAllowed() ?: true },
    )
    PaneShortcutFocusEffect(pane = paneShortcutFocus, focusRequester = focusRequester)

    // 초점이 있는 입력 칸이 같은 키 조합(전체 선택)을 쓰면 입력 칸이 먼저 처리하도록 아래에서 올라오는 키 입력만 받는다.
    return focusRequester(focusRequester)
        .focusable()
        .onKeyEvent { keyEvent -> latestIsEnableProvider() && onKeyEvent(keyEvent) }
}

public fun KeyEvent.isSubmitShortcut(): Boolean = type == KeyEventType.KeyDown && isMetaPressed && key == Key.Enter

public fun KeyEvent.isAddShortcut(): Boolean = type == KeyEventType.KeyDown && isMetaPressed && key == Key.A

public fun Modifier.submitShortcut(
    isEnabledProvider: () -> Boolean = { true },
    onSubmit: () -> Unit,
): Modifier =
    onPreviewKeyEvent { keyEvent ->
        if (isEnabledProvider() && keyEvent.isSubmitShortcut()) {
            onSubmit()
            true
        } else {
            false
        }
    }

@Composable
public fun Modifier.addShortcut(
    isEnabledProvider: () -> Boolean = { true },
    onAdd: () -> Unit,
): Modifier =
    keyShortcut(isEnableProvider = isEnabledProvider) { keyEvent ->
        if (keyEvent.isAddShortcut()) {
            onAdd()
            true
        } else {
            false
        }
    }
