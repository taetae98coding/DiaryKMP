package io.github.taetae98coding.diary.compose.core.effect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed

@Composable
public fun RequestFocusEffect(focusRequester: FocusRequester) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isFocusRequested by retain { mutableStateOf(false) }

    LaunchedEffect(focusRequester, lifecycleOwner) {
        if (isFocusRequested) {
            return@LaunchedEffect
        }

        lifecycleOwner.lifecycle.withResumed {
            focusRequester.requestFocus()
            isFocusRequested = true
        }
    }
}

// RequestFocusEffect와 달리 요청 여부를 유지 값으로 남기지 않아, 다른 화면에서 돌아오거나 재생성되어 컴포지션에 다시 들어올 때마다 한 번 요청한다.
@Composable
internal fun RequestFocusOnCompositionEffect(
    focusRequester: FocusRequester,
    isRequestAllowedProvider: () -> Boolean = { true },
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestIsRequestAllowedProvider by rememberUpdatedState(isRequestAllowedProvider)

    LaunchedEffect(focusRequester, lifecycleOwner) {
        lifecycleOwner.lifecycle.withResumed {
            if (latestIsRequestAllowedProvider()) {
                focusRequester.requestFocus()
            }
        }
    }
}
