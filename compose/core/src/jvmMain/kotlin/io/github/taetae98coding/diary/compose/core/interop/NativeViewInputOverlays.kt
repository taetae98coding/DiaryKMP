package io.github.taetae98coding.diary.compose.core.interop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import java.util.concurrent.ConcurrentHashMap

/**
 * 창 하나의 겹친 영역을 모은다. Compose는 Swing 이벤트 스레드에서 쓰고 네이티브 뷰는 AppKit 메인 스레드에서 읽으므로
 * 스레드 사이에 안전한 맵에 둔다.
 */
private class NativeViewInputOverlays : NativeViewInputOverlayRegistry {
    private val regions = ConcurrentHashMap<Any, LayerRegion>()

    override fun put(
        owner: Any,
        layer: LayoutCoordinates,
        region: Rect,
    ) {
        regions[owner] = LayerRegion(layer = layer, region = region)
    }

    override fun remove(owner: Any) {
        regions.remove(owner)
    }

    override fun contains(
        layer: LayoutCoordinates,
        position: Offset,
    ): Boolean = regions.values.any { layerRegion -> layerRegion.layer === layer && layerRegion.region.contains(position) }
}

private value class LayerRegion(
    val layer: LayoutCoordinates,
    val region: Rect,
)

/**
 * [content] 안의 [nativeViewInputOverlay] 영역을 창 하나 단위로 모은다. 창의 Compose 루트에서 한 번 감싼다.
 */
@Composable
public fun ProvideNativeViewInputOverlays(content: @Composable () -> Unit) {
    val overlays = remember { NativeViewInputOverlays() }

    CompositionLocalProvider(LocalNativeViewInputOverlayRegistry provides overlays, content = content)
}

/**
 * 네이티브 뷰 안의 점이 [nativeViewInputOverlay] 영역과 겹치는지 판정한다. [modifier]를 네이티브 뷰를 두는 컴포저블에 달아
 * 뷰의 창 위치를 따라가고, 네이티브 쪽은 뷰 왼쪽 위를 원점으로 한 포인트 좌표로 [contains]를 부른다.
 */
public class NativeViewInputTarget internal constructor(
    private val overlays: NativeViewInputOverlayRegistry?,
    private val density: Float,
) {
    @Volatile
    private var layer: LayoutCoordinates? = null

    @Volatile
    private var origin: Offset = Offset.Zero

    public val modifier: Modifier = Modifier.onGloballyPositioned(::updatePosition)

    public fun contains(
        x: Double,
        y: Double,
    ): Boolean {
        val currentLayer = layer ?: return false

        return overlays?.contains(layer = currentLayer, position = origin + Offset(x = x.toFloat() * density, y = y.toFloat() * density)) == true
    }

    private fun updatePosition(coordinates: LayoutCoordinates) {
        layer = coordinates.findRootCoordinates()
        origin = coordinates.positionInWindow()
    }
}

@Composable
public fun rememberNativeViewInputTarget(): NativeViewInputTarget {
    val overlays = LocalNativeViewInputOverlayRegistry.current
    val density = LocalDensity.current.density

    return remember(overlays, density) { NativeViewInputTarget(overlays = overlays, density = density) }
}
