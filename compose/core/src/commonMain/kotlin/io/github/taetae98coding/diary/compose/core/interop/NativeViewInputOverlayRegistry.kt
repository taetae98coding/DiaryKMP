package io.github.taetae98coding.diary.compose.core.interop

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo

// 네이티브 뷰 위에 겹쳐 그린 요소의 창 안 영역(px)을 그 요소가 속한 Compose 레이어(다이얼로그·팝업마다 다른 루트)와 함께 모은다.
// 네이티브 뷰는 자기와 같은 레이어의 영역만 판정한다. 아래 레이어의 요소는 위에 열린 다이얼로그에 가려 입력을 받지 못한다.
internal interface NativeViewInputOverlayRegistry {
    fun put(
        owner: Any,
        layer: LayoutCoordinates,
        region: Rect,
    )

    fun remove(owner: Any)

    fun contains(
        layer: LayoutCoordinates,
        position: Offset,
    ): Boolean
}

// 입력을 Compose로 넘길 줄 아는 네이티브 뷰를 쓰는 창만 제공한다. 제공하지 않으면 nativeViewInputOverlay는 아무것도 모으지 않는다.
internal val LocalNativeViewInputOverlayRegistry: ProvidableCompositionLocal<NativeViewInputOverlayRegistry?> = staticCompositionLocalOf { null }

/**
 * 네이티브 뷰 위에 겹쳐 그린 이 요소의 영역에서는 네이티브 뷰가 아니라 이 요소가 마우스 입력을 받게 한다.
 */
public fun Modifier.nativeViewInputOverlay(): Modifier = this then NativeViewInputOverlayElement

private data object NativeViewInputOverlayElement : ModifierNodeElement<NativeViewInputOverlayNode>() {
    override fun create(): NativeViewInputOverlayNode = NativeViewInputOverlayNode()

    override fun update(node: NativeViewInputOverlayNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "nativeViewInputOverlay"
    }
}

private class NativeViewInputOverlayNode :
    Modifier.Node(),
    CompositionLocalConsumerModifierNode,
    GlobalPositionAwareModifierNode {
    private var registry: NativeViewInputOverlayRegistry? = null

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val current = currentValueOf(LocalNativeViewInputOverlayRegistry) ?: return

        registry = current
        current.put(owner = this, layer = coordinates.findRootCoordinates(), region = coordinates.boundsInWindow())
    }

    override fun onDetach() {
        registry?.remove(owner = this)
        registry = null
    }
}
