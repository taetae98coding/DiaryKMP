package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal object QrScanZoomLabelDefaults {
    val Shape: Shape = CircleShape
    val ContentColor: Color = Color.White
    val BackgroundColor: Color = Color.Black.copy(alpha = 0.6F)
    val HorizontalPadding: Dp = 12.dp
    val VerticalPadding: Dp = 6.dp
    val FadeOutDuration: Duration = 150.milliseconds
}
