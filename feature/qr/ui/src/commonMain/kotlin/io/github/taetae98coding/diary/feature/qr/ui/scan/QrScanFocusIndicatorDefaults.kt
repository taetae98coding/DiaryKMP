package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal object QrScanFocusIndicatorDefaults {
    val Size: Dp = 64.dp
    val Shape: Shape = CircleShape
    val BorderWidth: Dp = 2.dp
    val BorderColor: Color = Color.White
    val VisibleDuration: Duration = 1.seconds
    val FadeOutDuration: Duration = 150.milliseconds
}
