package io.github.taetae98coding.diary.feature.tag.ui.detail.tab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter

// 탭 안의 공용 연결은 생명주기가 시작될 때 할 일을 정해 두었다. 화면의 생명주기를 따르되 탭을 고를 때마다 한 번 멈췄다가
// 다시 시작해, 탭을 고를 때도 그 일이 일어나게 한다. 페이저가 떨어진 탭을 다시 그리는지와 관계없이 같다.
@Composable
internal fun rememberTagDetailTabLifecycleOwner(
    tab: TagDetailTab,
    tabState: TagDetailTabState,
): LifecycleOwner {
    val parent = LocalLifecycleOwner.current
    val owner = remember(parent) { TagDetailTabLifecycleOwner() }

    DisposableEffect(parent, owner) {
        val observer = LifecycleEventObserver { _, event -> owner.lifecycle.handleLifecycleEvent(event) }

        parent.lifecycle.addObserver(observer)
        onDispose { parent.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(parent, owner, tabState, tab) {
        snapshotFlow { tabState.tab == tab }
            .drop(1)
            .filter { isSelected -> isSelected }
            .collect { owner.restart(state = parent.lifecycle.currentState) }
    }

    return owner
}

private class TagDetailTabLifecycleOwner : LifecycleOwner {
    override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)

    fun restart(state: Lifecycle.State) {
        if (!state.isAtLeast(Lifecycle.State.STARTED)) return

        lifecycle.currentState = Lifecycle.State.CREATED
        lifecycle.currentState = state
    }
}
