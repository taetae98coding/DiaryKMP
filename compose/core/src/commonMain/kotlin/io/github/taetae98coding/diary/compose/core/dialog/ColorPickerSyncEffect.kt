package io.github.taetae98coding.diary.compose.core.dialog

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import io.github.taetae98coding.diary.library.compose.ui.color.parseHexColorOrNull
import io.github.taetae98coding.diary.library.compose.ui.color.toHexString
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@Composable
internal fun ColorPickerSyncEffect(state: ColorPickerState) {
    LaunchedEffect(state) {
        launch {
            snapshotFlow { state.hexTextFieldState.text.toString() }
                .collect { text ->
                    val color =
                        parseHexColorOrNull(text)
                            ?.takeIf { it != state.editingColor }
                            ?: return@collect

                    // 전환을 기다리지 않아야 전환 중에 들어온 다음 유효한 입력이 새 전환으로 이어지고,
                    // 곧바로 시작해야 목표가 정해지기 전에 아래 수집기가 입력을 중간 컬러로 덮어쓰지 않는다.
                    launch(start = CoroutineStart.UNDISPATCHED) { state.animateColorTo(value = color) }
                }
        }

        launch {
            // 다시 시작할 때 처음 읽은 값으로 덮어쓰면 복원된 입력 중인 글이 사라지므로, 편집 컬러가 바뀔 때만 맞춘다.
            snapshotFlow { state.editingColor }
                .drop(1)
                .collect { color ->
                    if (parseHexColorOrNull(state.hexTextFieldState.text) != color) {
                        state.hexTextFieldState.setTextAndPlaceCursorAtEnd(color.toHexString())
                    }
                }
        }
    }
}
