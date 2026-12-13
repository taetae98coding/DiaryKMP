@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.compose.core.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import kotlinx.coroutines.flow.drop
import kotlin.reflect.KClass

/**
 * 상세 영역의 placeholder는 entry가 아니어서 이 decorator가 감싸지 않으므로 [ListDetailPlaceholderStateProvider]가 같은 추적을 맡는다.
 * 저장 상태를 entry마다 두므로 저장 상태 decorator보다 안쪽에 둔다.
 */
public class ListDetailFocusNavEntryDecorator<T : Any>(
    holder: ListDetailPlaceholderStateHolder,
) : NavEntryDecorator<T>(
        decorate = { entry ->
            when (entry.listDetailArea()) {
                ListDetailArea.LIST -> holder.focusState.ListPaneFocusScope(key = entry.contentKey) { entry.Content() }
                ListDetailArea.DETAIL -> holder.focusState.DetailPaneFocusScope(key = entry.contentKey) { entry.Content() }
                null -> entry.Content()
            }
        },
    )

@Composable
public fun <T : Any> rememberListDetailFocusNavEntryDecorator(holder: ListDetailPlaceholderStateHolder): ListDetailFocusNavEntryDecorator<T> =
    remember(holder) {
        ListDetailFocusNavEntryDecorator(holder)
    }

internal class ListDetailFocusState {
    private val focusedKeySet = mutableSetOf<Any>()
    private var lastFocusedKey: Any? = null
    private var listFocusRequestCount by mutableIntStateOf(0)
    private var listPane: PaneShortcutFocus? = null
    private val paneList = mutableListOf<PaneShortcutFocus>()

    @Composable
    fun ListPaneFocusScope(
        key: Any,
        content: @Composable () -> Unit,
    ) {
        val lastFocusedAreaState = rememberSaveable(stateSaver = FocusAreaSaver) { mutableStateOf(FocusArea.NONE) }
        val pane = rememberPaneShortcutFocus(area = ListDetailArea.LIST, lastFocusedAreaState = lastFocusedAreaState)
        val lifecycleOwner = LocalLifecycleOwner.current

        DisposableEffect(pane) {
            listPane = pane
            onDispose {
                if (listPane === pane) {
                    listPane = null
                }
            }
        }

        LaunchedEffect(pane, lifecycleOwner) {
            snapshotFlow { listFocusRequestCount }
                .drop(1)
                .collect {
                    lifecycleOwner.lifecycle.withResumed {
                        if (focusedKeySet.isEmpty()) {
                            pane.requestFocus()
                        }
                    }
                }
        }

        FocusTrackingBox(key = key, area = FocusArea.LIST) {
            CompositionLocalProvider(LocalPaneShortcutFocus provides pane, content = content)
        }
    }

    @Composable
    fun DetailPaneFocusScope(
        key: Any,
        content: @Composable () -> Unit,
    ) {
        val pane = rememberPaneShortcutFocus(area = ListDetailArea.DETAIL, lastFocusedAreaState = null)

        DetailAreaFocusScope(key = key) {
            CompositionLocalProvider(LocalPaneShortcutFocus provides pane, content = content)
        }
    }

    @Composable
    fun DetailAreaFocusScope(
        key: Any,
        content: @Composable () -> Unit,
    ) {
        val isListDetailVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List) && isPaneVisible(role = ListDetailPaneScaffoldRole.Detail)
        val latestIsListDetailVisible by rememberUpdatedState(isListDetailVisible)

        DisposableEffect(key) {
            onDispose { onDetailPaneRemoved(key = key, isListDetailVisible = latestIsListDetailVisible) }
        }

        FocusTrackingBox(key = key, area = FocusArea.DETAIL, content = content)
    }

    // 허락하는 영역의 처리기가 늦게 등록되어도 그 처리기가 나중에 요청해 초점을 가져가므로, 두 영역이 컴포지션에 들어오는 순서와 관계없이 그 영역에 초점이 남는다.
    fun isCompositionFocusRequestAllowed(pane: PaneShortcutFocus): Boolean {
        val scenePaneList = paneList.filter { scenePane -> scenePane.scene === pane.scene }
        val lastFocusedArea =
            if (pane.isRestored) {
                scenePaneList.firstOrNull { scenePane -> scenePane.area == ListDetailArea.LIST }?.restoredLastFocusedArea ?: FocusArea.NONE
            } else {
                FocusArea.NONE
            }
        val focusArea = lastFocusedArea.area ?: ListDetailArea.DETAIL

        return pane.area == focusArea || scenePaneList.none { scenePane -> scenePane.area == focusArea && scenePane.hasShortcutHandler }
    }

    @Composable
    private fun rememberPaneShortcutFocus(
        area: ListDetailArea,
        lastFocusedAreaState: MutableState<FocusArea>?,
    ): PaneShortcutFocus {
        // 저장 상태가 되살아난 entry인지는 처음 그릴 때 저장해 둔 표시가 남아 있는지로 안다.
        val enteredState = rememberSaveable { mutableStateOf(false) }
        val pane =
            remember {
                PaneShortcutFocus(
                    state = this,
                    area = area,
                    isRestored = enteredState.value,
                    lastFocusedAreaState = lastFocusedAreaState,
                    restoredLastFocusedArea = lastFocusedAreaState?.value ?: FocusArea.NONE,
                )
            }
        val scene = currentListDetailScene()

        SideEffect(pane, scene) { pane.scene = scene }

        DisposableEffect(pane) {
            enteredState.value = true
            paneList += pane
            onDispose {
                paneList -= pane
                if (pane.area == ListDetailArea.DETAIL) {
                    clearRestoredLastFocusedArea(scene = pane.scene)
                }
            }
        }

        return pane
    }

    // 상세 영역에서 빠졌다가 다시 놓이는 상세도 저장 상태가 되살아나므로, 목록과 함께 되살아난 상세와 가리려고 상세가 한 번 빠지면 되살린 값을 비운다.
    private fun clearRestoredLastFocusedArea(scene: Any?) {
        paneList
            .filter { scenePane -> scenePane.scene === scene && scenePane.area == ListDetailArea.LIST }
            .forEach { listScenePane -> listScenePane.restoredLastFocusedArea = FocusArea.NONE }
    }

    @Composable
    private fun FocusTrackingBox(
        key: Any,
        area: FocusArea,
        content: @Composable () -> Unit,
    ) {
        Box(
            modifier = Modifier.onFocusChanged { focusState -> onFocusChanged(key = key, area = area, hasFocus = focusState.hasFocus) },
            propagateMinConstraints = true,
        ) {
            content()
        }
    }

    private fun onFocusChanged(
        key: Any,
        area: FocusArea,
        hasFocus: Boolean,
    ) {
        if (hasFocus) {
            focusedKeySet += key
            lastFocusedKey = key
            listPane?.lastFocusedArea = area
        } else {
            focusedKeySet -= key
        }
    }

    // 사라지는 화면의 초점은 그 화면이 컴포지션에서 빠지기 전에 풀리므로, 마지막으로 초점을 가졌던 화면인지로 판단한다.
    private fun onDetailPaneRemoved(
        key: Any,
        isListDetailVisible: Boolean,
    ) {
        focusedKeySet -= key

        if (lastFocusedKey == key) {
            lastFocusedKey = null
            if (isListDetailVisible) {
                listFocusRequestCount++
            }
        }
    }
}

internal class PaneShortcutFocus(
    private val state: ListDetailFocusState,
    val area: ListDetailArea,
    val isRestored: Boolean,
    private val lastFocusedAreaState: MutableState<FocusArea>?,
    // 되살아난 직후 시스템이 먼저 초점을 옮겨도 직전 영역을 잃지 않도록, 되살아난 값을 따로 둔다.
    restoredLastFocusedArea: FocusArea,
) {
    var restoredLastFocusedArea: FocusArea = restoredLastFocusedArea
    private val focusRequesterList = mutableListOf<FocusRequester>()

    var scene: Any? = null

    val hasShortcutHandler: Boolean
        get() = focusRequesterList.isNotEmpty()

    var lastFocusedArea: FocusArea
        get() = lastFocusedAreaState?.value ?: FocusArea.NONE
        set(value) {
            lastFocusedAreaState?.value = value
        }

    fun register(focusRequester: FocusRequester) {
        focusRequesterList += focusRequester
    }

    fun unregister(focusRequester: FocusRequester) {
        focusRequesterList -= focusRequester
    }

    // 바깥 요소의 처리기가 먼저 등록되므로, 화면 전체의 단축키를 받는 처리기에 초점을 둔다.
    fun requestFocus() {
        focusRequesterList.firstOrNull()?.requestFocus()
    }

    fun isCompositionFocusRequestAllowed(): Boolean = state.isCompositionFocusRequestAllowed(pane = this)
}

internal val LocalPaneShortcutFocus: ProvidableCompositionLocal<PaneShortcutFocus?> = staticCompositionLocalOf { null }

@Composable
internal fun PaneShortcutFocusEffect(
    pane: PaneShortcutFocus?,
    focusRequester: FocusRequester,
) {
    DisposableEffect(pane, focusRequester) {
        pane?.register(focusRequester)
        onDispose { pane?.unregister(focusRequester) }
    }
}

internal enum class ListDetailArea {
    LIST,
    DETAIL,
}

internal enum class FocusArea(
    val area: ListDetailArea?,
) {
    NONE(area = null),
    LIST(area = ListDetailArea.LIST),
    DETAIL(area = ListDetailArea.DETAIL),
}

// 같은 목록·상세 배치에 놓인 화면은 배치의 전환 상태를 함께 쓰므로, 전환으로 함께 그려지는 다른 배치의 화면과 그 상태로 가린다.
@Composable
private fun currentListDetailScene(): Any? = LocalListDetailSceneScope.current?.scaffoldTransitionScope?.scaffoldStateTransition

private val FocusAreaSaver: Saver<FocusArea, String> = Saver(save = { area -> area.name }, restore = { name -> FocusArea.valueOf(name) })

// 라이브러리가 entry의 영역을 담은 메타데이터 타입을 internal로 두므로, 공개 팩토리가 만든 메타데이터와 같은 타입인지로 영역을 가린다.
private val listPaneMetadataType: KClass<*> = ListDetailSceneStrategy.listPane().values.single()::class
private val detailPaneMetadataType: KClass<*> = ListDetailSceneStrategy.detailPane().values.single()::class

private fun NavEntry<*>.listDetailArea(): ListDetailArea? =
    metadata.values.firstNotNullOfOrNull { value ->
        when (value::class) {
            listPaneMetadataType -> ListDetailArea.LIST
            detailPaneMetadataType -> ListDetailArea.DETAIL
            else -> null
        }
    }
