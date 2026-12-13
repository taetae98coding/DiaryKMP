package io.github.taetae98coding.diary.feature.account.ui.profileimage

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object ProfileImageEditorDefaults {
    val MaxSize: Dp = 400.dp
    const val SCRIM_ALPHA: Float = 0.6F
    val FrameBorderWidth: Dp = 1.dp
    const val SCROLL_ZOOM_SENSITIVITY: Float = 0.1F

    // Coil이 읽는 크기는 dp가 아니라 픽셀이다.
    const val PREVIEW_MAX_PIXEL_SIZE: Int = 2048
}
